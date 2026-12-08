package com.campus.modules.academic.dto;

import java.math.BigDecimal;

/**
 * 单个分项的成绩（score 为 null 表示未录入）。
 */
public record ItemScoreView(String scoreItemId, String itemCode, String itemName,
                            BigDecimal weight, BigDecimal maxScore, BigDecimal score) {
}
