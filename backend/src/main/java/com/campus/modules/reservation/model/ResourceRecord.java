package com.campus.modules.reservation.model;

public record ResourceRecord(
        String id,
        String spaceId,
        String roomId,
        String number,
        String name,
        String location,
        String buildingCode,
        Integer floorNo,
        int capacity,
        String equipmentJson,
        boolean autoApprove,
        boolean enabled,
        Integer open,
        Integer close) {
}
