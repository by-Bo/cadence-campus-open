package com.campus.modules.attendance.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendanceCheckInResult;
import com.campus.modules.attendance.dto.AttendanceTaskCreateRequest;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.mapper.AttendanceCorrectionMapper;
import com.campus.modules.attendance.mapper.AttendanceRecordMapper;
import com.campus.modules.attendance.mapper.AttendanceTaskMapper;
import com.campus.modules.attendance.service.AttendanceRecordService;
import com.campus.modules.attendance.service.AttendanceStudentService;
import com.campus.modules.attendance.service.AttendanceTaskService;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * 考勤模块集成测试基座：真实 H2(MODE=MySQL) + Spring 事务 + MyBatis XML。
 *
 * <p>使用固定时钟（2026-11-30 10:05 Asia/Shanghai），所有签到/迟到/状态窗口都可确定断言。
 * 数据主键统一 {@code att-} 前缀，便于按前缀清理，不影响其它模块测试数据。</p>
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(AttendanceTestBase.FixedClockConfig.class)
public abstract class AttendanceTestBase {

    public static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 10, 5);
    public static final LocalDate TODAY = NOW.toLocalDate();

    public static final String T1 = "att-teacher-1";
    public static final String T2 = "att-teacher-2";
    public static final String S1 = "att-student-1";
    public static final String S2 = "att-student-2";
    public static final String S3 = "att-student-3";
    public static final String S4 = "att-student-4";

    public static final String SEM = "att-sem-1";
    public static final String SEM_OFF = "att-sem-off";
    public static final String C1 = "att-course-1";
    public static final String C_OFF = "att-course-off";
    public static final String TC1 = "att-class-1";
    public static final String TC2 = "att-class-2";
    public static final String TC_OFF_SEM = "att-class-offs";
    public static final String TC_OFF_COURSE = "att-class-offc";
    public static final String ROOM = "att-room-1";

    public static final String CS1 = "att-session-1";
    public static final String CS2 = "att-session-2";
    public static final String CS3 = "att-session-3";
    public static final String CS_CANCELLED = "att-session-x";
    public static final String CS_OFF = "att-session-off";

    /** CS1 10:00–11:40 的标准开放窗口。 */
    public static final LocalDateTime WINDOW_OPEN = TODAY.atTime(9, 50);
    public static final LocalDateTime WINDOW_CLOSE = TODAY.atTime(10, 30);
    public static final LocalDateTime LATE_AT = TODAY.atTime(10, 15);

    public static final Actor TEACHER_1 = actor(T1, "teacher");
    public static final Actor TEACHER_2 = actor(T2, "teacher");
    public static final Actor STUDENT_1 = actor(S1, "student");
    public static final Actor STUDENT_2 = actor(S2, "student");
    public static final Actor STUDENT_3 = actor(S3, "student");
    public static final Actor STUDENT_4 = actor(S4, "student");
    public static final Actor ADMIN = actor("att-admin", "admin");
    public static final Actor ACADEMIC = actor("att-academic", "academic");

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected AttendanceTaskService taskService;

    @Autowired
    protected AttendanceStudentService studentService;

    @Autowired
    protected AttendanceRecordService recordService;

    @Autowired
    protected AttendanceTaskMapper taskMapper;

    @Autowired
    protected AttendanceRecordMapper recordMapper;

    @Autowired
    protected AttendanceCorrectionMapper correctionMapper;

    @Autowired
    protected SqlSessionFactory sqlSessionFactory;

    @BeforeEach
    void setUpAttendanceFixture() {
        cleanupAttendanceFixture();
        seedAttendanceFixture();
    }

    @AfterEach
    void tearDownAttendanceFixture() {
        cleanupAttendanceFixture();
    }

    // ------------------------------------------------------------------ 数据

    protected void seedAttendanceFixture() {
        insertAccount(T1, "ATTT001", "考勤教师一");
        insertAccount(T2, "ATTT002", "考勤教师二");
        insertAccount(S1, "ATT2024001", "艾考勤");
        insertAccount(S2, "ATT2024002", "白考勤");
        insertAccount(S3, "ATT2024003", "曹考勤");
        insertAccount(S4, "ATT2024004", "邓考勤");
        insertAccount("att-admin", "ATTADMIN", "考勤管理员");
        insertAccount("att-academic", "ATTACAD", "考勤教务");

        insertSemester(SEM, "ATT-SEM-1", LocalDate.of(2026, 9, 7), LocalDate.of(2027, 1, 10), true);
        insertSemester(SEM_OFF, "ATT-SEM-OFF", LocalDate.of(2026, 9, 7), LocalDate.of(2027, 1, 10), false);
        insertCourse(C1, "ATTC101", "考勤课程一", true);
        insertCourse(C_OFF, "ATTC199", "考勤停用课程", false);

        insertTeachingClass(TC1, SEM, C1, T1, "ATT-C1");
        insertTeachingClass(TC2, SEM, C1, T2, "ATT-C2");
        insertTeachingClass(TC_OFF_SEM, SEM_OFF, C1, T1, "ATT-OFFS");
        insertTeachingClass(TC_OFF_COURSE, SEM, C_OFF, T1, "ATT-OFFC");

        insertRoom(ROOM, "ATT-R101", "考勤测试教室");

        insertSession(CS1, TC1, ROOM, TODAY, 600, 700, "ACTIVE");
        insertSession(CS2, TC2, ROOM, TODAY, 600, 700, "ACTIVE");
        insertSession(CS3, TC1, ROOM, TODAY, 840, 940, "ACTIVE");
        insertSession(CS_CANCELLED, TC1, ROOM, TODAY, 840, 940, "CANCELLED");
        insertSession(CS_OFF, TC_OFF_SEM, ROOM, TODAY, 600, 700, "ACTIVE");

        insertEnrollment("att-enr-1", TC1, S1);
        insertEnrollment("att-enr-2", TC1, S2);
        insertEnrollment("att-enr-3", TC1, S3);
        insertEnrollment("att-enr-4", TC2, S4);
    }

    protected void cleanupAttendanceFixture() {
        jdbc.update("DELETE FROM att_correction");
        jdbc.update("DELETE FROM att_record");
        jdbc.update("DELETE FROM att_task");
        jdbc.update("DELETE FROM leave_request WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM acad_class_session WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id LIKE 'att-%'");
        jdbc.update("DELETE FROM acad_enrollment WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM acad_teaching_class WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM acad_course WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM acad_semester WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM space_node WHERE id LIKE 'att-%'");
        jdbc.update("DELETE FROM sys_account WHERE id LIKE 'att-%'");
    }

    protected void insertAccount(String id, String accountNo, String displayName) {
        jdbc.update("INSERT INTO sys_account (id, account_no, display_name, enabled) VALUES (?,?,?,TRUE)",
                id, accountNo, displayName);
    }

    protected void insertSemester(String id, String code, LocalDate start, LocalDate end, boolean enabled) {
        jdbc.update("INSERT INTO acad_semester (id, semester_code, name, start_date, end_date, enabled) "
                + "VALUES (?,?,?,?,?,?)", id, code, "考勤学期 " + code, Date.valueOf(start), Date.valueOf(end), enabled);
    }

    protected void insertCourse(String id, String code, String name, boolean enabled) {
        jdbc.update("INSERT INTO acad_course (id, course_code, name, credits, enabled) VALUES (?,?,?,?,?)",
                id, code, name, new BigDecimal("3.00"), enabled);
    }

    protected void insertTeachingClass(String id, String semesterId, String courseId,
                                       String teacherId, String classCode) {
        jdbc.update("INSERT INTO acad_teaching_class (id, semester_id, course_id, teacher_id, class_code) "
                + "VALUES (?,?,?,?,?)", id, semesterId, courseId, teacherId, classCode);
    }

    protected void insertRoom(String id, String spaceCode, String name) {
        jdbc.update("INSERT INTO space_node (id, space_code, name, node_type, enabled) "
                + "VALUES (?,?,?, 'ROOM', TRUE)", id, spaceCode, name);
    }

    protected void insertSession(String id, String teachingClassId, String roomId, LocalDate date,
                                 int startMinute, int endMinute, String status) {
        jdbc.update("INSERT INTO acad_class_session "
                        + "(id, teaching_class_id, space_id, biz_date, start_minute, end_minute, status, version) "
                        + "VALUES (?,?,?,?,?,?,?,0)",
                id, teachingClassId, roomId, Date.valueOf(date), startMinute, endMinute, status);
    }

    protected void insertEnrollment(String id, String teachingClassId, String studentId) {
        jdbc.update("INSERT INTO acad_enrollment (id, teaching_class_id, student_id, created_by) "
                + "VALUES (?,?,?, 'test')", id, teachingClassId, studentId);
    }

    protected void insertLeave(String id, String studentId, LocalDateTime startsAt,
                               LocalDateTime endsAt, String status) {
        jdbc.update("INSERT INTO leave_request (id, student_id, starts_at, ends_at, reason, status) "
                + "VALUES (?,?,?,?,?,?)", id, studentId, startsAt, endsAt, "测试请假", status);
    }

    // ------------------------------------------------------------------ 操作

    protected AttendanceTaskDetailView createTask(String teachingClassId, String sessionId,
                                                  LocalDateTime opensAt, LocalDateTime closesAt,
                                                  LocalDateTime lateAt, Actor actor) {
        return taskService.create(new AttendanceTaskCreateRequest(teachingClassId, sessionId,
                opensAt, closesAt, lateAt), actor);
    }

    protected AttendanceTaskDetailView createOpenTask(String sessionId) {
        return createTask(TC1, sessionId, WINDOW_OPEN, WINDOW_CLOSE, LATE_AT, TEACHER_1);
    }

    protected AttendanceCheckInResult checkIn(String taskId, Actor actor) {
        return studentService.checkIn(taskId, actor);
    }

    // ------------------------------------------------------------------ 断言 / 查询

    protected long countRecords(String taskId) {
        Long value = jdbc.queryForObject("SELECT COUNT(*) FROM att_record WHERE task_id = ?", Long.class, taskId);
        return value == null ? 0 : value;
    }

    protected String recordStatus(String taskId, String studentId) {
        return jdbc.queryForObject("SELECT status FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, taskId, studentId);
    }

    protected long countTasks(String sessionId) {
        Long value = jdbc.queryForObject("SELECT COUNT(*) FROM att_task WHERE class_session_id = ?", Long.class, sessionId);
        return value == null ? 0 : value;
    }

    protected void assertCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BizException.class)
                .extracting(exception -> ((BizException) exception).code())
                .isEqualTo(expected);
    }

    protected String messageOf(Runnable action) {
        try {
            action.run();
        } catch (BizException failure) {
            return failure.getMessage();
        }
        throw new AssertionError("预期抛出 BizException，但调用成功");
    }

    protected static Actor actor(String accountId, String role) {
        return new Actor(accountId, role, "sess-" + accountId, List.of(), Set.of());
    }

    @TestConfiguration
    public static class FixedClockConfig {
        @Bean
        @org.springframework.context.annotation.Primary
        Clock attendanceFixedClock() {
            Instant instant = NOW.atZone(ZoneId.of("Asia/Shanghai")).toInstant();
            return Clock.fixed(instant, ZoneId.of("Asia/Shanghai"));
        }
    }
}
