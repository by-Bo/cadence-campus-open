package com.campus.modules.academic.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.*;
import com.campus.common.util.TimeSlots;

public record ClassSessionRequest(@NotBlank String teachingClassId, @NotBlank String roomId,
                                  @NotNull LocalDate date, @Min(0) int start, @Max(1440) int end,
                                  String previewToken, @Size(max=500) String reason) {
    public TimeSlots.Window window() { return new TimeSlots.Window(date, start, end); }
}
