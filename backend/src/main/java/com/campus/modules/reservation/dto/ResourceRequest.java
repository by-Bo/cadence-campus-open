package com.campus.modules.reservation.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record ResourceRequest(
        @NotBlank String spaceId,
        @Min(1) int capacity,
        List<String> equipment,
        boolean autoApprove,
        boolean enabled) {
    public ResourceRequest {
        equipment = equipment == null ? List.of() : List.copyOf(equipment);
    }
}
