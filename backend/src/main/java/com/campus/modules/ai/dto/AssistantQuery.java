package com.campus.modules.ai.dto;

import java.time.LocalDate;
import jakarta.validation.constraints.*;

public record AssistantQuery(@NotBlank String sessionId, @NotBlank @Size(max=2000) String question,
                             Slots overrides) {
    public record Slots(LocalDate date, Integer start, Integer duration, Integer people,
                        Boolean projector, String building) {}
}
