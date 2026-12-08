package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 创建教学班。{@code capacity} 可选，为空表示不限制容量。
 */
public record TeachingClassCreateRequest(@Size(max = 64) String semesterId,
                                          @Size(max = 64) String courseId,
                                          @Size(max = 64) String classCode,
                                          @Size(max = 64) String teacherId,
                                          @Positive Integer capacity) {
}
