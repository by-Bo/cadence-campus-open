package com.campus.modules.academic.service;

import com.campus.modules.academic.model.ScoreItem;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 成绩计算：分项加权总分与等级。
 *
 * <p>口径：{@code total = Σ(score_i / maxScore_i × weight_i)}，其中 {@code Σ weight_i = 100}。
 * 分项满分统一为 100 时退化为常见的"分项分 × 权重百分比"加权；满分不是 100 时先按满分归一化，
 * 避免不同满分的分项直接相加。结果按 {@link RoundingMode#HALF_UP} 保留 2 位小数。</p>
 *
 * <p>等级阈值：≥90 优秀 / ≥80 良好 / ≥70 中等 / ≥60 及格 / 其余不及格。</p>
 */
@Component
public class ScoreCalculator {

    public static final BigDecimal FULL_WEIGHT = new BigDecimal("100");
    private static final int DIVISION_SCALE = 8;
    private static final int TOTAL_SCALE = 2;

    private static final BigDecimal EXCELLENT = new BigDecimal("90");
    private static final BigDecimal GOOD = new BigDecimal("80");
    private static final BigDecimal AVERAGE = new BigDecimal("70");
    private static final BigDecimal PASS = new BigDecimal("60");

    public static final String LEVEL_EXCELLENT = "优秀";
    public static final String LEVEL_GOOD = "良好";
    public static final String LEVEL_AVERAGE = "中等";
    public static final String LEVEL_PASS = "及格";
    public static final String LEVEL_FAIL = "不及格";

    /**
     * @param items  该教学班的分项定义
     * @param scores 分项 ID → 分值（缺失表示未录入）
     * @return 总分；一项都没录入时返回 {@code null}
     */
    public BigDecimal total(List<ScoreItem> items, Map<String, BigDecimal> scores) {
        BigDecimal sum = BigDecimal.ZERO;
        boolean any = false;
        for (ScoreItem item : items) {
            BigDecimal raw = scores.get(item.getId());
            if (raw == null) {
                continue;
            }
            any = true;
            BigDecimal normalized = raw.divide(item.getMaxScore(), DIVISION_SCALE, RoundingMode.HALF_UP);
            sum = sum.add(normalized.multiply(item.getWeight()));
        }
        return any ? sum.setScale(TOTAL_SCALE, RoundingMode.HALF_UP) : null;
    }

    public String level(BigDecimal total) {
        if (total == null) {
            return null;
        }
        if (total.compareTo(EXCELLENT) >= 0) {
            return LEVEL_EXCELLENT;
        }
        if (total.compareTo(GOOD) >= 0) {
            return LEVEL_GOOD;
        }
        if (total.compareTo(AVERAGE) >= 0) {
            return LEVEL_AVERAGE;
        }
        if (total.compareTo(PASS) >= 0) {
            return LEVEL_PASS;
        }
        return LEVEL_FAIL;
    }

    public BigDecimal weightSum(List<ScoreItem> items) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ScoreItem item : items) {
            sum = sum.add(item.getWeight());
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }
}
