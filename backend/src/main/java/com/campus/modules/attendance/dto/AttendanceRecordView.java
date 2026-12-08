package com.campus.modules.attendance.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * A17 考勤记录行。remark 为最近一次人工更正原因（correction_reason）。
 */
public record AttendanceRecordView(String id,
                                   String taskId,
                                   String studentId,
                                   String studentNo,
                                   String studentName,
                                   String status,
                                   LocalDateTime checkedAt,
                                   String source,
                                   String remark,
                                   LocalDate taskDate,
                                   LocalTime startTime,
                                   LocalTime endTime,
                                   String teachingClassId,
                                   String classCode,
                                   String courseName) {
}
