package com.campus.modules.attendance.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 考勤任务列表项 / 详情主体。status 为按时间推导后的有效状态。
 */
public record AttendanceTaskView(String id,
                                 String classSessionId,
                                 String teachingClassId,
                                 String classCode,
                                 String semesterId,
                                 String semesterName,
                                 String courseId,
                                 String courseCode,
                                 String courseName,
                                 String teacherId,
                                 String teacherName,
                                 LocalDate sessionDate,
                                 LocalTime startTime,
                                 LocalTime endTime,
                                 int startMinute,
                                 int endMinute,
                                 LocalDateTime opensAt,
                                 LocalDateTime closesAt,
                                 LocalDateTime lateAt,
                                 String status,
                                 String cancelReason,
                                 LocalDateTime createdAt,
                                 LocalDateTime updatedAt) {
}
