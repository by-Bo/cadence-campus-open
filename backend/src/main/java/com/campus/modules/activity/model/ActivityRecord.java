package com.campus.modules.activity.model;

import java.time.LocalDateTime;

public record ActivityRecord(
        String id,
        String title,
        String spaceId,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        int quota,
        int remainQuota,
        String status,
        int version,
        LocalDateTime createdAt,
        String signupId,
        String signupStatus,
        LocalDateTime signupCheckedAt) {
}
