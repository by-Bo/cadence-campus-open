package com.campus.modules.activity.model;

import java.time.LocalDateTime;

public record SignupRecord(
        String id,
        String activityId,
        String accountId,
        String owner,
        String status,
        LocalDateTime createdAt,
        LocalDateTime cancelledAt,
        LocalDateTime checkedAt) {
}
