package com.campus.modules.reservation.dto;

public record OpenRuleView(
        String id,
        String resourceId,
        int weekday,
        int start,
        int end,
        boolean enabled) {
}
