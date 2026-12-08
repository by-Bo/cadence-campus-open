package com.campus.modules.reservation.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record OpenRuleRequest(
        @NotBlank String resourceId,
        @NotEmpty List<@Min(1) @Max(7) Integer> weekdays,
        @Min(0) int start,
        @Min(5) int end,
        boolean enabled) {
    public OpenRuleRequest {
        weekdays = List.copyOf(weekdays);
    }
}
