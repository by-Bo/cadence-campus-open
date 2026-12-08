package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;

/**
 * 新增或修改节次。
 */
public record PeriodRequest(@NotNull @Min(1) Integer periodNo,
                            @Size(max = 64) String name,
                            @NotNull LocalTime startTime,
                            @NotNull LocalTime endTime) {
}
