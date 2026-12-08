package com.campus.modules.academic.service;

import com.campus.modules.academic.dto.ScheduleConflictView;
import com.campus.modules.academic.mapper.ScheduleMapper;
import com.campus.modules.academic.model.ScheduleRow;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 排课冲突检测：教师 / 教室 / 教学班三个维度。
 *
 * <p>判定口径（三者必须同时成立）：</p>
 * <ol>
 *   <li>课次日期相同（真实表按 {@code biz_date} 存每次课，同一天即同一教学周的同一天）；</li>
 *   <li>时间区间重叠：半开区间 {@code [startMinute, endMinute)}，即
 *       {@code A.start < B.end && B.start < A.end}；</li>
 *   <li>资源命中：同一教师 / 同一空间 / 同一教学班。</li>
 * </ol>
 *
 * <p>新增、修改与预检查共用本类，不存在第二套冲突规则。</p>
 */
@Service
public class ScheduleConflictDetector {

    public static final String TYPE_TEACHER = "TEACHER";
    public static final String TYPE_ROOM = "ROOM";
    public static final String TYPE_CLASS = "CLASS";

    private final ScheduleMapper scheduleMapper;
    private final TeachingWeekCalculator calculator;

    public ScheduleConflictDetector(ScheduleMapper scheduleMapper, TeachingWeekCalculator calculator) {
        this.scheduleMapper = scheduleMapper;
        this.calculator = calculator;
    }

    /**
     * @param dates          候选上课日期（新增时为一组周次展开后的日期）
     * @param excludeId      修改场景需要排除的课次 ID
     */
    @Transactional(readOnly = true)
    public List<ScheduleConflictView> detect(List<LocalDate> dates, String teachingClassId,
                                             String teacherId, String spaceId,
                                             int startMinute, int endMinute, String excludeId) {
        List<ScheduleConflictView> conflicts = new ArrayList<>();
        conflicts.addAll(scan(TYPE_TEACHER, teacherId, dates, startMinute, endMinute, excludeId));
        conflicts.addAll(scan(TYPE_ROOM, spaceId, dates, startMinute, endMinute, excludeId));
        conflicts.addAll(scan(TYPE_CLASS, teachingClassId, dates, startMinute, endMinute, excludeId));
        return conflicts;
    }

    private List<ScheduleConflictView> scan(String type, String resourceId, List<LocalDate> dates,
                                            int startMinute, int endMinute, String excludeId) {
        if (resourceId == null || resourceId.isBlank() || dates == null || dates.isEmpty()) {
            return List.of();
        }
        return scheduleMapper.selectConflicts(type, resourceId, dates, startMinute, endMinute, excludeId)
                .stream()
                .map(row -> toConflict(type, row))
                .toList();
    }

    private ScheduleConflictView toConflict(String type, ScheduleRow row) {
        return new ScheduleConflictView(type, row.getId(), row.getBizDate(),
                weekOf(row), row.getBizDate().getDayOfWeek().getValue(),
                row.getStartMinute(), row.getEndMinute(),
                row.getTeachingClassId(), row.getClassCode(), row.getCourseName(),
                row.getTeacherId(), row.getTeacherName(),
                row.getSpaceId(), row.getRoomName(),
                describe(type, row));
    }

    private int weekOf(ScheduleRow row) {
        LocalDate start = row.getSemesterStartDate();
        LocalDate date = row.getBizDate();
        if (start == null || date == null || date.isBefore(start)) {
            return 0;
        }
        // 冲突行一定落在其学期范围内，这里以"开始日..当天"为区间，复用同一套周次算法，不另写取整逻辑。
        return calculator.weekOf(date, start, date);
    }

    private String describe(String type, ScheduleRow row) {
        String when = row.getBizDate() + "（第 " + weekOf(row) + " 周 星期"
                + row.getBizDate().getDayOfWeek().getValue() + " "
                + formatMinute(row.getStartMinute()) + "-" + formatMinute(row.getEndMinute()) + "）";
        String target = "教学班 " + row.getClassCode() + "（" + nullSafe(row.getCourseName()) + "）";
        return switch (type) {
            case TYPE_TEACHER -> "教师冲突：教师「" + nullSafe(row.getTeacherName()) + "」在 " + when
                    + " 已安排在 " + target;
            case TYPE_ROOM -> "教室冲突：教室「" + nullSafe(row.getRoomName()) + "」在 " + when
                    + " 已被 " + target + " 占用";
            default -> "教学班冲突：教学班 " + row.getClassCode() + " 在 " + when
                    + " 已有课程 " + nullSafe(row.getCourseName());
        };
    }

    static String formatMinute(int minute) {
        return String.format("%02d:%02d", minute / 60, minute % 60);
    }

    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
