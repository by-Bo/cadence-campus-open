package com.campus.modules.attendance.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * A16 创建考勤任务。
 *
 * <p>时间均为 Asia/Shanghai 本地墙钟时间（与库内 DATETIME(3) 一致）。
 * {@code lateAt} 可空：默认 opensAt + 10 分钟，且不超过 closesAt。</p>
 */
public record AttendanceTaskCreateRequest(@Size(max = 64) String teachingClassId,
                                          @Size(max = 64) String classSessionId,
                                          @NotNull LocalDateTime opensAt,
                                          @NotNull LocalDateTime closesAt,
                                          LocalDateTime lateAt) {
}
