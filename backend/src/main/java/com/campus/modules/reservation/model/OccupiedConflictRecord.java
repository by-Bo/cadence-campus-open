package com.campus.modules.reservation.model;

import java.time.LocalDate;

public record OccupiedConflictRecord(
        String sourceType,
        String sourceId,
        String spaceId,
        LocalDate date,
        int slotStart) {
}
