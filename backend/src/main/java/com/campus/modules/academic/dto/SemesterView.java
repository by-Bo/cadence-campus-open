package com.campus.modules.academic.dto;

import java.time.LocalDate;

/**
 * 学期视图。{@code totalWeeks} 由起止日期推导，不落库。
 */
public record SemesterView(String id, String semesterCode, String name, LocalDate startDate,
                           LocalDate endDate, boolean enabled, int totalWeeks) {
}
