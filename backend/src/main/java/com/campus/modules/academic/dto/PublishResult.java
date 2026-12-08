package com.campus.modules.academic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 发布结果。
 */
public record PublishResult(String releaseId, int releaseVersion, String status,
                            LocalDateTime publishedAt, int studentCount, int itemCount,
                            BigDecimal totalWeight) {
}
