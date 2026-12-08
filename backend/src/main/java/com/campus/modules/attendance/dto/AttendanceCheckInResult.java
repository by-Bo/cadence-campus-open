package com.campus.modules.attendance.dto;

import java.time.LocalDateTime;

/**
 * 学生签到结果。重复请求返回同一记录（alreadyCheckedIn=true），不会覆盖首次签到时间。
 */
public record AttendanceCheckInResult(String taskId,
                                      String studentId,
                                      String status,
                                      LocalDateTime checkedAt,
                                      boolean alreadyCheckedIn,
                                      boolean late) {
}
