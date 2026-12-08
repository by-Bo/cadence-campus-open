package com.campus.modules.academic.dto;

import java.util.List;

/**
 * 批量成绩录入请求（一次最多 200 个学生，整批原子提交）。
 */
public record ScoreBatchRequest(List<StudentScoreEntry> entries) {
}
