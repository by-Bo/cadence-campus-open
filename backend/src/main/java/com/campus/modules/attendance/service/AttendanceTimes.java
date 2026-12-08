package com.campus.modules.attendance.service;

import com.campus.modules.attendance.model.AttendanceTaskRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 考勤时间换算与重叠判断。
 *
 * <p>课次时间以 {@code acad_class_session.biz_date + start_minute/end_minute} 为权威来源，
 * 这里换算成 Asia/Shanghai 本地墙钟时间，不复制、不落库。</p>
 */
public final class AttendanceTimes {

    private AttendanceTimes() {
    }

    public static LocalDateTime startOfSession(AttendanceTaskRow row) {
        return at(row.getSessionDate(), row.getStartMinute());
    }

    public static LocalDateTime endOfSession(AttendanceTaskRow row) {
        return at(row.getSessionDate(), row.getEndMinute());
    }

    public static LocalDateTime at(LocalDate date, int minuteOfDay) {
        return date.atStartOfDay().plusMinutes(minuteOfDay);
    }

    public static LocalTime timeOf(int minuteOfDay) {
        return LocalTime.of(minuteOfDay / 60, minuteOfDay % 60);
    }

    /** 半开区间重叠：[aStart, aEnd) 与 [bStart, bEnd) 有交集。 */
    public static boolean overlaps(LocalDateTime aStart, LocalDateTime aEnd,
                                   LocalDateTime bStart, LocalDateTime bEnd) {
        return aStart.isBefore(bEnd) && aEnd.isAfter(bStart);
    }
}
