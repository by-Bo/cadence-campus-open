package com.campus.modules.analytics.dto;

/** One fact-level row behind a metric; same filters as the overview it drills down from. */
public record DrilldownRow(String id, String spaceId, String spaceName, String bizDate, String dimension,
                           String status, Integer minutes, Long occurredAt, String detail) {}
