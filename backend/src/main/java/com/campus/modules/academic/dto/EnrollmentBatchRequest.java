package com.campus.modules.academic.dto;

import java.util.List;

/**
 * 批量加入名单（一次最多 200 人，整批原子提交）。
 */
public record EnrollmentBatchRequest(List<String> studentIds) {
}
