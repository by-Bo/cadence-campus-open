package com.campus.modules.academic.dto;

import java.util.List;

/**
 * 批量录入中的一个学生。studentId 为空表示使用外层 studentId（保留扩展余地）。
 */
public record StudentScoreEntry(String studentId, List<ScoreValue> items) {
}
