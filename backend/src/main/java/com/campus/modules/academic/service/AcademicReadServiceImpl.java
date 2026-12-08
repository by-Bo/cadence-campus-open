package com.campus.modules.academic.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.CampusDomainAccess;
import com.campus.modules.academic.mapper.CalendarOverrideMapper;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.mapper.SemesterMapper;
import com.campus.modules.academic.model.Semester;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only cross-domain adapter. No invented semesters or schedules; no writes to occupancy. */
@Service
@Transactional(readOnly = true)
public class AcademicReadServiceImpl implements AcademicReadService {
    private final SemesterMapper semesters;
    private final CalendarOverrideMapper overrides;
    private final TeachingWeekCalculator weeks;
    private final TimetableService timetable;
    private final ScoreReleaseService scores;
    private final TeachingClassMapper teachingClasses;
    private final EnrollmentMapper enrollments;

    public AcademicReadServiceImpl(SemesterMapper semesters, CalendarOverrideMapper overrides,
                                   TeachingWeekCalculator weeks, TimetableService timetable, ScoreReleaseService scores,
                                   TeachingClassMapper teachingClasses, EnrollmentMapper enrollments) {
        this.semesters = semesters; this.overrides = overrides; this.weeks = weeks;
        this.timetable = timetable; this.scores = scores;
        this.teachingClasses = teachingClasses;
        this.enrollments = enrollments;
    }
    @Override
    public boolean canAccessCourseMaterials(String teachingClassId, Actor actor, boolean write) {
        requireActor(actor);
        var teachingClass = teachingClasses.selectById(teachingClassId);
        if (teachingClass == null) return false;
        if ("admin".equals(actor.role()) && CampusDomainAccess.all(actor)) return true;
        if ("teacher".equals(actor.role())) return actor.accountId().equals(teachingClass.getTeacherId());
        return !write && "student".equals(actor.role())
                && enrollments.countByStudent(teachingClassId, actor.accountId()) > 0;
    }

    @Override
    public CalendarDay calendarDay(LocalDate date, Actor actor) {
        requireActor(actor);
        if (date == null) throw new BizException(ErrorCode.PARAM_INVALID);
        Semester semester = semesters.selectActiveOnDate(date);
        if (semester == null) return new CalendarDay(date, null, 0, false, date);
        var override = overrides.selectBySemester(semester.getId()).stream()
                .filter(it -> date.equals(it.getBizDate())).findFirst();
        LocalDate source = override.filter(it -> "MAKEUP".equals(it.getOverrideType()))
                .map(it -> it.getReplacementDate()).orElse(date);
        boolean teaching = override.map(it -> !"HOLIDAY".equals(it.getOverrideType())).orElse(true);
        return new CalendarDay(date, semester.getId(), weeks.weekOf(date, semester.getStartDate(), semester.getEndDate()), teaching, source);
    }
    @Override
    public List<ClassSession> sessions(LocalDate date, Actor actor) {
        CalendarDay day = calendarDay(date, actor);
        if (day.semesterId() == null || !day.teachingDay()) return List.of();
        // Only the caller's enrolled/taught sessions. Never turn administrative access into a global roster.
        if (!List.of("student", "teacher").contains(actor.role())) return List.of();
        var rows = "student".equals(actor.role()) ? timetable.studentTimetable(actor.accountId(), day.semesterId(), null)
                : timetable.teacherTimetable(actor.accountId(), day.semesterId(), null);
        return rows.stream().filter(row -> day.timetableDate().equals(row.bizDate()))
                .map(row -> new ClassSession(row.scheduleId(), row.teachingClassId(), row.courseName(), row.roomId(),
                        date, minute(row.startTime()), minute(row.endTime()))).toList();
    }
    @Override
    public List<ScoreSummary> publishedScores(String studentId, Actor actor) {
        requireActor(actor);
        if (!actor.accountId().equals(studentId) || !"student".equals(actor.role())) throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        return scores.myScores(studentId, null, null).stream().map(row -> new ScoreSummary(row.teachingClassId(),
                row.courseName(), row.releaseId(), row.total())).toList();
    }
    private static int minute(LocalTime time) { return time.getHour() * 60 + time.getMinute(); }
    private static void requireActor(Actor actor) { if (actor == null || actor.accountId() == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED); }
}
