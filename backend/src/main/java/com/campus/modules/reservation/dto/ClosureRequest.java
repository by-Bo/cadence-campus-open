package com.campus.modules.reservation.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ClosureRequest(
        @NotNull LocalDate date,
        @Min(0) int start,
        @Min(5) int duration,
        @Size(max = 500) String reason) {
}
