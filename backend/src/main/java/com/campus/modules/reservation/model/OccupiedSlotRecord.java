package com.campus.modules.reservation.model;

import java.time.LocalDate;

public record OccupiedSlotRecord(
        String spaceId,
        LocalDate date,
        int slotStart,
        String sourceType,
        String sourceId,
        String reservationStatus) {
}
