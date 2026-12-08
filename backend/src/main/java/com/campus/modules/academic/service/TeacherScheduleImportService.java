package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.batch.BatchImportService;
import com.campus.framework.batch.BatchImportService.Confirmation;
import com.campus.framework.batch.BatchImportService.Preview;
import com.campus.framework.batch.BatchImportService.RowIssue;
import com.campus.framework.batch.BatchStatus;
import com.campus.framework.batch.mapper.BatchMapper;
import com.campus.framework.batch.model.BatchRecord;
import com.campus.framework.batch.model.BatchRowRecord;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleImportDtos.*;
import com.campus.modules.academic.mapper.ScheduleChangeRequestMapper;
import com.campus.modules.academic.mapper.ScheduleMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClassSummary;
import com.campus.modules.notify.service.NotificationOutboxService;
import com.campus.modules.system.service.SystemReadService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 教师课表导入编排服务：预览范围、标出冲突、按学校权限规则判定「直接导入」或「提交教务审核」，
 * 并支持教务管理员审批后正式落库。
 */
@Service
public class TeacherScheduleImportService {

    public static final String MODE_DIRECT = "DIRECT";
    public static final String MODE_REVIEW = "REVIEW_REQUIRED";

    private final BatchImportService batchImportService;
    private final BatchMapper batchMapper;
    private final SemesterService semesterService;
    private final TeachingClassMapper teachingClassMapper;
    private final ScheduleMapper scheduleMapper;
    private final ScheduleChangeRequestMapper changeRequestMapper;
    private final ObjectProvider<SystemReadService> systemReadService;
    private final ObjectProvider<NotificationOutboxService> notificationOutbox;
    private final ObjectMapper objectMapper;

    public TeacherScheduleImportService(BatchImportService batchImportService,
                                        BatchMapper batchMapper,
                                        SemesterService semesterService,
                                        TeachingClassMapper teachingClassMapper,
                                        ScheduleMapper scheduleMapper,
                                        ScheduleChangeRequestMapper changeRequestMapper,
                                        ObjectProvider<SystemReadService> systemReadService,
                                        ObjectProvider<NotificationOutboxService> notificationOutbox,
                                        ObjectMapper objectMapper) {
        this.batchImportService = batchImportService;
        this.batchMapper = batchMapper;
        this.semesterService = semesterService;
        this.teachingClassMapper = teachingClassMapper;
        this.scheduleMapper = scheduleMapper;
        this.changeRequestMapper = changeRequestMapper;
        this.systemReadService = systemReadService;
        this.notificationOutbox = notificationOutbox;
        this.objectMapper = objectMapper;
    }

    @Transactional(rollbackFor = Exception.class)
    public PreviewView preview(String fileName, String semesterId, InputStream source, Actor actor) {
        requireTeacherOrManager(actor);
        Map<String, String> context = new LinkedHashMap<>();
        Semester targetSemester = (semesterId != null && !semesterId.isBlank())
                ? semesterService.require(semesterId.trim())
                : semesterService.findActiveOnDate(LocalDate.now(CampusConstants.CAMPUS_ZONE)).orElse(null);
        if (targetSemester != null) {
            context.put(ScheduleImportHandler.CONTEXT_SEMESTER_ID, targetSemester.getId());
        }

        Preview raw = batchImportService.validate(ScheduleImportHandler.BIZ_TYPE, fileName, context, source, actor);
        List<NormalizedScheduleRow> validRows = loadValidRows(raw.batchId());
        List<ScopeItem> scope = buildScope(validRows);
        int totalSessions = validRows.stream().mapToInt(NormalizedScheduleRow::sessionCount).sum();
        List<ConflictItem> conflicts = extractConflicts(raw.issues());

        PolicyDecision decision = evaluatePolicy(actor, validRows);
        String semId = validRows.isEmpty()
                ? (targetSemester == null ? null : targetSemester.getId())
                : validRows.get(0).semesterId();
        String semName = semId == null ? null : semesterService.require(semId).getName();

        return new PreviewView(
                raw.batchId(),
                fileName,
                semId,
                semName,
                raw.totalRows(),
                raw.validRows(),
                raw.invalidRows(),
                totalSessions,
                raw.canConfirm(),
                decision.mode(),
                decision.reason(),
                scope,
                conflicts,
                raw.issues(),
                raw.warnings()
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public ConfirmOutcome confirm(String batchId, String reason, Actor actor) {
        requireTeacherOrManager(actor);
        BatchRecord batch = requireBatch(batchId);
        if (!ScheduleImportHandler.BIZ_TYPE.equals(batch.getBizType())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "该批次不是课表导入批次");
        }
        boolean isManager = canManage(actor);
        if (!isManager && !Objects.equals(actor.accountId(), batch.getOperatorId())) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "只能确认本人上传的课表导入批次");
        }
        if (!BatchStatus.PREVIEW.equals(batch.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该导入批次已处理，当前状态：" + batch.getStatus());
        }
        if (batch.getInvalidRows() > 0 || batch.getValidRows() <= 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "预检存在错误或无可导入行，无法确认");
        }
        ChangeRequestRow existingReq = changeRequestMapper.selectByBatchId(batchId);
        if (existingReq != null) {
            return new ConfirmOutcome(MODE_REVIEW, existingReq.status(), batchId, existingReq.id(),
                    0, 0, "该批次已提交教务审核，审核单号：" + existingReq.id());
        }

        List<NormalizedScheduleRow> validRows = loadValidRows(batchId);
        PolicyDecision decision = evaluatePolicy(actor, validRows);

        if (MODE_DIRECT.equals(decision.mode())) {
            Confirmation conf = batchImportService.confirm(batchId, actor);
            return new ConfirmOutcome(
                    MODE_DIRECT,
                    "IMPORTED",
                    batchId,
                    null,
                    conf.importedRows(),
                    conf.importedRecords(),
                    "课表已直接导入成功，共写入 " + conf.importedRows() + " 条规则、" + conf.importedRecords() + " 个课次。"
            );
        }

        // 提交教务审核
        String requestId = Ids.next();
        String semesterId = validRows.get(0).semesterId();
        int totalSessions = validRows.stream().mapToInt(NormalizedScheduleRow::sessionCount).sum();
        String summaryText = validRows.stream().map(row -> {
            var replacement = row.replacement();
            if (replacement != null) {
                return row.classCode() + "，原课次 " + replacement.scheduleId() + "（" + replacement.beforeDate()
                        + "）改至 " + replacement.afterDate() + " 第 " + row.periodNo() + " 节，" + row.roomCode();
            }
            return row.classCode() + "，新增第 " + row.weekStart() + "–" + row.weekEnd() + " 周、星期 " + row.weekday()
                    + "、第 " + row.periodNo() + " 节，" + row.roomCode();
        }).collect(java.util.stream.Collectors.joining("\n"));
        String note = (reason == null || reason.isBlank()) ? decision.reason() : reason.trim();

        changeRequestMapper.insert(requestId, batchId, semesterId, actor.accountId(),
                "PENDING_REVIEW", note, summaryText, actor.accountId());
        notifyEvent(requestId, actor.accountId(), "SCHEDULE_IMPORT_SUBMITTED",
                "课表变更已提交教务审核",
                "审核单 " + requestId + " 已提交，共 " + totalSessions + " 次课，请等待教务审核。",
                "/p/M09");

        return new ConfirmOutcome(
                MODE_REVIEW,
                "PENDING_REVIEW",
                batchId,
                requestId,
                0,
                0,
                "按学校权限规则，本次课表导入已提交教务审核（审核单号：" + requestId + "），原因：" + decision.reason()
        );
    }

    @Transactional(readOnly = true)
    public PageResult<ChangeRequestView> myRequests(Actor actor, PageQuery query) {
        requireTeacherOrManager(actor);
        long total = changeRequestMapper.countByApplicant(actor.accountId());
        List<ChangeRequestView> items = total == 0 ? List.of()
                : changeRequestMapper.selectByApplicant(actor.accountId(), query.offset(), query.size())
                        .stream().map(this::toView).toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public PageResult<ChangeRequestView> adminRequests(Actor actor, String status, PageQuery query) {
        requireManager(actor);
        String st = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        long total = changeRequestMapper.countAdminPage(st);
        List<ChangeRequestView> items = total == 0 ? List.of()
                : changeRequestMapper.selectAdminPage(st, query.offset(), query.size())
                        .stream().map(this::toView).toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(rollbackFor = Exception.class)
    public ChangeRequestView approve(String requestId, String comment, Actor actor) {
        requireManager(actor);
        ChangeRequestRow req = changeRequestMapper.selectById(requestId);
        if (req == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "审核单不存在：" + requestId);
        if (!"PENDING_REVIEW".equals(req.status())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该审核单已处理：" + req.status());
        }
        // 正式写入课表（内部重新执行三维度冲突校验与占用登记，有冲突直接回滚）
        batchImportService.confirm(req.batchId(), actor);
        int updated = changeRequestMapper.markReviewed(requestId, "APPROVED", actor.accountId(),
                comment == null ? "教务审核通过并导入" : comment.trim(),
                LocalDateTime.now(CampusConstants.CAMPUS_ZONE));
        if (updated != 1) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "审核状态更新冲突");
        notifyEvent(requestId, req.applicantId(), "SCHEDULE_IMPORT_APPROVED",
                "课表导入审核已通过",
                "您的课表导入审核单 " + requestId + " 已通过并正式生效。",
                "/p/M09");
        return toView(changeRequestMapper.selectById(requestId));
    }

    @Transactional(rollbackFor = Exception.class)
    public ChangeRequestView reject(String requestId, String comment, Actor actor) {
        requireManager(actor);
        ChangeRequestRow req = changeRequestMapper.selectById(requestId);
        if (req == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "审核单不存在：" + requestId);
        if (!"PENDING_REVIEW".equals(req.status())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该审核单已处理：" + req.status());
        }
        String note = (comment == null || comment.isBlank()) ? "教务审核未通过" : comment.trim();
        int updated = changeRequestMapper.markReviewed(requestId, "REJECTED", actor.accountId(),
                note, LocalDateTime.now(CampusConstants.CAMPUS_ZONE));
        if (updated != 1) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "审核状态更新冲突");
        notifyEvent(requestId, req.applicantId(), "SCHEDULE_IMPORT_REJECTED",
                "课表导入审核未通过",
                "您的课表导入审核单 " + requestId + " 未通过，原因：" + note,
                "/p/M09");
        return toView(changeRequestMapper.selectById(requestId));
    }

    /** 生成标准课表导入 Excel 模板（自动带出当前教师的一个教学班编码作示例）。 */
    @Transactional(readOnly = true)
    public byte[] generateTemplate(String semesterId, Actor actor) {
        requireTeacherOrManager(actor);
        Semester semester = (semesterId != null && !semesterId.isBlank())
                ? semesterService.require(semesterId.trim())
                : semesterService.findActiveOnDate(LocalDate.now(CampusConstants.CAMPUS_ZONE)).orElse(null);

        String sampleClassCode = "CS101-01";
        String sampleSemesterCode = semester == null ? "2026-2027-1" : semester.getSemesterCode();
        if (semester != null) {
            List<TeachingClassSummary> own = teachingClassMapper.selectByTeacherAndSemester(actor.accountId(), semester.getId());
            if (!own.isEmpty()) sampleClassCode = own.get(0).getClassCode();
        }

        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("schedule_import");
            Row header = sheet.createRow(0);
            String[] cols = {"semesterCode", "classCode", "weekStart", "weekEnd", "weekday", "periodNo", "roomCode", "replaceScheduleId"};
            for (int i = 0; i < cols.length; i++) header.createCell(i).setCellValue(cols[i]);
            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue(sampleSemesterCode);
            sample.createCell(1).setCellValue(sampleClassCode);
            sample.createCell(2).setCellValue(1);
            sample.createCell(3).setCellValue(16);
            sample.createCell(4).setCellValue(1);
            sample.createCell(5).setCellValue(1);
            sample.createCell(6).setCellValue("T3-204");
            if (semester != null) {
                Sheet originals = wb.createSheet("existing_sessions");
                Row names = originals.createRow(0);
                String[] existingColumns = {"replaceScheduleId", "classCode", "date", "periodNo", "roomCode"};
                for (int i = 0; i < existingColumns.length; i++) names.createCell(i).setCellValue(existingColumns[i]);
                int rowIndex = 1;
                for (var session : scheduleMapper.selectTeacherTimetable(actor.accountId(), semester.getId(), null, null, null)) {
                    Row row = originals.createRow(rowIndex++);
                    row.createCell(0).setCellValue(session.getId());
                    row.createCell(1).setCellValue(session.getClassCode());
                    row.createCell(2).setCellValue(session.getBizDate().toString());
                    if (session.getPeriodNo() != null) row.createCell(3).setCellValue(session.getPeriodNo());
                    row.createCell(4).setCellValue(session.getSpaceCode());
                }
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "课表导入模板生成失败");
        }
    }

    private PolicyDecision evaluatePolicy(Actor actor, List<NormalizedScheduleRow> validRows) {
        if (canManage(actor)) {
            return new PolicyDecision(MODE_DIRECT, "教务管理权限，确认后直接写入课表。");
        }
        String mode = systemReadService.getIfAvailable() == null
                ? "OWN_CLASS_DIRECT"
                : systemReadService.getIfAvailable().parameter(ScheduleImportHandler.PARAM_IMPORT_MODE).orElse("OWN_CLASS_DIRECT");
        if ("ALWAYS_REVIEW".equalsIgnoreCase(mode)) {
            return new PolicyDecision(MODE_REVIEW, "学校当前规则要求教师课表导入统一经教务审核后生效。");
        }
        if (validRows.isEmpty()) {
            return new PolicyDecision(MODE_DIRECT, "请先修正预检错误后再次上传。");
        }
        if (validRows.stream().anyMatch(row -> row.replacement() != null)) {
            return new PolicyDecision(MODE_REVIEW, "已排课次的调整需要教务审核。");
        }
        boolean hasCrossClass = validRows.stream().anyMatch(r -> !r.ownClass());
        if (hasCrossClass) {
            return new PolicyDecision(MODE_REVIEW, "包含非本人任课教学班，按权限规则须提交教务审核。");
        }
        // 检查目标教学班是否已有排课（变更已有课表需教务审核）
        Set<String> checkedClasses = new HashSet<>();
        for (NormalizedScheduleRow row : validRows) {
            if (checkedClasses.add(row.teachingClassId())) {
                long existing = scheduleMapper.countPage(row.semesterId(), row.teachingClassId(),
                        null, null, null, null, null, null);
                if (existing > 0) {
                    return new PolicyDecision(MODE_REVIEW,
                            "教学班 " + row.classCode() + " 已有排课记录，调整或增补课次须经教务审核。");
                }
            }
        }
        return new PolicyDecision(MODE_DIRECT, "全部为本人任课教学班的新增排课且无冲突，确认后可直接导入。");
    }

    private List<NormalizedScheduleRow> loadValidRows(String batchId) {
        List<BatchRowRecord> rows = batchMapper.selectRows(batchId);
        List<NormalizedScheduleRow> result = new ArrayList<>();
        for (BatchRowRecord r : rows) {
            if (r.getErrorDetail() == null && r.getNormalizedJson() != null && !r.getNormalizedJson().isBlank()) {
                try {
                    result.add(objectMapper.readValue(r.getNormalizedJson(), NormalizedScheduleRow.class));
                } catch (IOException e) {
                    throw new BizException(ErrorCode.SYS_INTERNAL, "课表预检数据解析失败");
                }
            }
        }
        return result;
    }

    private List<ScopeItem> buildScope(List<NormalizedScheduleRow> rows) {
        Map<String, List<NormalizedScheduleRow>> grouped = new LinkedHashMap<>();
        for (NormalizedScheduleRow r : rows) {
            grouped.computeIfAbsent(r.teachingClassId(), k -> new ArrayList<>()).add(r);
        }
        List<ScopeItem> scope = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            List<NormalizedScheduleRow> list = entry.getValue();
            NormalizedScheduleRow first = list.get(0);
            int sessions = list.stream().mapToInt(NormalizedScheduleRow::sessionCount).sum();
            scope.add(new ScopeItem(first.teachingClassId(), first.classCode(), first.courseName(),
                    first.teacherName(), list.size(), sessions, first.ownClass()));
        }
        return scope;
    }

    private List<ConflictItem> extractConflicts(List<RowIssue> issues) {
        List<ConflictItem> list = new ArrayList<>();
        for (RowIssue issue : issues) {
            if (issue.code() != null && issue.code().startsWith("CONFLICT_")) {
                String dim = issue.code().contains("TEACHER") ? "TEACHER"
                        : issue.code().contains("ROOM") ? "ROOM" : "CLASS";
                list.add(new ConflictItem(issue.row(), dim, issue.message(), issue.rawValue()));
            }
        }
        return list;
    }

    private BatchRecord requireBatch(String batchId) {
        BatchRecord batch = batchId == null ? null : batchMapper.selectBatch(batchId);
        if (batch == null) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "导入批次不存在：" + batchId);
        return batch;
    }

    private void requireTeacherOrManager(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        boolean ok = actor.permissions().contains("academic:teaching") || canManage(actor);
        if (!ok) throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅任课教师或教务管理员可导入课表");
    }

    private void requireManager(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        if (!canManage(actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅教务管理员可审核课表变更");
        }
    }

    public static boolean canManage(Actor actor) {
        return actor != null && actor.permissions().contains("academic:manage")
                && actor.scopes().stream().anyMatch(scope -> "ALL".equals(scope.type()) && "*".equals(scope.id()));
    }

    private void notifyEvent(String bizId, String recipient, String template, String title, String body, String path) {
        NotificationOutboxService outbox = notificationOutbox.getIfAvailable();
        if (outbox == null || recipient == null || recipient.isBlank()) return;
        outbox.append(new NotificationOutboxService.Event(
                Ids.next(), "SCHEDULE_IMPORT", bizId, recipient, "IN_APP", template,
                Map.of("title", title, "body", body), path));
    }

    private ChangeRequestView toView(ChangeRequestRow r) {
        String label = switch (r.status()) {
            case "PENDING_REVIEW" -> "待教务审核";
            case "APPROVED" -> "已通过并导入";
            case "REJECTED" -> "已驳回";
            default -> r.status();
        };
        return new ChangeRequestView(r.id(), r.batchId(), r.semesterId(), r.semesterName(),
                r.applicantId(), r.applicantName(), r.status(), label, r.reason(), r.summaryJson(),
                r.reviewerId(), r.reviewComment(), r.reviewedAt(), r.createdAt());
    }

    private record PolicyDecision(String mode, String reason) {}
}
