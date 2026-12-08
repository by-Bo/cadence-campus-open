package com.campus.modules.attendance.dto;

/**
 * A16 任务详情：任务主体 + 数据库实时统计。
 */
public record AttendanceTaskDetailView(AttendanceTaskView task, AttendanceStatisticsView statistics) {
}
