package com.campus.modules.academic.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 创建课程。编码会去空格并转大写；{@code enabled} 为空时默认启用。
 */
public record CourseCreateRequest(@Size(max = 64) String courseCode,
                                   @Size(max = 128) String courseName,
                                   @NotNull BigDecimal credits,
                                   Boolean enabled) {
}
