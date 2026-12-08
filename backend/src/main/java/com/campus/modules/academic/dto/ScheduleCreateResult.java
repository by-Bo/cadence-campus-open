package com.campus.modules.academic.dto;

import java.util.List;

/**
 * 新增排课结果：一次请求按周展开后的课次清单。
 */
public record ScheduleCreateResult(String teachingClassId, int weekday, int weekStart, int weekEnd,
                                   int createdCount, List<ScheduleView> schedules) {
}
