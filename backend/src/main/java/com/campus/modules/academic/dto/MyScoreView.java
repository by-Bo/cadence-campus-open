package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * M11 学生端成绩：仅来自 status=PUBLISHED 的发布版本。
 */
public record MyScoreView(String releaseId, int releaseVersion,
                          String semesterId, String semesterName,
                          String teachingClassId, String classCode,
                          String courseId, String courseCode, String courseName,
                          String teacherName, LocalDateTime publishedAt,
                          BigDecimal total, String gradeLevel, List<ItemScoreView> items) {
}
