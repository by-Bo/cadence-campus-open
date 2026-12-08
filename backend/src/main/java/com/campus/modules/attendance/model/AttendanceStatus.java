package com.campus.modules.attendance.model;

import java.time.LocalDateTime;

/**
 * 考勤状态常量与任务状态推导。
 *
 * <p>任务状态只持久化 {@link #TASK_NOT_STARTED} / {@link #TASK_CLOSED} / {@link #TASK_CANCELLED}；
 * {@link #TASK_OPEN} 永远由"当前时间是否落在 opens_at–closes_at 内"实时推导，
 * 因此不需要定时任务改状态，也不会出现库内状态与真实时间不一致。</p>
 *
 * <p>考勤记录状态为 {@link #PRESENT} / {@link #LATE} / {@link #ABSENT} / {@link #LEAVE}；
 * 关闭任务前，ABSENT 表示"尚未签到"，关闭后仍未签到且无批准请假的记录才是最终缺勤。</p>
 */
public final class AttendanceStatus {

    public static final String TASK_NOT_STARTED = "NOT_STARTED";
    public static final String TASK_OPEN = "OPEN";
    public static final String TASK_CLOSED = "CLOSED";
    public static final String TASK_CANCELLED = "CANCELLED";

    public static final String PRESENT = "PRESENT";
    public static final String LATE = "LATE";
    public static final String ABSENT = "ABSENT";
    public static final String LEAVE = "LEAVE";

    public static final String SOURCE_SYSTEM = "SYSTEM";
    public static final String SOURCE_STUDENT = "STUDENT";
    public static final String SOURCE_TEACHER = "TEACHER";

    private AttendanceStatus() {
    }

    /** 学生可签到 / 教师可查看"进行中"的任务状态。 */
    public static boolean taskStatus(String value) {
        return TASK_NOT_STARTED.equals(value) || TASK_OPEN.equals(value)
                || TASK_CLOSED.equals(value) || TASK_CANCELLED.equals(value);
    }

    /** 考勤记录状态，人工更正只接受这四种。 */
    public static boolean recordStatus(String value) {
        return PRESENT.equals(value) || LATE.equals(value)
                || ABSENT.equals(value) || LEAVE.equals(value);
    }

    /** "已签到"状态：只有 PRESENT / LATE 带签到时间。 */
    public static boolean checkedStatus(String value) {
        return PRESENT.equals(value) || LATE.equals(value);
    }

    /**
     * 任务有效状态。
     *
     * <p>取消与教师手动关闭是终态；否则按时间窗口推导：
     * now &lt; opensAt → NOT_STARTED；opensAt ≤ now &lt; closesAt → OPEN；now ≥ closesAt → CLOSED。</p>
     */
    public static String effectiveTaskStatus(String storedStatus, LocalDateTime opensAt,
                                             LocalDateTime closesAt, LocalDateTime now) {
        if (TASK_CANCELLED.equals(storedStatus)) {
            return TASK_CANCELLED;
        }
        if (TASK_CLOSED.equals(storedStatus)) {
            return TASK_CLOSED;
        }
        if (now.isBefore(opensAt)) {
            return TASK_NOT_STARTED;
        }
        if (now.isBefore(closesAt)) {
            return TASK_OPEN;
        }
        return TASK_CLOSED;
    }

    /** 签到窗口是否开放。 */
    public static boolean openForCheckIn(String effectiveStatus) {
        return TASK_OPEN.equals(effectiveStatus);
    }
}
