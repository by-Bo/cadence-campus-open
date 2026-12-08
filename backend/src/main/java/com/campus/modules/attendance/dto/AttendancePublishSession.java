package com.campus.modules.attendance.dto;

import java.time.LocalDate;

public record AttendancePublishSession(String classSessionId, String teachingClassId, String classCode,
                                       String courseName, LocalDate sessionDate, int startMinute, int endMinute) {}
