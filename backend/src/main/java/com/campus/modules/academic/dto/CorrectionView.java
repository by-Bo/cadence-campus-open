package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 更正结果：包含旧值、新值、原因与更正后的总成绩，便于前端直接展示。
 */
public record CorrectionView(String correctionId, String scoreRecordId, String scoreItemId,
                             String itemName, BigDecimal oldScore, BigDecimal newScore,
                             String reason, BigDecimal oldTotal, BigDecimal newTotal,
                             String gradeLevel, LocalDateTime correctedAt) {
}
