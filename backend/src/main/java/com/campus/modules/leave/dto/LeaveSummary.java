package com.campus.modules.leave.dto;

public record LeaveSummary(String id, String studentId, String studentName, String className,
                           long startsAt, long endsAt, String reason, String status, String statusLabel,
                           boolean overdue, int attachmentCount) {}
