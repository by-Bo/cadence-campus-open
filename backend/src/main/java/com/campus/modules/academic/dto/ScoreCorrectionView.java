package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 更正历史条目（对外视图，不直接暴露数据库模型）。
 */
public record ScoreCorrectionView(String id, String scoreRecordId, BigDecimal oldScore,
                                  BigDecimal newScore, String reason, String operatorId,
                                  LocalDateTime correctedAt) {
}
