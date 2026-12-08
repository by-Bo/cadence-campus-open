package com.campus.modules.activity.dto;

public record ActivityView(
        String id,
        String title,
        String spaceId,
        long startsAt,
        long endsAt,
        int quota,
        int remainQuota,
        String status,
        int version,
        long createdAt,
        SignupView signup) {
}
