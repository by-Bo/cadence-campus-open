package com.campus.modules.reservation.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReservationRecord(
        String id,
        String accountId,
        String owner,
        String resourceId,
        String roomId,
        String bizNo,
        LocalDate date,
        int startMinute,
        int endMinute,
        int people,
        boolean projector,
        String purpose,
        String status,
        int version,
        LocalDateTime reviewDeadline,
        LocalDateTime checkedAt,
        LocalDateTime createdAt,
        String buildingCode,
        String reason) {
}
