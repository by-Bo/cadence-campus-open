package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 冲突预检查请求：与新增排课同构，另可指定要排除的课次（修改场景）。
 */
public record ScheduleConflictCheckRequest(@Size(max = 64) String teachingClassId,
                                           @NotNull @Min(1) Integer weekStart,
                                           @NotNull @Min(1) Integer weekEnd,
                                           @NotNull @Min(1) @Max(7) Integer weekday,
                                           @Size(max = 64) String periodId,
                                           @Size(max = 64) String roomId,
                                           @Size(max = 64) String excludeScheduleId) {
}
