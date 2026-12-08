package com.campus.modules.academic.service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import com.campus.framework.security.AuthContext.Actor;
public interface AcademicReadService {
    CalendarDay calendarDay(LocalDate date, Actor actor);
    List<ClassSession> sessions(LocalDate date, Actor actor);
    boolean canAccessCourseMaterials(String teachingClassId, Actor actor, boolean write);
    List<ScoreSummary> publishedScores(String studentId, Actor actor);
    record CalendarDay(LocalDate date, String semesterId, int week, boolean teachingDay, LocalDate timetableDate) {}
    record ClassSession(String id, String teachingClassId, String courseName, String spaceId,
                        LocalDate date, int start, int end) {}
    record ScoreSummary(String classId, String courseName, String releaseId, BigDecimal score) {}
}
