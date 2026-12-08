package com.campus.modules.analytics.dto;

import java.time.LocalDate;
import java.util.List;

/** Focused fault / backlog alerts with the same date window as the overview. */
public record AlertView(LocalDate from, LocalDate through, List<Alert> alerts) {
    public AlertView { alerts = List.copyOf(alerts); }

    public record Alert(String code, String level, String spaceId, String spaceName, String categoryCode,
                        long count, LocalDate windowFrom, LocalDate windowTo, String message) {}
}
