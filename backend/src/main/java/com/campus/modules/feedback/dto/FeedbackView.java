package com.campus.modules.feedback.dto;

import java.util.List;

public record FeedbackView(String id, String submitterId, String submitterName, String categoryCode,
                           String categoryLabel, String description, String status, String statusLabel,
                           int version, String assigneeId, String assigneeName, String departmentRole,
                           Integer rating, String ratingComment, Long ratedAt, Long closedAt,
                           boolean overdue, List<String> allowedActions, List<TimelineItem> timeline) {
    public FeedbackView {
        allowedActions = List.copyOf(allowedActions);
        timeline = List.copyOf(timeline);
    }

    public record TimelineItem(String actionCode, String actionLabel, String fromStatus, String toStatus,
                               String note, String actorName, long at) {}
}
