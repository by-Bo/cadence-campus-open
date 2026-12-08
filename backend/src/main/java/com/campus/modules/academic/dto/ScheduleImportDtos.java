package com.campus.modules.academic.dto;

import com.campus.framework.batch.BatchImportService.RowIssue;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 教师课表批量导入（预览、确认、审核）DTO 契约。
 */
public final class ScheduleImportDtos {
    private ScheduleImportDtos() {}

    /** 预检通过行在 sys_import_batch_row.normalized_json 中的序列化结构。 */
    public record NormalizedScheduleRow(
            String semesterId,
            String teachingClassId,
            String classCode,
            String courseName,
            String teacherId,
            String teacherName,
            int weekStart,
            int weekEnd,
            int weekday,
            String periodId,
            int periodNo,
            String periodName,
            String roomId,
            String roomCode,
            int sessionCount,
            boolean ownClass,
            ScheduleReplacement replacement
    ) {}

    public record ScheduleReplacement(String scheduleId, LocalDate beforeDate, String beforeRoomId,
                                      String beforePeriodId, LocalDate afterDate) {}

    public record ScopeItem(
            String teachingClassId,
            String classCode,
            String courseName,
            String teacherName,
            int rowCount,
            int sessionCount,
            boolean ownClass
    ) {}

    public record ConflictItem(
            int row,
            String dimension,
            String message,
            String rawValue
    ) {}

    public record PreviewView(
            String batchId,
            String fileName,
            String semesterId,
            String semesterName,
            int totalRows,
            int validRows,
            int invalidRows,
            int totalSessions,
            boolean canConfirm,
            String approvalMode,
            String approvalReason,
            List<ScopeItem> scope,
            List<ConflictItem> conflicts,
            List<RowIssue> issues,
            List<RowIssue> warnings
    ) {}

    public record ConfirmRequest(String reason) {}

    public record ConfirmOutcome(
            String mode,
            String status,
            String batchId,
            String requestId,
            int importedRows,
            int importedSessions,
            String message
    ) {}

    public record ChangeRequestRow(
            String id,
            String batchId,
            String semesterId,
            String semesterName,
            String applicantId,
            String applicantName,
            String status,
            String reason,
            String summaryJson,
            String reviewerId,
            String reviewComment,
            LocalDateTime reviewedAt,
            LocalDateTime createdAt
    ) {}

    public record ChangeRequestView(
            String id,
            String batchId,
            String semesterId,
            String semesterName,
            String applicantId,
            String applicantName,
            String status,
            String statusLabel,
            String reason,
            String summary,
            String reviewerId,
            String reviewComment,
            LocalDateTime reviewedAt,
            LocalDateTime createdAt
    ) {}

    public record ReviewDecisionRequest(String comment) {}
}
