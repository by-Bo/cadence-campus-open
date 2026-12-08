package com.campus.modules.dorm.dto;

import java.util.List;

public record DormRoomView(String spaceId, String roomCode, String roomName, String buildingCode,
                           Integer floorNo, Integer capacity, int bedCount, int occupiedCount,
                           boolean enabled, List<BedView> beds) {
    public DormRoomView { beds = List.copyOf(beds); }
}
