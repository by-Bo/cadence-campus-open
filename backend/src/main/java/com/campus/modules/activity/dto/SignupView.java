package com.campus.modules.activity.dto;

public record SignupView(
        String id,
        String activityId,
        String accountId,
        String owner,
        String status,
        Long createdAt,
        Long cancelledAt,
        Long checkedAt) {
}
