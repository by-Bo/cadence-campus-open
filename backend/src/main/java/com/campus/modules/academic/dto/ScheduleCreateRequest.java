package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 新增排课：把"第 weekStart–weekEnd 周、每星期 weekday、第 periodId 节、教室 roomId"
 * 展开成逐周的具体课次。
 */
public record ScheduleCreateRequest(@Size(max = 64) String teachingClassId,
                                    @NotNull @Min(1) Integer weekStart,
                                    @NotNull @Min(1) Integer weekEnd,
                                    @NotNull @Min(1) @Max(7) Integer weekday,
                                    @Size(max = 64) String periodId,
                                    @Size(max = 64) String roomId) {
}
