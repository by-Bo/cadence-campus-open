package com.campus.modules.activity.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActivityRequest(
        @NotBlank @Size(max = 255) String title,
        String spaceId,
        @NotNull Long startsAt,
        @NotNull Long endsAt,
        @Min(0) int quota,
        String status) {
}
