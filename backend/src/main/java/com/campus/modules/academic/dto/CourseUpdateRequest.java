package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 修改课程。只允许改名称与学分；课程编码与状态不通过本接口修改。
 */
public record CourseUpdateRequest(@Size(max = 128) String courseName,
                                   BigDecimal credits) {
}
