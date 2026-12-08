package com.campus.modules.leave.dto;

import java.util.List;

public record LeaveView(String id, String studentId, String studentName, String className,
                        String approverId, String approverName, long startsAt, long endsAt,
                        String reason, String status, String statusLabel, int version,
                        Long createdAt, Long updatedAt, boolean overdue,
                        boolean canWithdraw, boolean canClose, boolean canApprove,
                        boolean canReject, boolean canConfirmClose,
                        List<AttachmentView> attachments, List<TimelineItem> timeline) {
    public record AttachmentView(String id, String name, String mimeType, long sizeBytes) {}

    public record TimelineItem(String actionCode, String actionLabel, String fromStatus, String toStatus,
                               String reason, String actorName, long at) {}
}
