package com.campus.modules.academic.dto;

import java.time.LocalDateTime;

/**
 * 教学班视图（含学期、课程、教师与在册人数）。
 *
 * <p>{@code capacity} 为 null 表示不限制容量。教学班表没有状态列，
 * 因此这里不返回状态；学期是否启用通过 {@code semesterEnabled} 表达。</p>
 */
public record TeachingClassView(String id, String classCode,
                                String semesterId, String semesterName, boolean semesterEnabled,
                                String courseId, String courseCode, String courseName,
                                boolean courseEnabled,
                                String teacherId, String teacherName,
                                Integer capacity, long studentCount,
                                LocalDateTime createdAt, LocalDateTime updatedAt) {
}
