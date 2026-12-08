package com.campus.modules.reservation.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
import com.campus.common.util.TimeSlots;
public record BookingRequest(@NotBlank String roomId, @NotNull LocalDate date,
                             @Min(0) @Max(1435) int start, @Min(5) @Max(1440) int duration,
                             @Min(1) int people, boolean projector, @NotBlank @Size(max=500) String purpose) {
    public TimeSlots.Window window() { return TimeSlots.fromDuration(date, start, duration); }
}
