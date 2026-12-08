package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 课程视图。{@code status} 由数据库 {@code enabled} 推导：ENABLED / DISABLED。
 */
public record CourseView(String id, String courseCode, String courseName, BigDecimal credits,
                         String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
