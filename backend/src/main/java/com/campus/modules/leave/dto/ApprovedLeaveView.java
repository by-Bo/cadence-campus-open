package com.campus.modules.leave.dto;

/** Read-only view of an approved leave consumed by attendance (C). */
public record ApprovedLeaveView(String id, String studentId, long startsAt, long endsAt, String status) {}
