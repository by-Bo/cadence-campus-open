package com.campus.modules.analytics.dto;

import java.time.LocalDate;
import java.util.List;

public record OverviewView(LocalDate from, LocalDate through, String spaceId, long days,
                           List<MetricCard> metrics) {
    public OverviewView { metrics = List.copyOf(metrics); }
}
