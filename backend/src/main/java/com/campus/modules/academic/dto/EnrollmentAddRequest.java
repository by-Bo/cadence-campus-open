package com.campus.modules.academic.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 单个加入名单。
 */
public record EnrollmentAddRequest(@NotBlank String studentId) {
}
