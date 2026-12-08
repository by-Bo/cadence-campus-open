package com.campus.modules.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * A17 人工更正。status 只能取 PRESENT / LATE / ABSENT / LEAVE。
 *
 * <p>checkedAt 为空时：PRESENT/LATE 取服务端当前时间；ABSENT/LEAVE 清空签到时间。</p>
 */
public record AttendanceCorrectionRequest(@NotBlank @Size(max = 32) String status,
                                         @NotBlank @Size(max = 500) String reason,
                                         LocalDateTime checkedAt) {
}
