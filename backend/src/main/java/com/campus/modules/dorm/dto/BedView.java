package com.campus.modules.dorm.dto;

public record BedView(String bedId, String bedCode, boolean enabled, boolean occupied,
                      String studentId, String studentName, Long occupiedSince) {}
