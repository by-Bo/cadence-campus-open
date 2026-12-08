package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.TimeSlots;
import com.campus.framework.batch.BatchAcceptedRow;
import com.campus.framework.batch.BatchContext;
import com.campus.framework.batch.BatchImportService.RowIssue;
import com.campus.framework.batch.BatchRowHandler;
import com.campus.framework.batch.BatchSheet.BatchSheetRow;
import com.campus.framework.batch.CommitOutcome;
import com.campus.framework.batch.RowValidation;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleConflictView;
import com.campus.modules.academic.dto.ScheduleCreateRequest;
import com.campus.modules.academic.dto.ScheduleCreateResult;
import com.campus.modules.academic.dto.ScheduleImportDtos.NormalizedScheduleRow;
import com.campus.modules.academic.dto.ScheduleImportDtos.ScheduleReplacement;
import com.campus.modules.academic.dto.ScheduleUpdateRequest;
import com.campus.modules.academic.dto.ScheduleView;
import com.campus.modules.academic.mapper.AcademicPeriodMapper;
import com.campus.modules.academic.mapper.ScheduleMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.AcademicPeriod;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClassSummary;
import com.campus.modules.reservation.service.OccupancyService;
import com.campus.modules.system.service.SystemReadService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * 教师/教务课表 Excel 批量导入处理器（{@code SCHEDULE_IMPORT}）。
 *
 * <p>表头支持英文或中文别名：{@code classCode/教学班编码}、{@code weekStart/起始周}、
 * {@code weekEnd/结束周}、{@code weekday/星期}、{@code periodNo/节次}、{@code roomCode/教室编码}，
 * 可选 {@code semesterCode/学期编码}。</p>
 *
 * <p>预检阶段复用 {@link ScheduleConflictDetector} 检查教师/教室/教学班三维度数据库冲突，
 * 并检测同一文件内的行间互撞与教室预约占用；确认阶段复用 {@link ScheduleService#create} 原子落库。</p>
 */
@Component
public class ScheduleImportHandler implements BatchRowHandler {

    public static final String BIZ_TYPE = "SCHEDULE_IMPORT";
    public static final String CONTEXT_SEMESTER_ID = "semesterId";
    public static final String PARAM_IMPORT_MODE = "academic.teacher_schedule_import_mode";

    private final SemesterService semesterService;
    private final TeachingClassMapper teachingClassMapper;
    private final AcademicPeriodMapper periodMapper;
    private final ScheduleMapper scheduleMapper;
    private final ScheduleConflictDetector conflictDetector;
    private final ScheduleService scheduleService;
    private final TeachingWeekCalculator calculator;
    private final ObjectProvider<OccupancyService> occupancyService;
    private final ObjectProvider<SystemReadService> systemReadService;
    private final ObjectMapper objectMapper;

    public ScheduleImportHandler(SemesterService semesterService,
                                 TeachingClassMapper teachingClassMapper,
                                 AcademicPeriodMapper periodMapper,
                                 ScheduleMapper scheduleMapper,
                                 ScheduleConflictDetector conflictDetector,
                                 ScheduleService scheduleService,
                                 TeachingWeekCalculator calculator,
                                 ObjectProvider<OccupancyService> occupancyService,
                                 ObjectProvider<SystemReadService> systemReadService,
                                 ObjectMapper objectMapper) {
        this.semesterService = semesterService;
        this.teachingClassMapper = teachingClassMapper;
        this.periodMapper = periodMapper;
        this.scheduleMapper = scheduleMapper;
        this.conflictDetector = conflictDetector;
        this.scheduleService = scheduleService;
        this.calculator = calculator;
        this.occupancyService = occupancyService;
        this.systemReadService = systemReadService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String bizType() {
        return BIZ_TYPE;
    }

    @Override
    public List<RowIssue> validateHeader(BatchContext context, List<String> headers) {
        ColumnMap cols = ColumnMap.from(headers);
        List<RowIssue> issues = new ArrayList<>();
        if (cols.classCode < 0) issues.add(fileIssue("classCode", "MISSING_COLUMN", "缺少教学班编码列（classCode / 教学班编码）"));
        if (cols.weekStart < 0) issues.add(fileIssue("weekStart", "MISSING_COLUMN", "缺少起始周列（weekStart / 起始周）"));
        if (cols.weekEnd < 0) issues.add(fileIssue("weekEnd", "MISSING_COLUMN", "缺少结束周列（weekEnd / 结束周）"));
        if (cols.weekday < 0) issues.add(fileIssue("weekday", "MISSING_COLUMN", "缺少星期列（weekday / 星期）"));
        if (cols.periodNo < 0) issues.add(fileIssue("periodNo", "MISSING_COLUMN", "缺少节次列（periodNo / 节次）"));
        if (cols.roomCode < 0) issues.add(fileIssue("roomCode", "MISSING_COLUMN", "缺少教室编码列（roomCode / 教室编码）"));
        if (!issues.isEmpty()) return issues;

        Semester defaultSemester = resolveDefaultSemester(context);
        if (defaultSemester == null && cols.semesterCode < 0) {
            issues.add(fileIssue("semesterCode", "SEMESTER_MISSING", "当前无生效学期，请在表头补充 semesterCode/学期编码 或指定学期"));
        }
        return issues;
    }

    @Override
    public List<RowValidation> validateRows(BatchContext context, List<String> headers, List<BatchSheetRow> rows) {
        ColumnMap cols = ColumnMap.from(headers);
        Semester defaultSemester = resolveDefaultSemester(context);
        Actor actor = context.actor();
        boolean isManager = TeacherScheduleImportService.canManage(actor);
        String importMode = resolveImportMode();

        Map<String, List<AcademicPeriod>> periodsBySemester = new HashMap<>();
        var replacementIds = new HashSet<String>();
        List<PlannedSlot> planned = new ArrayList<>();
        List<RowValidation> results = new ArrayList<>(rows.size());

        for (BatchSheetRow row : rows) {
            int rowNo = row.rowNo();
            List<RowIssue> issues = new ArrayList<>();
            List<RowIssue> warnings = new ArrayList<>();

            String semesterCodeRaw = cols.semesterCode >= 0 ? row.cell(cols.semesterCode).trim() : "";
            String classCode = row.cell(cols.classCode).trim();
            String weekStartRaw = row.cell(cols.weekStart).trim();
            String weekEndRaw = row.cell(cols.weekEnd).trim();
            String weekdayRaw = row.cell(cols.weekday).trim();
            String periodNoRaw = row.cell(cols.periodNo).trim();
            String roomCode = row.cell(cols.roomCode).trim();
            String replaceId = cols.replaceScheduleId < 0 ? "" : row.cell(cols.replaceScheduleId).trim();

            Semester semester = defaultSemester;
            if (!semesterCodeRaw.isEmpty()) {
                semester = semesterService.findByCode(semesterCodeRaw).orElse(null);
                if (semester == null) {
                    issues.add(new RowIssue(rowNo, "semesterCode", "学期不存在：" + semesterCodeRaw, "SEMESTER_NOT_FOUND", semesterCodeRaw));
                }
            }
            if (semester == null) {
                issues.add(new RowIssue(rowNo, "semesterCode", "无法确定目标学期", "SEMESTER_MISSING", semesterCodeRaw));
            } else if (!semester.isEnabled()) {
                issues.add(new RowIssue(rowNo, "semesterCode", "学期已停用：" + semester.getSemesterCode(), "SEMESTER_DISABLED", semester.getSemesterCode()));
            }

            if (classCode.isEmpty()) {
                issues.add(new RowIssue(rowNo, "classCode", "教学班编码不能为空", "EMPTY_VALUE", classCode));
            }
            Integer weekStart = parsePositiveInt(weekStartRaw);
            Integer weekEnd = parsePositiveInt(weekEndRaw);
            Integer weekday = parseWeekday(weekdayRaw);
            Integer periodNo = parsePositiveInt(periodNoRaw);
            if (weekStart == null) issues.add(new RowIssue(rowNo, "weekStart", "起始周必须为正整数", "INVALID_NUMBER", weekStartRaw));
            if (weekEnd == null) issues.add(new RowIssue(rowNo, "weekEnd", "结束周必须为正整数", "INVALID_NUMBER", weekEndRaw));
            if (weekday == null || weekday < 1 || weekday > 7) {
                issues.add(new RowIssue(rowNo, "weekday", "星期必须为 1 至 7", "INVALID_WEEKDAY", weekdayRaw));
            }
            if (periodNo == null) issues.add(new RowIssue(rowNo, "periodNo", "节次必须为正整数", "INVALID_NUMBER", periodNoRaw));
            if (roomCode.isEmpty()) {
                issues.add(new RowIssue(rowNo, "roomCode", "教室编码不能为空", "EMPTY_VALUE", roomCode));
            }

            if (!issues.isEmpty()) {
                results.add(RowValidation.failed(rowNo, classCode, issues));
                continue;
            }

            int totalWeeks = calculator.totalWeeks(semester.getStartDate(), semester.getEndDate());
            if (weekEnd < weekStart) {
                issues.add(new RowIssue(rowNo, "weekEnd", "结束周不能早于起始周：" + weekStart + "–" + weekEnd, "INVALID_WEEK_RANGE", weekEndRaw));
            } else if (weekEnd > totalWeeks) {
                issues.add(new RowIssue(rowNo, "weekEnd", "结束周超出学期总周数（共 " + totalWeeks + " 周）", "WEEK_OUT_OF_RANGE", weekEndRaw));
            }

            TeachingClassSummary tc = teachingClassMapper.selectSummaryBySemesterAndCode(semester.getId(), classCode);
            if (tc == null) {
                issues.add(new RowIssue(rowNo, "classCode", "教学班不存在：" + classCode, "TEACHING_CLASS_NOT_FOUND", classCode));
            } else if (!tc.isCourseEnabled()) {
                issues.add(new RowIssue(rowNo, "classCode", "教学班所属课程已停用：" + tc.getCourseName(), "COURSE_DISABLED", classCode));
            }

            String spaceId = scheduleMapper.selectRoomSpaceId(roomCode);
            if (spaceId == null) {
                issues.add(new RowIssue(rowNo, "roomCode", "教室不存在或已停用：" + roomCode, "ROOM_NOT_FOUND", roomCode));
            }

            List<AcademicPeriod> periods = periodsBySemester.computeIfAbsent(semester.getId(), periodMapper::selectBySemester);
            AcademicPeriod period = periods.stream().filter(p -> p.getPeriodNo() == periodNo).findFirst().orElse(null);
            if (period == null) {
                issues.add(new RowIssue(rowNo, "periodNo", "该学期未配置第 " + periodNo + " 节", "PERIOD_NOT_FOUND", periodNoRaw));
            }

            if (!issues.isEmpty()) {
                results.add(RowValidation.failed(rowNo, classCode, issues));
                continue;
            }

            boolean ownClass = actor != null && Objects.equals(actor.accountId(), tc.getTeacherId());
            if (!isManager && !ownClass) {
                if ("OWN_CLASS_ONLY".equalsIgnoreCase(importMode)) {
                    issues.add(new RowIssue(rowNo, "classCode",
                            "无权导入非本人任课的教学班：" + classCode + "（任课教师：" + tc.getTeacherName() + "）",
                            "FORBIDDEN_TEACHING_CLASS", classCode));
                    results.add(RowValidation.failed(rowNo, classCode, issues));
                    continue;
                } else {
                    warnings.add(new RowIssue(rowNo, "classCode",
                            "教学班 " + classCode + " 非本人任课，确认后将提交教务审核",
                            "REVIEW_REQUIRED_CROSS_CLASS", classCode));
                }
            }

            List<LocalDate> dates = new ArrayList<>();
            for (int w = weekStart; w <= weekEnd; w++) {
                LocalDate d = semester.getStartDate().plusDays(7L * (w - 1) + (weekday - 1));
                if (!d.isAfter(semester.getEndDate())) {
                    dates.add(d);
                }
            }
            if (dates.isEmpty()) {
                issues.add(new RowIssue(rowNo, "weekStart", "指定周次和星期未落在学期有效日期内", "NO_VALID_DATES", weekStart + "-" + weekEnd));
                results.add(RowValidation.failed(rowNo, classCode, issues));
                continue;
            }

            ScheduleReplacement replacement = null;
            if (!replaceId.isEmpty()) {
                var previous = scheduleMapper.selectDetail(replaceId);
                if (!weekStart.equals(weekEnd) || previous == null
                        || !Objects.equals(tc.getId(), previous.getTeachingClassId())
                        || !Objects.equals(semester.getId(), previous.getSemesterId())
                        || !replacementIds.add(replaceId)) {
                    var issue = new RowIssue(rowNo, "replaceScheduleId",
                            "改课须指定同一教学班、同一学期的原课次编号，起止周一致且编号不能重复",
                            "INVALID_REPLACEMENT", replaceId);
                    results.add(RowValidation.failed(rowNo, classCode, List.of(issue)));
                    continue;
                }
                replacement = new ScheduleReplacement(replaceId, previous.getBizDate(), previous.getSpaceId(),
                        previous.getPeriodId(), dates.get(0));
                warnings.add(new RowIssue(rowNo, "replaceScheduleId",
                        "将课次 " + replaceId + " 从 " + previous.getBizDate() + " " + previous.getPeriodName()
                                + " 改到 " + dates.get(0) + " " + period.getName() + " 「" + roomCode + "」",
                        "REPLACE_SCHEDULE", replaceId));
            }

            int startMin = minuteOf(period.getStartTime());
            int endMin = minuteOf(period.getEndTime());

            // 1. 数据库三维度冲突（教师 / 教室 / 教学班）
            List<ScheduleConflictView> dbConflicts = conflictDetector.detect(
                    dates, tc.getId(), tc.getTeacherId(), spaceId, startMin, endMin, replaceId.isEmpty() ? null : replaceId);
            for (ScheduleConflictView c : dbConflicts) {
                String code = switch (c.type()) {
                    case ScheduleConflictDetector.TYPE_TEACHER -> "CONFLICT_TEACHER";
                    case ScheduleConflictDetector.TYPE_ROOM -> "CONFLICT_ROOM";
                    default -> "CONFLICT_CLASS";
                };
                issues.add(new RowIssue(rowNo, c.type().toLowerCase(Locale.ROOT), c.message(), code, classCode));
            }

            // 2. 批内行间互撞检查（教师 / 教室 / 教学班）
            for (PlannedSlot prev : planned) {
                if (!overlap(startMin, endMin, prev.startMin, prev.endMin)) continue;
                LocalDate overlapDate = firstOverlapDate(dates, prev.dates);
                if (overlapDate == null) continue;
                if (Objects.equals(tc.getTeacherId(), prev.teacherId)) {
                    issues.add(new RowIssue(rowNo, "teacher",
                            "文件内教师冲突：与第 " + prev.rowNo + " 行（" + prev.classCode + "）在 " + overlapDate + " 时段重叠",
                            "CONFLICT_TEACHER_BATCH", classCode));
                }
                if (Objects.equals(spaceId, prev.spaceId)) {
                    issues.add(new RowIssue(rowNo, "room",
                            "文件内教室冲突：教室 " + roomCode + " 与第 " + prev.rowNo + " 行（" + prev.classCode + "）在 " + overlapDate + " 时段重叠",
                            "CONFLICT_ROOM_BATCH", roomCode));
                }
                if (Objects.equals(tc.getId(), prev.teachingClassId)) {
                    issues.add(new RowIssue(rowNo, "class",
                            "文件内教学班冲突：教学班 " + classCode + " 与第 " + prev.rowNo + " 行在 " + overlapDate + " 时段重叠",
                            "CONFLICT_CLASS_BATCH", classCode));
                }
            }

            // 3. 场地预约占用冲突检查（OccupancyService）
            OccupancyService occ = occupancyService.getIfAvailable();
            if (occ != null && issues.isEmpty()) {
                List<OccupancyService.Interval> intervals = dates.stream()
                        .map(d -> new OccupancyService.Interval(spaceId, new TimeSlots.Window(d, startMin, endMin)))
                        .toList();
                OccupancyService.Preview occPreview = occ.preview(intervals, actor);
                if (occPreview != null && !occPreview.conflicts().isEmpty()) {
                    for (OccupancyService.Conflict c : occPreview.conflicts()) {
                        if ("TEACHING_CLASS".equals(c.sourceType()) && replaceId.equals(c.sourceId())) continue;
                        issues.add(new RowIssue(rowNo, "room",
                                "教室占用冲突：教室 " + roomCode + " 在 " + c.window().date() + " 已有"
                                        + ("TEACHING_CLASS".equals(c.sourceType()) ? "排课" : "预约") + "占用",
                                "CONFLICT_ROOM_OCCUPANCY", roomCode));
                    }
                }
            }

            if (!issues.isEmpty()) {
                results.add(RowValidation.failed(rowNo, classCode, issues));
                continue;
            }

            // 检查是否已有旧排课（用于提示是否需要教务审核）
            long existingSessions = scheduleMapper.countPage(semester.getId(), tc.getId(), null, null, null, null, null, null);
            if (!isManager && existingSessions > 0) {
                warnings.add(new RowIssue(rowNo, "classCode",
                        "教学班 " + classCode + " 已有 " + existingSessions + " 次排课记录，新增/调整须教务审核",
                        "REVIEW_REQUIRED_EXISTING_SCHEDULE", classCode));
            }

            planned.add(new PlannedSlot(rowNo, tc.getId(), classCode, tc.getTeacherId(), spaceId, dates, startMin, endMin));
            NormalizedScheduleRow payload = new NormalizedScheduleRow(
                    semester.getId(), tc.getId(), tc.getClassCode(), tc.getCourseName(),
                    tc.getTeacherId(), tc.getTeacherName(), weekStart, weekEnd, weekday,
                    period.getId(), period.getPeriodNo(), period.getName(),
                    spaceId, roomCode, dates.size(), ownClass, replacement);
            results.add(new RowValidation(rowNo, tc.getClassCode() + "@W" + weekStart + "-" + weekEnd + "D" + weekday + "P" + periodNo,
                    List.of(), warnings, toJson(payload)));
        }
        return results;
    }

    @Override
    public CommitOutcome commit(BatchContext context, List<BatchAcceptedRow> rows) {
        int importedRows = 0;
        int importedSessions = 0;
        for (BatchAcceptedRow row : rows) {
            NormalizedScheduleRow data = fromJson(row.normalizedJson());
            if (data.replacement() != null) {
                updateExisting(data, context.actor());
                importedRows++;
                importedSessions++;
                continue;
            }
            ScheduleCreateResult created = scheduleService.create(
                    new ScheduleCreateRequest(
                            data.teachingClassId(), data.weekStart(), data.weekEnd(),
                            data.weekday(), data.periodId(), data.roomId()),
                    context.actor());
            importedRows++;
            importedSessions += created.createdCount();
        }
        return CommitOutcome.of(importedRows, importedSessions);
    }

    private void updateExisting(NormalizedScheduleRow data, Actor actor) {
        if (!TeacherScheduleImportService.canManage(actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "改课必须由教务确认");
        }
        ScheduleReplacement change = data.replacement();
        if (scheduleMapper.lockById(change.scheduleId()) == null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "原课次已移除，请重新预检");
        }
        ScheduleView current = scheduleService.detail(change.scheduleId());
        if (!Objects.equals(current.teachingClassId(), data.teachingClassId())
                || !Objects.equals(current.semesterId(), data.semesterId())
                || !Objects.equals(current.bizDate(), change.beforeDate())
                || !Objects.equals(current.roomId(), change.beforeRoomId())
                || !Objects.equals(current.periodId(), change.beforePeriodId())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "原课次已变化，请重新导入预检");
        }
        scheduleService.update(change.scheduleId(),
                new ScheduleUpdateRequest(data.periodId(), data.roomId(), change.afterDate()), actor);
    }

    private Semester resolveDefaultSemester(BatchContext context) {
        String semesterId = context.get(CONTEXT_SEMESTER_ID);
        if (semesterId != null && !semesterId.isBlank()) {
            return semesterService.require(semesterId);
        }
        return semesterService.findActiveOnDate(LocalDate.now(CampusConstants.CAMPUS_ZONE)).orElse(null);
    }

    private String resolveImportMode() {
        SystemReadService sys = systemReadService.getIfAvailable();
        if (sys == null) return "OWN_CLASS_DIRECT";
        return sys.parameter(PARAM_IMPORT_MODE).orElse("OWN_CLASS_DIRECT");
    }

    private NormalizedScheduleRow fromJson(String json) {
        try {
            return objectMapper.readValue(json, NormalizedScheduleRow.class);
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "课表预检行反序列化失败");
        }
    }

    private String toJson(NormalizedScheduleRow row) {
        try {
            return objectMapper.writeValueAsString(row);
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "课表预检行序列化失败");
        }
    }

    private static boolean overlap(int aStart, int aEnd, int bStart, int bEnd) {
        return aStart < bEnd && bStart < aEnd;
    }

    private static LocalDate firstOverlapDate(List<LocalDate> a, List<LocalDate> b) {
        for (LocalDate d : a) {
            if (b.contains(d)) return d;
        }
        return null;
    }

    private static int minuteOf(LocalTime time) {
        return time.getHour() * 60 + time.getMinute();
    }

    private static Integer parsePositiveInt(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().replaceFirst("\\.0+$", "");
        try {
            int val = Integer.parseInt(norm);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseWeekday(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String s = raw.trim().replace("星期", "").replace("周", "");
        return switch (s) {
            case "一" -> 1;
            case "二" -> 2;
            case "三" -> 3;
            case "四" -> 4;
            case "五" -> 5;
            case "六" -> 6;
            case "日", "天" -> 7;
            default -> parsePositiveInt(s);
        };
    }

    private static RowIssue fileIssue(String field, String code, String message) {
        return new RowIssue(0, field, message, code, "");
    }

    private record PlannedSlot(int rowNo, String teachingClassId, String classCode, String teacherId,
                               String spaceId, List<LocalDate> dates, int startMin, int endMin) {}

    private record ColumnMap(int semesterCode, int classCode, int weekStart, int weekEnd,
                             int weekday, int periodNo, int roomCode, int replaceScheduleId) {
        static ColumnMap from(List<String> headers) {
            int sem = -1, cls = -1, ws = -1, we = -1, wd = -1, pn = -1, rm = -1, replace = -1;
            for (int i = 0; i < headers.size(); i++) {
                String h = headers.get(i) == null ? "" : headers.get(i).trim();
                String low = h.toLowerCase(Locale.ROOT);
                if (low.equals("semestercode") || h.equals("学期编码") || h.equals("学期")) sem = i;
                else if (low.equals("classcode") || h.equals("教学班编码") || h.equals("教学班")) cls = i;
                else if (low.equals("weekstart") || h.equals("起始周") || h.equals("开始周")) ws = i;
                else if (low.equals("weekend") || h.equals("结束周")) we = i;
                else if (low.equals("weekday") || h.equals("星期") || h.equals("周几")) wd = i;
                else if (low.equals("periodno") || h.equals("节次") || h.equals("第几节")) pn = i;
                else if (low.equals("roomcode") || low.equals("spacecode") || h.equals("教室编码") || h.equals("教室")) rm = i;
                else if (low.equals("replacescheduleid") || h.equals("替换课次编号")) replace = i;
            }
            return new ColumnMap(sem, cls, ws, we, wd, pn, rm, replace);
        }
    }
}
