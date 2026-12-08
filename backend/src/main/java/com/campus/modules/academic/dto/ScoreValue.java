package com.campus.modules.academic.dto;

import java.math.BigDecimal;

/**
 * 一个分项的录入值。
 */
public record ScoreValue(String scoreItemId, BigDecimal score) {
}
