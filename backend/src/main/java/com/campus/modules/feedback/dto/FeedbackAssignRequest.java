package com.campus.modules.feedback.dto;

/** Cross-department dispatch; blank assignee falls back to the department's first enabled account. */
public record FeedbackAssignRequest(String assigneeId, String note) {}
