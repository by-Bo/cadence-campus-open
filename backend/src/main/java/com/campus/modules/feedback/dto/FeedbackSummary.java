package com.campus.modules.feedback.dto;

public record FeedbackSummary(String id, String submitterId, String submitterName, String categoryCode,
                              String categoryLabel, String description, String status, String statusLabel,
                              String assigneeName, Integer rating, Long createdAt, Long updatedAt) {}
