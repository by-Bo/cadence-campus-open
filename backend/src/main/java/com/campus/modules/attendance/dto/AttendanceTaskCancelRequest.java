package com.campus.modules.attendance.dto;

import jakarta.validation.constraints.Size;

/**
 * A16 取消考勤任务。仅允许未开始且无签到记录的任务取消。原因可选，仅留痕展示。
 */
public record AttendanceTaskCancelRequest(@Size(max = 500) String reason) {
}
