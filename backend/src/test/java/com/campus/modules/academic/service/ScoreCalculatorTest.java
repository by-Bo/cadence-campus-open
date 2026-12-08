package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.campus.modules.academic.model.ScoreItem;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 成绩计算口径（纯计算，不起 Spring 容器）。
 */
class ScoreCalculatorTest {

    private final ScoreCalculator calculator = new ScoreCalculator();

    private ScoreItem item(String id, String weight, String maxScore) {
        ScoreItem item = new ScoreItem();
        item.setId(id);
        item.setItemName(id);
        item.setWeight(new BigDecimal(weight));
        item.setMaxScore(new BigDecimal(maxScore));
        return item;
    }

    private Map<String, BigDecimal> scores(Object... pairs) {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put((String) pairs[i], new BigDecimal((String) pairs[i + 1]));
        }
        return map;
    }

    @Test
    @DisplayName("加权总分：85×30% + 90×70% = 88.50")
    void computesWeightedTotal() {
        List<ScoreItem> items = List.of(item("a", "30", "100"), item("b", "70", "100"));

        BigDecimal total = calculator.total(items, scores("a", "85", "b", "90"));

        assertThat(total).isEqualByComparingTo("88.50");
        assertThat(total.scale()).isEqualTo(2);
        assertThat(calculator.level(total)).isEqualTo("良好");
    }

    @Test
    @DisplayName("满分不是 100 时按满分归一化：40/50 × 100% = 80")
    void normalizesByMaxScore() {
        List<ScoreItem> items = List.of(item("a", "100", "50"));

        assertThat(calculator.total(items, scores("a", "40"))).isEqualByComparingTo("80.00");
    }

    @Test
    @DisplayName("HALF_UP 保留两位：10.005 进为 10.01")
    void roundsHalfUp() {
        List<ScoreItem> items = List.of(item("a", "100", "100"));

        assertThat(calculator.total(items, scores("a", "10.005"))).isEqualByComparingTo("10.01");
    }

    @Test
    @DisplayName("等级边界：90/80/70/60 为各自等级下界")
    void computesLevelBoundaries() {
        assertThat(calculator.level(new BigDecimal("100.00"))).isEqualTo("优秀");
        assertThat(calculator.level(new BigDecimal("90.00"))).isEqualTo("优秀");
        assertThat(calculator.level(new BigDecimal("89.99"))).isEqualTo("良好");
        assertThat(calculator.level(new BigDecimal("80.00"))).isEqualTo("良好");
        assertThat(calculator.level(new BigDecimal("79.99"))).isEqualTo("中等");
        assertThat(calculator.level(new BigDecimal("70.00"))).isEqualTo("中等");
        assertThat(calculator.level(new BigDecimal("69.99"))).isEqualTo("及格");
        assertThat(calculator.level(new BigDecimal("60.00"))).isEqualTo("及格");
        assertThat(calculator.level(new BigDecimal("59.99"))).isEqualTo("不及格");
        assertThat(calculator.level(new BigDecimal("0.00"))).isEqualTo("不及格");
        assertThat(calculator.level(null)).isNull();
    }

    @Test
    @DisplayName("未录入任何分项时总分为 null，不会当成 0")
    void returnsNullWhenNothingEntered() {
        List<ScoreItem> items = List.of(item("a", "50", "100"), item("b", "50", "100"));

        assertThat(calculator.total(items, scores("a", "80"))).isEqualByComparingTo("40.00");
        assertThat(calculator.total(items, Map.of())).isNull();
    }

    @Test
    @DisplayName("权重合计校验：30+70=100；33.33+66.67=100；30+60≠100")
    void sumsWeightsExactly() {
        assertThat(calculator.weightSum(List.of(item("a", "30", "100"), item("b", "70", "100"))))
                .isEqualByComparingTo("100");
        assertThat(calculator.weightSum(List.of(item("a", "33.33", "100"), item("b", "66.67", "100"))))
                .isEqualByComparingTo("100");
        assertThat(calculator.weightSum(List.of(item("a", "30", "100"), item("b", "60", "100"))))
                .isNotEqualTo(new BigDecimal("100"));
        assertThat(calculator.weightSum(List.of(item("a", "33.33", "100"), item("b", "66.67", "100")))
                .compareTo(ScoreCalculator.FULL_WEIGHT)).isZero();
    }

    @Test
    @DisplayName("无浮点误差：0.1+0.2 类问题不出现，始终使用 BigDecimal")
    void avoidsFloatingPointNoise() {
        List<ScoreItem> items = List.of(item("a", "33.33", "100"), item("b", "66.67", "100"));

        BigDecimal total = calculator.total(items, scores("a", "100", "b", "100"));

        assertThat(total.toPlainString()).isEqualTo("100.00");
    }
}
