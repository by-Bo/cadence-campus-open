package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.modules.academic.dto.TimetableView;
import com.campus.modules.academic.mapper.ScheduleMapper;
import com.campus.modules.academic.model.ScheduleRow;
import com.campus.modules.academic.model.Semester;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 移动端课表查询（M09 学生 / 教师）。
 *
 * <p>学生课表通过 {@code acad_enrollment} 限定在本人名单内，不会返回其他学生或未选课程的数据。
 * 身份由 Controller 从 {@code AuthContext} 取得后传入本服务，本服务不接受外部传入的任意学生 ID。</p>
 */
@Service
public class TimetableService {

    private final ScheduleMapper scheduleMapper;
    private final SemesterService semesterService;
    private final TeachingWeekCalculator calculator;

    public TimetableService(ScheduleMapper scheduleMapper, SemesterService semesterService,
                            TeachingWeekCalculator calculator) {
        this.scheduleMapper = scheduleMapper;
        this.semesterService = semesterService;
        this.calculator = calculator;
    }

    @Transactional(readOnly = true)
    public List<TimetableView> studentTimetable(String studentId, String semesterId, Integer week) {
        requireText(studentId, "当前账号无法识别为学生");
        Window window = resolveWindow(semesterId, week);
        List<ScheduleRow> rows = scheduleMapper.selectStudentTimetable(studentId,
                window.semesterId(), window.dates(), window.dateFrom(), window.dateTo());
        return toViews(rows);
    }

    @Transactional(readOnly = true)
    public List<TimetableView> teacherTimetable(String teacherId, String semesterId, Integer week) {
        requireText(teacherId, "当前账号无法识别为教师");
        Window window = resolveWindow(semesterId, week);
        List<ScheduleRow> rows = scheduleMapper.selectTeacherTimetable(teacherId,
                window.semesterId(), window.dates(), window.dateFrom(), window.dateTo());
        return toViews(rows);
    }

    private Window resolveWindow(String semesterId, Integer week) {
        String id = requireText(semesterId, "查询课表必须提供学期 semesterId");
        Semester semester = semesterService.require(id);
        if (week == null) {
            return new Window(id, null, semester.getStartDate(), semester.getEndDate());
        }
        int totalWeeks = calculator.totalWeeks(semester.getStartDate(), semester.getEndDate());
        if (week < 1 || week > totalWeeks) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "教学周次必须在 1 至 " + totalWeeks + " 之间：" + week);
        }
        List<LocalDate> dates = new ArrayList<>();
        for (int weekday = 1; weekday <= 7; weekday++) {
            LocalDate date = semester.getStartDate().plusDays(7L * (week - 1) + (weekday - 1));
            if (!date.isAfter(semester.getEndDate())) {
                dates.add(date);
            }
        }
        return new Window(id, dates, null, null);
    }

    private List<TimetableView> toViews(List<ScheduleRow> rows) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        return rows.stream().map(this::toView).toList();
    }

    private TimetableView toView(ScheduleRow row) {
        return new TimetableView(row.getId(), row.getSemesterId(),
                weekOf(row.getSemesterStartDate(), row.getBizDate()),
                row.getBizDate().getDayOfWeek().getValue(), row.getBizDate(),
                row.getPeriodNo(), row.getPeriodName(),
                toTime(row.getStartMinute()), toTime(row.getEndMinute()),
                row.getCourseId(), row.getCourseCode(), row.getCourseName(),
                row.getTeachingClassId(), row.getClassCode(),
                row.getTeacherId(), row.getTeacherName(),
                row.getSpaceId(), row.getSpaceCode(), row.getRoomName());
    }

    private int weekOf(LocalDate semesterStart, LocalDate date) {
        if (semesterStart == null || date == null || date.isBefore(semesterStart)) {
            return 0;
        }
        return calculator.weekOf(date, semesterStart, date);
    }

    private static LocalTime toTime(int minute) {
        return LocalTime.of(minute / 60, minute % 60);
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, message);
        }
        return value.trim();
    }

    /** 查询窗口：要么给一组日期（按周），要么给日期区间（整学期）。 */
    private record Window(String semesterId, List<LocalDate> dates, LocalDate dateFrom, LocalDate dateTo) {
    }
}
