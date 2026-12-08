package com.campus.modules.academic.dto;

import java.time.LocalDate;

/**
 * 冲突明细：type 为 TEACHER（教师）/ ROOM（教室）/ CLASS（教学班）。
 */
public record ScheduleConflictView(String type, String scheduleId,
                                   LocalDate bizDate, int week, int weekday,
                                   int startMinute, int endMinute,
                                   String teachingClassId, String classCode, String courseName,
                                   String teacherId, String teacherName,
                                   String roomId, String roomName,
                                   String message) {
}
