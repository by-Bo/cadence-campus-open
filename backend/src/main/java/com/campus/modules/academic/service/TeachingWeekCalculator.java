package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/**
 * 教学周次换算。
 *
 * <p>口径（团队约定）：学期 {@code startDate} 所在周为第 1 周，之后每 7 天递增一周，
 * 即 {@code week = floor((date - startDate) / 7) + 1}；周一至周日分别对应 1..7。</p>
 *
 * <p>本类只做算术与范围判定；"学期开始日期必须是星期一"属于学期业务规则，
 * 由 {@link SemesterService} 在写入时校验，此处不重复施加。</p>
 */
@Component
public class TeachingWeekCalculator {

    private static final int DAYS_PER_WEEK = 7;

    /** 学期覆盖的自然日总数对应的周数（不足一周按一周计）。 */
    public int totalWeeks(LocalDate startDate, LocalDate endDate) {
        requireRange(startDate, endDate);
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        return (int) (days / DAYS_PER_WEEK) + 1;
    }

    /** 日期是否落在学期范围内（闭区间）。 */
    public boolean inSemester(LocalDate date, LocalDate startDate, LocalDate endDate) {
        requireRange(startDate, endDate);
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    /**
     * 计算教学周次。
     *
     * @throws BizException 日期早于学期开始或晚于学期结束时抛出 {@link ErrorCode#PARAM_INVALID}
     */
    public int weekOf(LocalDate date, LocalDate startDate, LocalDate endDate) {
        if (!inSemester(date, startDate, endDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "日期 " + date + " 不在学期 " + startDate + " ~ " + endDate + " 范围内");
        }
        long days = ChronoUnit.DAYS.between(startDate, date);
        return (int) (days / DAYS_PER_WEEK) + 1;
    }

    /**
     * 由教学周次与星期几反算日期。
     *
     * @param week    教学周次，从 1 开始
     * @param weekday 星期几，1=周一 … 7=周日
     * @throws BizException 周次或星期非法，或换算出的日期超出学期范围
     */
    public LocalDate dateOf(int week, int weekday, LocalDate startDate, LocalDate endDate) {
        requireRange(startDate, endDate);
        if (week < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "教学周次必须大于等于 1");
        }
        if (weekday < DayOfWeek.MONDAY.getValue() || weekday > DayOfWeek.SUNDAY.getValue()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "星期必须在 1 至 7 之间");
        }
        LocalDate date = startDate.plusDays((long) (week - 1) * DAYS_PER_WEEK + (weekday - 1));
        if (!inSemester(date, startDate, endDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "第 " + week + " 周星期 " + weekday + " 换算出的日期 " + date + " 超出学期范围");
        }
        return date;
    }

    private void requireRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期起止日期不能为空");
        }
        if (endDate.isBefore(startDate)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "学期结束日期不能早于开始日期");
        }
    }
}
