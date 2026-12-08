package com.campus.modules.academic.dto;

import java.util.List;

/**
 * 单个学生的成绩录入请求。
 */
public record ScoreEntryRequest(List<ScoreValue> items) {
}
