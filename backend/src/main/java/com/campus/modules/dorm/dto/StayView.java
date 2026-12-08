package com.campus.modules.dorm.dto;

/** A single stay record; active means endsAt is null. */
public record StayView(String id, String studentId, String studentName, String bedId, String bedCode,
                       String roomCode, String roomName, String buildingCode, Integer floorNo,
                       long startsAt, Long endsAt, boolean active, String stayType, String changeReason) {}
