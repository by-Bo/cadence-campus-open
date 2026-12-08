package com.campus.modules.attendance.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * M13 学生视角的考勤任务。canCheckIn 由服务端根据任务有效状态与本人记录状态计算。
 */
public record StudentAttendanceTaskView(String taskId,
                                        String classSessionId,
                                        String teachingClassId,
                                        String classCode,
                                        String semesterId,
                                        String semesterName,
                                        String courseId,
                                        String courseCode,
                                        String courseName,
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
                                        String myStatus,
                                        LocalDateTime myCheckedAt,
                                        boolean canCheckIn) {
}
