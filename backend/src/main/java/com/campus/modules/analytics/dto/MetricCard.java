package com.campus.modules.analytics.dto;

import java.math.BigDecimal;
import java.util.List;

/** Metric card. Denominator zero yields state NO_DATA and a null value (never 0%). */
public record MetricCard(String code, String name, long numerator, long denominator, BigDecimal value,
                         String unit, String state, String formula) {
    public static final String OK = "OK";
    public static final String NO_DATA = "NO_DATA";

    public static MetricCard ratio(String code, String name, long numerator, long denominator, String formula) {
        if (denominator <= 0) return new MetricCard(code, name, numerator, denominator, null, "RATIO", NO_DATA, formula);
        BigDecimal value = BigDecimal.valueOf(numerator)
                .divide(BigDecimal.valueOf(denominator), 4, java.math.RoundingMode.HALF_UP);
        return new MetricCard(code, name, numerator, denominator, value, "RATIO", OK, formula);
    }

    public static MetricCard absolute(String code, String name, BigDecimal value, String unit, String formula) {
        return new MetricCard(code, name, 1, 1, value, unit, OK, formula);
    }

    public static MetricCard unavailable(String code, String name, String formula) {
        return new MetricCard(code, name, 0, 0, null, "RATIO", NO_DATA, formula);
    }
}
