package com.campus.modules.academic.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * 课次视图（A13 列表/详情）。
 *
 * <p>{@code roomId} 是空间主键，{@code roomCode} 是空间编码（前端 roomId 语义）；
 * {@code week} 与 {@code weekday} 由 {@code bizDate} 与学期开始日推导。</p>
 */
public record ScheduleView(String id, String semesterId, String semesterName,
                           int week, int weekday, LocalDate bizDate,
                           String teachingClassId, String classCode,
                           String courseId, String courseCode, String courseName,
                           String teacherId, String teacherName,
                           String roomId, String roomCode, String roomName,
                           String periodId, Integer periodNo, String periodName,
                           LocalTime startTime, LocalTime endTime,
                           int startMinute, int endMinute, String status) {
}
