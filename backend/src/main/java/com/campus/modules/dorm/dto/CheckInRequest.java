package com.campus.modules.dorm.dto;

/** Check-in (A21): assign a free bed to a student. */
public record CheckInRequest(String bedId, String studentId, Long startsAt, String reason) {}
