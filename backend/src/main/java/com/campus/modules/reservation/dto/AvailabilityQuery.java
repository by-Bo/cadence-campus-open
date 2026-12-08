package com.campus.modules.reservation.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
public record AvailabilityQuery(@NotNull LocalDate date, @Min(0) @Max(1435) Integer start,
                                @Min(5) @Max(1440) int duration, @Min(1) int people,
                                boolean projector, String building) {}
