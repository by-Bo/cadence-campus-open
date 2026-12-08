package com.campus.modules.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Backfill requires separate authorization and service validation of reservationId, reason and actualTime. */
public record CheckInRequest(String code, @NotNull Mode mode, String reservationId,
                             @Size(max=500) String reason, Long actualTime) {
    public enum Mode { SCAN, MANUAL_CODE, BACKFILL }
}
