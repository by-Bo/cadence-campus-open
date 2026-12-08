package com.campus.modules.academic.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 修改教学班。学期、课程、教学班编码不可改；只允许换任课教师与调整容量。
 * 字段为 null 表示保持不变。
 */
public record TeachingClassUpdateRequest(@Size(max = 64) String teacherId,
                                          @Positive Integer capacity) {
}
