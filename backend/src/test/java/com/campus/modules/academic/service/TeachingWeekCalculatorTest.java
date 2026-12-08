package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 教学周次换算的边界用例。
 *
 * <p>学期：2026-09-07（周一）~ 2027-01-10（周日），共 18 周。</p>
 */
class TeachingWeekCalculatorTest {

    private static final LocalDate START = LocalDate.of(2026, 9, 7);
    private static final LocalDate END = LocalDate.of(2027, 1, 10);

    private final TeachingWeekCalculator calculator = new TeachingWeekCalculator();

    @Test
    @DisplayName("8 天起算：18 周学期在第 18 周最后一天结束")
    void countsTotalWeeks() {
        assertThat(calculator.totalWeeks(START, END)).isEqualTo(18);
        assertThat(calculator.totalWeeks(START, START)).isEqualTo(1);
        assertThat(calculator.totalWeeks(START, START.plusDays(6))).isEqualTo(1);
        assertThat(calculator.totalWeeks(START, START.plusDays(7))).isEqualTo(2);
    }

    @Test
    @DisplayName("周次计算：第 1 周为开始日所在周，每 7 天递增")
    void computesWeekOf() {
        assertThat(calculator.weekOf(START, START, END)).isEqualTo(1);
        assertThat(calculator.weekOf(START.plusDays(6), START, END)).isEqualTo(1);
        assertThat(calculator.weekOf(START.plusDays(7), START, END)).isEqualTo(2);
        assertThat(calculator.weekOf(END, START, END)).isEqualTo(18);
    }

    @Test
    @DisplayName("周次计算：学期范围外必须报错，不能静默返回错误周次")
    void rejectsDatesOutsideSemester() {
        assertThatThrownBy(() -> calculator.weekOf(START.minusDays(1), START, END))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
        assertThatThrownBy(() -> calculator.weekOf(END.plusDays(1), START, END))
                .isInstanceOf(BizException.class);
    }

    @Test
    @DisplayName("反算日期：周次 + 星期几对应到具体自然日")
    void resolvesDateFromWeekAndWeekday() {
        assertThat(calculator.dateOf(1, 1, START, END)).isEqualTo(START);
        assertThat(calculator.dateOf(1, 7, START, END)).isEqualTo(START.plusDays(6));
        assertThat(calculator.dateOf(2, 1, START, END)).isEqualTo(START.plusDays(7));
        assertThat(calculator.dateOf(18, 7, START, END)).isEqualTo(END);
    }

    @Test
    @DisplayName("反算日期：越界周次、非法星期、超出学期都要报错")
    void rejectsInvalidWeekOrWeekday() {
        assertThatThrownBy(() -> calculator.dateOf(0, 1, START, END)).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> calculator.dateOf(1, 0, START, END)).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> calculator.dateOf(1, 8, START, END)).isInstanceOf(BizException.class);
        assertThatThrownBy(() -> calculator.dateOf(19, 1, START, END)).isInstanceOf(BizException.class);
    }

    @Test
    @DisplayName("范围判断是闭区间")
    void checksSemesterRange() {
        assertThat(calculator.inSemester(START, START, END)).isTrue();
        assertThat(calculator.inSemester(END, START, END)).isTrue();
        assertThat(calculator.inSemester(START.minusDays(1), START, END)).isFalse();
        assertThat(calculator.inSemester(END.plusDays(1), START, END)).isFalse();
    }

    @Test
    @DisplayName("结束日期早于开始日期直接拒绝")
    void rejectsReversedRange() {
        assertThatThrownBy(() -> calculator.totalWeeks(END, START))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(ErrorCode.PARAM_INVALID);
    }
}
