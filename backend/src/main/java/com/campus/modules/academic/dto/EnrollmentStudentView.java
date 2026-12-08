package com.campus.modules.academic.dto;

import java.time.LocalDateTime;

/**
 * 教学班名单中的学生。学号与姓名来自账号表，缺失时为 null。
 */
public record EnrollmentStudentView(String enrollmentId, String studentId, String studentNo,
                                    String studentName, LocalDateTime joinedAt) {
}
