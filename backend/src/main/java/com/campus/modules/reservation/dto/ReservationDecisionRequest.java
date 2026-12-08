package com.campus.modules.reservation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReservationDecisionRequest(@NotNull Action action, @Size(max=500) String reason) {
    public enum Action { APPROVE, REJECT, CANCEL }
}
