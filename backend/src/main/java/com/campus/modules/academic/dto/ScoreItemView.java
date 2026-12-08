package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 成绩分项视图。weight 为百分数（同一教学班合计应为 100）。
 */
public record ScoreItemView(String id, String teachingClassId, String itemCode, String itemName,
                            BigDecimal weight, BigDecimal maxScore, int sortOrder,
                            LocalDateTime createdAt, LocalDateTime updatedAt) {
}
