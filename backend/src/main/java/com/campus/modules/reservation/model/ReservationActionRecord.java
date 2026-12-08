package com.campus.modules.reservation.model;

import java.time.LocalDateTime;

public record ReservationActionRecord(
        String id,
        String actionCode,
        String fromStatus,
        String toStatus,
        String reason,
        LocalDateTime createdAt) {
}
