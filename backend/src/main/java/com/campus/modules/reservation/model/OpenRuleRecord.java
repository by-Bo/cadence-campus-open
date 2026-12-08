package com.campus.modules.reservation.model;

public record OpenRuleRecord(
        String id,
        String resourceId,
        int weekday,
        int startMinute,
        int endMinute,
        boolean enabled) {
}
