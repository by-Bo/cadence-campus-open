package com.campus.modules.academic.dto;

import java.time.LocalTime;

/**
 * 节次视图。
 */
public record PeriodView(String id, int periodNo, String name, LocalTime startTime, LocalTime endTime) {
}
