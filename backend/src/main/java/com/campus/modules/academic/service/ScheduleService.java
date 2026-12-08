package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.common.util.TimeSlots;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleConflictCheckRequest;
import com.campus.modules.academic.dto.ScheduleConflictCheckResult;
import com.campus.modules.academic.dto.ScheduleConflictView;
import com.campus.modules.academic.dto.ScheduleCreateRequest;
import com.campus.modules.academic.dto.ScheduleCreateResult;
import com.campus.modules.academic.dto.ScheduleUpdateRequest;
import com.campus.modules.academic.dto.ScheduleView;
import com.campus.modules.academic.mapper.AcademicPeriodMapper;
import com.campus.modules.academic.mapper.ScheduleMapper;
import com.campus.modules.academic.model.AcademicPeriod;
import com.campus.modules.academic.model.ClassSession;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.ScheduleRow;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import com.campus.modules.reservation.service.OccupancyService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A13 排课管理。
 *
 * <p>真实模型是"一次课一行"（{@code acad_class_session.biz_date + start_minute/end_minute}）。
 * 因此"第 N–M 周、每星期 W"在创建时通过 {@link TeachingWeekCalculator} 展开成逐周课次；
 * 修改/删除以单次课次为单位（改期即改 {@code bizDate}）。</p>
 *
 * <p>共享资源占用由成员 2 的 {@link OccupancyService} 负责：该接口当前尚无实现，
 * 因此这里通过 {@link ObjectProvider} 可选接入——实现交付后自动生效，未交付时只做本模块内部冲突检测，
 * 不伪造占用结果（见阶段报告"共享占用对接"）。</p>
 */
@Service
public class ScheduleService {

    /** 课次状态：课表表要求 status 非空，本模块目前只产生"已排定"的课次。 */
    public static final String SESSION_STATUS_ACTIVE = "ACTIVE";
    /** 占用台账来源类型（与 res_occupied_slot.source_type 约定一致）。 */
    public static final String OCCUPANCY_SOURCE_TYPE = "TEACHING_CLASS";
    private static final int MAX_WEEKS_PER_REQUEST = 30;
    private static final int MINUTES_PER_DAY = 1440;
    private static final int SLOT_MINUTES = 5;

    private final ScheduleMapper scheduleMapper;
    private final ScheduleConflictDetector conflictDetector;
    private final TeachingClassService teachingClassService;
    private final SemesterService semesterService;
    private final CourseService courseService;
    private final AcademicPeriodMapper periodMapper;
    private final TeachingWeekCalculator calculator;
    private final ObjectProvider<OccupancyService> occupancyService;

    public ScheduleService(ScheduleMapper scheduleMapper,
                           ScheduleConflictDetector conflictDetector,
                           TeachingClassService teachingClassService,
                           SemesterService semesterService,
                           CourseService courseService,
                           AcademicPeriodMapper periodMapper,
                           TeachingWeekCalculator calculator,
                           ObjectProvider<OccupancyService> occupancyService) {
        this.scheduleMapper = scheduleMapper;
        this.conflictDetector = conflictDetector;
        this.teachingClassService = teachingClassService;
        this.semesterService = semesterService;
        this.courseService = courseService;
        this.periodMapper = periodMapper;
        this.calculator = calculator;
        this.occupancyService = occupancyService;
    }

    // ------------------------------------------------------------------ 查询

    @Transactional(readOnly = true)
    public PageResult<ScheduleView> page(String semesterId, String teachingClassId, String courseId,
                                         String teacherId, String roomId, Integer weekday, Integer week,
                                         PageQuery query) {
        String normSemester = blankToNull(semesterId);
        if ((week != null || weekday != null) && normSemester == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "按 week 或 weekday 过滤时必须提供 semesterId");
        }
        Semester semester = normSemester == null ? null : semesterService.require(normSemester);

        LocalDate dateFrom = null;
        LocalDate dateTo = null;
        List<LocalDate> dates = null;
        if (semester != null && week != null) {
            requireWeekInSemester(week, semester);
            dateFrom = semester.getStartDate().plusDays(7L * (week - 1));
            LocalDate weekEnd = semester.getStartDate().plusDays(7L * week - 1);
            dateTo = weekEnd.isAfter(semester.getEndDate()) ? semester.getEndDate() : weekEnd;
        }
        if (semester != null && weekday != null) {
            dates = weekdayDates(semester, weekday, week);
        }

        String spaceFilter = null;
        String normRoom = blankToNull(roomId);
        if (normRoom != null) {
            spaceFilter = scheduleMapper.selectRoomSpaceId(normRoom);
            if (spaceFilter == null) {
                return PageResult.of(List.of(), 0, query);
            }
        }

        long total = scheduleMapper.countPage(normSemester, blankToNull(teachingClassId),
                blankToNull(courseId), blankToNull(teacherId), spaceFilter, dates, dateFrom, dateTo);
        if (total == 0) {
            return PageResult.of(List.of(), 0, query);
        }
        List<ScheduleView> items = scheduleMapper
                .selectPage(normSemester, blankToNull(teachingClassId), blankToNull(courseId),
                        blankToNull(teacherId), spaceFilter, dates, dateFrom, dateTo,
                        query.offset(), query.size())
                .stream()
                .map(this::toView)
                .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public ScheduleView detail(String id) {
        ScheduleRow row = scheduleMapper.selectDetail(id);
        if (row == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "课次不存在：" + id);
        }
        return toView(row);
    }

    // ------------------------------------------------------------------ 新增

    @Transactional(rollbackFor = Exception.class)
    public ScheduleCreateResult create(ScheduleCreateRequest request, Actor actor) {
        Slot slot = prepare(request.teachingClassId(), request.weekStart(), request.weekEnd(),
                request.weekday(), request.periodId(), request.roomId());

        rejectConflicts(conflictDetector.detect(slot.dates(), slot.teachingClass().getId(),
                slot.teachingClass().getTeacherId(), slot.spaceId(),
                slot.startMinute(), slot.endMinute(), null));
        requireOccupancyFree(slot, actor);

        List<ScheduleView> created = new ArrayList<>();
        for (LocalDate date : slot.dates()) {
            ClassSession session = new ClassSession();
            session.setId(Ids.next());
            session.setTeachingClassId(slot.teachingClass().getId());
            session.setSpaceId(slot.spaceId());
            session.setPeriodId(slot.period().getId());
            session.setBizDate(date);
            session.setStartMinute(slot.startMinute());
            session.setEndMinute(slot.endMinute());
            session.setStatus(SESSION_STATUS_ACTIVE);
            session.setCreatedBy(actorId(actor));
            session.setUpdatedBy(actorId(actor));

            acquireOccupancy(session.getId(), slot.spaceId(), date, slot.startMinute(), slot.endMinute(), actor);
            if (scheduleMapper.insert(session) != 1) {
                throw new BizException(ErrorCode.SYS_INTERNAL, "排课写入失败：" + date);
            }
            created.add(toView(scheduleMapper.selectDetail(session.getId())));
        }
        return new ScheduleCreateResult(slot.teachingClass().getId(), slot.weekday(),
                slot.weekStart(), slot.weekEnd(), created.size(), created);
    }

    // ------------------------------------------------------------------ 修改

    @Transactional(rollbackFor = Exception.class)
    public ScheduleView update(String id, ScheduleUpdateRequest request, Actor actor) {
        if (request.periodId() == null && request.roomId() == null && request.bizDate() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "没有需要修改的内容");
        }
        ClassSession existing = require(id);
        TeachingClass teachingClass = teachingClassService.require(existing.getTeachingClassId());
        Semester semester = requireUsableSemester(teachingClass);
        requireEnabledCourse(teachingClass);

        AcademicPeriod period = existing.getPeriodId() == null
                ? null
                : requirePeriodOfSemester(existing.getPeriodId(), semester.getId());
        if (request.periodId() != null) {
            period = requirePeriodOfSemester(request.periodId(), semester.getId());
        }
        int startMinute = period == null ? existing.getStartMinute() : minuteOf(period.getStartTime());
        int endMinute = period == null ? existing.getEndMinute() : minuteOf(period.getEndTime());
        requireWindow(startMinute, endMinute);

        String spaceId = existing.getSpaceId();
        if (request.roomId() != null) {
            spaceId = resolveRoom(request.roomId());
        }
        LocalDate bizDate = request.bizDate() == null ? existing.getBizDate() : request.bizDate();
        requireDateInSemester(bizDate, semester);

        rejectConflicts(conflictDetector.detect(List.of(bizDate), teachingClass.getId(),
                teachingClass.getTeacherId(), spaceId, startMinute, endMinute, id));

        releaseOccupancy(id, actor);
        acquireOccupancy(id, spaceId, bizDate, startMinute, endMinute, actor);

        existing.setSpaceId(spaceId);
        existing.setPeriodId(period == null ? null : period.getId());
        existing.setBizDate(bizDate);
        existing.setStartMinute(startMinute);
        existing.setEndMinute(endMinute);
        existing.setUpdatedBy(actorId(actor));
        if (scheduleMapper.update(existing) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "排课更新失败");
        }
        return detail(id);
    }

    // ------------------------------------------------------------------ 删除

    @Transactional(rollbackFor = Exception.class)
    public void delete(String id, Actor actor) {
        ClassSession existing = require(id);
        releaseOccupancy(existing.getId(), actor);
        if (scheduleMapper.deleteById(id) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "排课删除失败");
        }
    }

    // ------------------------------------------------------------------ 冲突预检查

    /**
     * 只做冲突判断，不写库、不登记占用；与新增共用 {@link ScheduleConflictDetector}。
     */
    @Transactional(readOnly = true)
    public ScheduleConflictCheckResult checkConflict(ScheduleConflictCheckRequest request) {
        Slot slot = prepare(request.teachingClassId(), request.weekStart(), request.weekEnd(),
                request.weekday(), request.periodId(), request.roomId());
        List<ScheduleConflictView> conflicts = conflictDetector.detect(slot.dates(),
                slot.teachingClass().getId(), slot.teachingClass().getTeacherId(), slot.spaceId(),
                slot.startMinute(), slot.endMinute(), blankToNull(request.excludeScheduleId()));
        return new ScheduleConflictCheckResult(conflicts.isEmpty(), conflicts.size(), conflicts);
    }

    // ------------------------------------------------------------------ 内部：参数准备与校验

    /**
     * 校验并展开一次排课请求。
     */
    private Slot prepare(String teachingClassId, Integer weekStart, Integer weekEnd, Integer weekday,
                         String periodId, String roomId) {
        TeachingClass teachingClass = teachingClassService.require(requireText(teachingClassId, "教学班不能为空"));
        Semester semester = requireUsableSemester(teachingClass);
        requireEnabledCourse(teachingClass);

        requireWeekRange(weekStart, weekEnd, semester);
        requireWeekday(weekday);

        AcademicPeriod period = requirePeriodOfSemester(requireText(periodId, "节次不能为空"), semester.getId());
        int startMinute = minuteOf(period.getStartTime());
        int endMinute = minuteOf(period.getEndTime());
        requireWindow(startMinute, endMinute);

        String spaceId = resolveRoom(requireText(roomId, "教室不能为空"));

        List<LocalDate> dates = new ArrayList<>();
        for (int week = weekStart; week <= weekEnd; week++) {
            dates.add(calculator.dateOf(week, weekday, semester.getStartDate(), semester.getEndDate()));
        }
        return new Slot(teachingClass, semester, weekday, weekStart, weekEnd, period, spaceId,
                startMinute, endMinute, dates);
    }

    private Semester requireUsableSemester(TeachingClass teachingClass) {
        Semester semester = semesterService.require(teachingClass.getSemesterId());
        if (!semester.isEnabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "学期已停用，不能排课：" + semester.getSemesterCode());
        }
        return semester;
    }

    private void requireEnabledCourse(TeachingClass teachingClass) {
        Course course = courseService.require(teachingClass.getCourseId());
        if (!course.isEnabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "课程已停用，不能排课：" + course.getCourseCode());
        }
    }

    private void requireWeekRange(Integer weekStart, Integer weekEnd, Semester semester) {
        if (weekStart == null || weekEnd == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "周次起止不能为空");
        }
        if (weekStart < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "起始周次必须大于等于 1");
        }
        if (weekEnd < weekStart) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "结束周次不能早于起始周次：" + weekStart + "–" + weekEnd);
        }
        if (weekEnd - weekStart + 1 > MAX_WEEKS_PER_REQUEST) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "一次最多展开 " + MAX_WEEKS_PER_REQUEST + " 周");
        }
        int totalWeeks = calculator.totalWeeks(semester.getStartDate(), semester.getEndDate());
        if (weekEnd > totalWeeks) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "结束周次超出学期范围：本学期共 " + totalWeeks + " 周，请求到第 " + weekEnd + " 周");
        }
    }

    private void requireWeekday(Integer weekday) {
        if (weekday == null || weekday < 1 || weekday > 7) {
            throw new BizException(ErrorCode.PARAM_INVALID, "星期必须在 1 至 7 之间");
        }
    }

    private AcademicPeriod requirePeriodOfSemester(String periodId, String semesterId) {
        AcademicPeriod period = periodMapper.selectById(periodId);
        if (period == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "节次不存在：" + periodId);
        }
        if (!semesterId.equals(period.getSemesterId())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "节次不属于该学期：" + periodId);
        }
        return period;
    }

    /**
     * 节次时间 → 分钟偏移，并复用 {@link TimeSlots.Window} 的 5 分钟对齐与区间校验。
     */
    private void requireWindow(int startMinute, int endMinute) {
        if (startMinute >= endMinute) {
            throw new BizException(ErrorCode.PARAM_INVALID, "节次开始时间必须早于结束时间");
        }
        new TimeSlots.Window(LocalDate.of(2000, 1, 3), startMinute, endMinute);
    }

    private String resolveRoom(String roomRef) {
        String spaceId = scheduleMapper.selectRoomSpaceId(roomRef);
        if (spaceId == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "教室不存在或已停用：" + roomRef);
        }
        return spaceId;
    }

    private void requireDateInSemester(LocalDate date, Semester semester) {
        if (!calculator.inSemester(date, semester.getStartDate(), semester.getEndDate())) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "上课日期 " + date + " 不在学期范围内");
        }
    }

    private void requireWeekInSemester(Integer week, Semester semester) {
        int totalWeeks = calculator.totalWeeks(semester.getStartDate(), semester.getEndDate());
        if (week == null || week < 1 || week > totalWeeks) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "教学周次必须在 1 至 " + totalWeeks + " 之间：" + week);
        }
    }

    private List<LocalDate> weekdayDates(Semester semester, Integer weekday, Integer week) {
        requireWeekday(weekday);
        List<LocalDate> dates = new ArrayList<>();
        if (week != null) {
            dates.add(calculator.dateOf(week, weekday, semester.getStartDate(), semester.getEndDate()));
            return dates;
        }
        int totalWeeks = calculator.totalWeeks(semester.getStartDate(), semester.getEndDate());
        for (int w = 1; w <= totalWeeks; w++) {
            try {
                dates.add(calculator.dateOf(w, weekday, semester.getStartDate(), semester.getEndDate()));
            } catch (BizException beyondSemester) {
                break;
            }
        }
        return dates;
    }

    private ClassSession require(String id) {
        ClassSession session = id == null ? null : scheduleMapper.selectById(id);
        if (session == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "课次不存在：" + id);
        }
        return session;
    }

    private void rejectConflicts(List<ScheduleConflictView> conflicts) {
        if (conflicts.isEmpty()) {
            return;
        }
        String detail = conflicts.stream()
                .limit(3)
                .map(ScheduleConflictView::message)
                .collect(Collectors.joining("；"));
        throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                "排课冲突（共 " + conflicts.size() + " 处）：" + detail);
    }

    // ------------------------------------------------------------------ 内部：共享资源占用（可选接入）

    private void requireOccupancyFree(Slot slot, Actor actor) {
        OccupancyService service = occupancyService.getIfAvailable();
        if (service == null) {
            return;
        }
        List<OccupancyService.Interval> intervals = slot.dates().stream()
                .map(date -> new OccupancyService.Interval(slot.spaceId(),
                        new TimeSlots.Window(date, slot.startMinute(), slot.endMinute())))
                .toList();
        OccupancyService.Preview preview = service.preview(intervals, actor);
        if (preview != null && preview.conflicts() != null && !preview.conflicts().isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_OCCUPANCY,
                    "共享资源占用冲突：共 " + preview.conflicts().size() + " 处，预览令牌 " + preview.previewToken());
        }
    }

    private void acquireOccupancy(String sessionId, String spaceId, LocalDate date,
                                  int startMinute, int endMinute, Actor actor) {
        OccupancyService service = occupancyService.getIfAvailable();
        if (service == null) {
            return;
        }
        OccupancyService.Interval interval = new OccupancyService.Interval(spaceId,
                new TimeSlots.Window(date, startMinute, endMinute));
        service.acquire(List.of(interval), OCCUPANCY_SOURCE_TYPE, sessionId, actor);
    }

    private void releaseOccupancy(String sessionId, Actor actor) {
        OccupancyService service = occupancyService.getIfAvailable();
        if (service == null) {
            return;
        }
        service.release(OCCUPANCY_SOURCE_TYPE, sessionId, actor);
    }

    // ------------------------------------------------------------------ 内部：转换与工具

    private ScheduleView toView(ScheduleRow row) {
        return new ScheduleView(row.getId(), row.getSemesterId(), row.getSemesterName(),
                weekOf(row.getSemesterStartDate(), row.getBizDate()),
                row.getBizDate().getDayOfWeek().getValue(), row.getBizDate(),
                row.getTeachingClassId(), row.getClassCode(),
                row.getCourseId(), row.getCourseCode(), row.getCourseName(),
                row.getTeacherId(), row.getTeacherName(),
                row.getSpaceId(), row.getSpaceCode(), row.getRoomName(),
                row.getPeriodId(), row.getPeriodNo(), row.getPeriodName(),
                toTime(row.getStartMinute()), toTime(row.getEndMinute()),
                row.getStartMinute(), row.getEndMinute(), row.getStatus());
    }

    int weekOf(LocalDate semesterStart, LocalDate date) {
        if (semesterStart == null || date == null || date.isBefore(semesterStart)) {
            return 0;
        }
        return calculator.weekOf(date, semesterStart, date);
    }

    static LocalTime toTime(int minute) {
        return LocalTime.of(minute / 60, minute % 60);
    }

    static int minuteOf(LocalTime time) {
        Objects.requireNonNull(time, "时间不能为空");
        if (time.getMinute() % SLOT_MINUTES != 0 || time.getSecond() != 0 || time.getNano() != 0) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "节次时间必须按 5 分钟对齐且不含秒：" + time);
        }
        int minute = time.getHour() * 60 + time.getMinute();
        if (minute < 0 || minute > MINUTES_PER_DAY) {
            throw new BizException(ErrorCode.PARAM_INVALID, "节次时间超出当天范围：" + time);
        }
        return minute;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, message);
        }
        return value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String actorId(Actor actor) {
        return actor == null ? null : actor.accountId();
    }

    /** 校验并展开后的排课请求。 */
    private record Slot(TeachingClass teachingClass, Semester semester, int weekday,
                        int weekStart, int weekEnd, AcademicPeriod period, String spaceId,
                        int startMinute, int endMinute, List<LocalDate> dates) {
    }
}
