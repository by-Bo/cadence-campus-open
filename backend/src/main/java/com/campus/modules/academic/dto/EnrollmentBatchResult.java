package com.campus.modules.academic.dto;

/**
 * 批量加入结果：本次新增人数与提交后的总人数。
 */
public record EnrollmentBatchResult(int added, long totalStudents) {
}
