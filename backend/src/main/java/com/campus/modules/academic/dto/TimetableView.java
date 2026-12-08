package com.campus.modules.academic.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 移动端课表条目（M09 学生 / 教师通用）。
 */
public record TimetableView(String scheduleId, String semesterId, int week, int weekday, LocalDate bizDate,
                            Integer periodNo, String periodName,
                            LocalTime startTime, LocalTime endTime,
                            String courseId, String courseCode, String courseName,
                            String teachingClassId, String classCode,
                            String teacherId, String teacherName,
                            String roomId, String roomCode, String roomName) {
}
