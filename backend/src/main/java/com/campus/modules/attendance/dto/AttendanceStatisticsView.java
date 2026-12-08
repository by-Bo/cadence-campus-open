package com.campus.modules.attendance.dto;

/**
 * 单任务考勤统计。
 *
 * <p>口径：</p>
 * <ul>
 *   <li>totalStudents：任务创建时的名单快照人数</li>
 *   <li>presentCount / lateCount / absentCount / leaveCount：att_record 当前状态计数</li>
 *   <li>checkedCount：已经签到人数 = presentCount + lateCount</li>
 *   <li>attendanceRate：(presentCount + lateCount) / (totalStudents - leaveCount)，分母为 0 时为 null</li>
 * </ul>
 *
 * <p>未关闭任务中，未签到学生仍暂记为 ABSENT，因此 absentCount 包含"尚未签到"。</p>
 */
public record AttendanceStatisticsView(int totalStudents,
                                       int presentCount,
                                       int lateCount,
                                       int absentCount,
                                       int leaveCount,
                                       int checkedCount,
                                       Double attendanceRate) {
}
