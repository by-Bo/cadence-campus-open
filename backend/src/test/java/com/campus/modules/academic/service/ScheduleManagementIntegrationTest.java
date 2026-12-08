package com.campus.modules.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleConflictCheckRequest;
import com.campus.modules.academic.dto.ScheduleConflictCheckResult;
import com.campus.modules.academic.dto.ScheduleCreateRequest;
import com.campus.modules.academic.dto.ScheduleCreateResult;
import com.campus.modules.academic.dto.ScheduleUpdateRequest;
import com.campus.modules.academic.dto.ScheduleView;
import com.campus.modules.academic.dto.TimetableView;
import com.campus.modules.academic.mapper.AcademicPeriodMapper;
import com.campus.modules.academic.mapper.CourseMapper;
import com.campus.modules.academic.mapper.EnrollmentMapper;
import com.campus.modules.academic.mapper.ScheduleMapper;
import com.campus.modules.academic.mapper.SemesterMapper;
import com.campus.modules.academic.mapper.TeachingClassMapper;
import com.campus.modules.academic.model.AcademicPeriod;
import com.campus.modules.academic.model.Course;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.model.TeachingClass;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * A13 排课管理 + M09 课表查询的真实数据库行为（H2，MODE=MySQL）。
 *
 * <p>覆盖：排课展开、三类冲突（教师/教室/教学班）、冲突预检查不写库、修改排除自身、删除、
 * 学生/教师课表隔离与排序、列表筛选分页、Mapper XML 绑定。</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class ScheduleManagementIntegrationTest {

    private static final Actor ACTOR = new Actor("academic-01", "academic", "s-1", List.of(), Set.of());

    private static final String SEM = "sem-a3";
    private static final String SEM2 = "sem-a3-other";
    private static final String CRS1 = "crs-a3-1";
    private static final String CRS2 = "crs-a3-2";
    private static final String CRS_OFF = "crs-a3-off";
    private static final String T1 = "t-a3-1";
    private static final String T2 = "t-a3-2";
    private static final String TC1 = "tc-a3-1";
    private static final String TC2 = "tc-a3-2";
    private static final String TC3 = "tc-a3-3";
    private static final String TC_OFF = "tc-a3-off";
    private static final String P1 = "p-a3-1";
    private static final String P2 = "p-a3-2";
    private static final String P3 = "p-a3-3";
    private static final String P_OTHER = "p-a3-other";
    private static final String ROOM1 = "room-a3-1";
    private static final String ROOM2 = "room-a3-2";
    private static final String ROOM1_CODE = "A3-R101";
    private static final String S1 = "s-a3-1";
    private static final String S2 = "s-a3-2";
    private static final String S3 = "s-a3-3";

    private static final LocalDate START = LocalDate.of(2026, 9, 7);
    private static final LocalDate END = LocalDate.of(2027, 1, 10);
    /** 星期二 = 2；2026-09-08 为第 1 周星期二。 */
    private static final int TUESDAY = 2;

    @Autowired
    private SemesterMapper semesterMapper;

    @Autowired
    private CourseMapper courseMapper;

    @Autowired
    private TeachingClassMapper teachingClassMapper;

    @Autowired
    private EnrollmentMapper enrollmentMapper;

    @Autowired
    private AcademicPeriodMapper periodMapper;

    @Autowired
    private ScheduleMapper scheduleMapper;

    @Autowired
    private ScheduleService scheduleService;

    @Autowired
    private TimetableService timetableService;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void seed() {
        cleanup();
        insertAccount(T1, "TA3001", "A3 教师一");
        insertAccount(T2, "TA3002", "A3 教师二");
        insertAccount(S1, "2024A301", "A3 学生一");
        insertAccount(S2, "2024A302", "A3 学生二");
        insertAccount(S3, "2024A303", "A3 学生三");
        insertRoom(ROOM1, ROOM1_CODE, "A3 测试教室 101");
        insertRoom(ROOM2, "A3-R102", "A3 测试教室 102");

        semesterMapper.insert(semester(SEM, "A3-TEST-1"));
        semesterMapper.insert(semester(SEM2, "A3-TEST-2"));
        courseMapper.insert(course(CRS1, "A3C101", "A3 课程一", true));
        courseMapper.insert(course(CRS2, "A3C102", "A3 课程二", true));
        courseMapper.insert(course(CRS_OFF, "A3C199", "A3 停用课程", false));

        teachingClassMapper.insert(teachingClass(TC1, SEM, CRS1, T1, "A3C101-01"));
        teachingClassMapper.insert(teachingClass(TC2, SEM, CRS2, T1, "A3C102-01"));
        teachingClassMapper.insert(teachingClass(TC3, SEM, CRS2, T2, "A3C102-02"));
        teachingClassMapper.insert(teachingClass(TC_OFF, SEM, CRS_OFF, T1, "A3C199-01"));

        periodMapper.insert(period(P1, SEM, 1, "第 1 节", LocalTime.of(8, 0), LocalTime.of(9, 40)));
        periodMapper.insert(period(P2, SEM, 2, "第 2 节", LocalTime.of(10, 0), LocalTime.of(11, 40)));
        periodMapper.insert(period(P3, SEM, 3, "第 3 节", LocalTime.of(10, 0), LocalTime.of(10, 45)));
        periodMapper.insert(period(P_OTHER, SEM2, 1, "第 1 节", LocalTime.of(8, 0), LocalTime.of(9, 40)));

        enrollmentMapper.insert("enr-a3-1", TC1, S1, "test");
        enrollmentMapper.insert("enr-a3-2", TC1, S2, "test");
        enrollmentMapper.insert("enr-a3-3", TC2, S3, "test");
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    private void cleanup() {
        jdbc.update("DELETE FROM res_occupied_slot WHERE space_id IN (?,?)", ROOM1, ROOM2);
        jdbc.update("DELETE FROM res_occupancy_event WHERE space_id IN (?,?)", ROOM1, ROOM2);
        jdbc.update("DELETE FROM acad_class_session WHERE teaching_class_id IN (?,?,?,?)",
                TC1, TC2, TC3, TC_OFF);
        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id IN (?,?,?,?)",
                TC1, TC2, TC3, TC_OFF);
        jdbc.update("DELETE FROM acad_teaching_class WHERE id IN (?,?,?,?)", TC1, TC2, TC3, TC_OFF);
        jdbc.update("DELETE FROM acad_period WHERE semester_id IN (?,?)", SEM, SEM2);
        jdbc.update("DELETE FROM acad_course WHERE id IN (?,?,?)", CRS1, CRS2, CRS_OFF);
        jdbc.update("DELETE FROM acad_semester WHERE id IN (?,?)", SEM, SEM2);
        jdbc.update("DELETE FROM space_node WHERE id IN (?,?)", ROOM1, ROOM2);
        jdbc.update("DELETE FROM sys_account WHERE id IN (?,?,?,?,?)", T1, T2, S1, S2, S3);
    }

    // ------------------------------------------------------------------ 基础

    @Test
    @DisplayName("新增排课：按周展开成逐次课次，字段完整")
    void createsWeeklySessions() {
        ScheduleCreateResult result = create(TC1, 1, 3, TUESDAY, P1, ROOM1);

        assertThat(result.createdCount()).isEqualTo(3);
        assertThat(result.schedules()).hasSize(3);
        ScheduleView first = result.schedules().get(0);
        assertThat(first.bizDate()).isEqualTo(LocalDate.of(2026, 9, 8));
        assertThat(first.week()).isEqualTo(1);
        assertThat(first.weekday()).isEqualTo(TUESDAY);
        assertThat(first.startTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(first.endTime()).isEqualTo(LocalTime.of(9, 40));
        assertThat(first.startMinute()).isEqualTo(480);
        assertThat(first.periodNo()).isEqualTo(1);
        assertThat(first.classCode()).isEqualTo("A3C101-01");
        assertThat(first.courseCode()).isEqualTo("A3C101");
        assertThat(first.courseName()).isEqualTo("A3 课程一");
        assertThat(first.teacherName()).isEqualTo("A3 教师一");
        assertThat(first.roomId()).isEqualTo(ROOM1);
        assertThat(first.roomCode()).isEqualTo(ROOM1_CODE);
        assertThat(first.roomName()).isEqualTo("A3 测试教室 101");
        assertThat(first.semesterName()).isEqualTo("A3 测试学期1");
        assertThat(first.status()).isEqualTo("ACTIVE");
        assertThat(result.schedules().get(2).bizDate()).isEqualTo(LocalDate.of(2026, 9, 22));
        assertThat(countSessions()).isEqualTo(3);
    }

    @Test
    @DisplayName("教学班不存在时拒绝排课")
    void rejectsMissingTeachingClass() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest("no-such-class", 1, 1, TUESDAY, P1, ROOM1), ACTOR),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("学期不存在时拒绝查询")
    void rejectsMissingSemester() {
        assertCode(() -> scheduleService.page("no-such-semester", null, null, null, null, null, null,
                new PageQuery(1, 20)), ErrorCode.BIZ_NOT_FOUND);
        assertCode(() -> timetableService.studentTimetable(S1, "no-such-semester", null),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("课程已停用时拒绝排课")
    void rejectsDisabledCourse() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC_OFF, 1, 1, TUESDAY, P1, ROOM1), ACTOR),
                ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("节次不存在时拒绝排课")
    void rejectsMissingPeriod() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, TUESDAY, "no-such-period", ROOM1), ACTOR),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("节次不属于当前学期时拒绝排课")
    void rejectsPeriodOfAnotherSemester() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, TUESDAY, P_OTHER, ROOM1), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("教室不存在或已停用时拒绝排课")
    void rejectsMissingRoom() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, TUESDAY, P1, "no-such-room"), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("星期非法时拒绝排课")
    void rejectsInvalidWeekday() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, 0, P1, ROOM1), ACTOR), ErrorCode.PARAM_INVALID);
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, 8, P1, ROOM1), ACTOR), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("周次非法时拒绝排课")
    void rejectsInvalidWeekRange() {
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 0, 1, TUESDAY, P1, ROOM1), ACTOR), ErrorCode.PARAM_INVALID);
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 3, 2, TUESDAY, P1, ROOM1), ACTOR), ErrorCode.PARAM_INVALID);
        assertCode(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 19, TUESDAY, P1, ROOM1), ACTOR), ErrorCode.PARAM_INVALID);
    }

    // ------------------------------------------------------------------ 冲突

    @Test
    @DisplayName("教师冲突：同一教师同一时间两个教学班")
    void detectsTeacherConflict() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        String message = messageOf(() -> scheduleService.create(
                new ScheduleCreateRequest(TC2, 1, 1, TUESDAY, P1, ROOM2), ACTOR));
        assertThat(message).contains("教师冲突").contains("A3 教师一");
    }

    @Test
    @DisplayName("教室冲突：同一教室同一时间两个教学班")
    void detectsRoomConflict() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        String message = messageOf(() -> scheduleService.create(
                new ScheduleCreateRequest(TC3, 1, 1, TUESDAY, P1, ROOM1), ACTOR));
        assertThat(message).contains("教室冲突").contains("A3 测试教室 101");
    }

    @Test
    @DisplayName("教学班冲突：同一教学班同一时间排两门课")
    void detectsClassConflict() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        String message = messageOf(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, TUESDAY, P1, ROOM2), ACTOR));
        assertThat(message).contains("教学班冲突").contains("A3C101-01");
    }

    @Test
    @DisplayName("不同周次不冲突")
    void allowsDifferentWeeks() {
        create(TC1, 1, 2, TUESDAY, P1, ROOM1);

        ScheduleCreateResult later = create(TC1, 3, 4, TUESDAY, P1, ROOM1);

        assertThat(later.createdCount()).isEqualTo(2);
        assertThat(countSessions()).isEqualTo(4);
    }

    @Test
    @DisplayName("不同星期不冲突")
    void allowsDifferentWeekday() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        ScheduleCreateResult other = create(TC1, 1, 1, 3, P1, ROOM1);

        assertThat(other.createdCount()).isEqualTo(1);
        assertThat(other.schedules().get(0).bizDate()).isEqualTo(LocalDate.of(2026, 9, 9));
    }

    @Test
    @DisplayName("同一天不同节次（时间不重叠）不冲突")
    void allowsNonOverlappingPeriods() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        ScheduleCreateResult second = create(TC1, 1, 1, TUESDAY, P2, ROOM1);

        assertThat(second.createdCount()).isEqualTo(1);
        assertThat(countSessions()).isEqualTo(2);
    }

    @Test
    @DisplayName("节次时间区间重叠即冲突（不按节次编号判断）")
    void detectsOverlappingPeriodTime() {
        create(TC1, 1, 1, TUESDAY, P2, ROOM1);

        String message = messageOf(() -> scheduleService.create(
                new ScheduleCreateRequest(TC1, 1, 1, TUESDAY, P3, ROOM2), ACTOR));
        assertThat(message).contains("冲突");
        assertThat(countSessions()).isEqualTo(1);
    }

    @Test
    @DisplayName("冲突预检查：返回冲突明细且不写库")
    void conflictCheckDoesNotWrite() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        long before = countSessions();

        ScheduleConflictCheckResult result = scheduleService.checkConflict(
                new ScheduleConflictCheckRequest(TC3, 1, 1, TUESDAY, P1, ROOM1, null));

        assertThat(result.valid()).isFalse();
        assertThat(result.conflictCount()).isEqualTo(result.conflicts().size()).isPositive();
        assertThat(result.conflicts().get(0).type()).isIn("ROOM", "TEACHER", "CLASS");
        assertThat(result.conflicts()).anySatisfy(conflict ->
                assertThat(conflict.message()).contains("教室冲突"));
        assertThat(countSessions()).isEqualTo(before);
    }

    @Test
    @DisplayName("冲突预检查：无冲突时 valid=true 且不写库")
    void conflictCheckReportsValid() {
        long before = countSessions();

        ScheduleConflictCheckResult result = scheduleService.checkConflict(
                new ScheduleConflictCheckRequest(TC1, 1, 1, TUESDAY, P1, ROOM1, null));

        assertThat(result.valid()).isTrue();
        assertThat(result.conflicts()).isEmpty();
        assertThat(result.conflictCount()).isZero();
        assertThat(countSessions()).isEqualTo(before);
    }

    @Test
    @DisplayName("冲突预检查支持排除自身（修改场景）")
    void conflictCheckExcludesSelf() {
        ScheduleCreateResult created = create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        String sessionId = created.schedules().get(0).id();

        ScheduleConflictCheckResult result = scheduleService.checkConflict(
                new ScheduleConflictCheckRequest(TC1, 1, 1, TUESDAY, P1, ROOM1, sessionId));

        assertThat(result.valid()).isTrue();
    }

    // ------------------------------------------------------------------ 修改 / 删除

    @Test
    @DisplayName("修改课次：排除自身后不与自己冲突")
    void updateExcludesSelf() {
        ScheduleCreateResult created = create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        String id = created.schedules().get(0).id();

        ScheduleView updated = scheduleService.update(id,
                new ScheduleUpdateRequest(P1, ROOM1, LocalDate.of(2026, 9, 8)), ACTOR);

        assertThat(updated.id()).isEqualTo(id);
        assertThat(updated.periodNo()).isEqualTo(1);
        assertThat(updated.roomId()).isEqualTo(ROOM1);
    }

    @Test
    @DisplayName("修改课次：改到已有占用时段时拒绝")
    void updateRejectsConflict() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        ScheduleCreateResult second = create(TC3, 1, 1, TUESDAY, P2, ROOM1);
        String id = second.schedules().get(0).id();

        assertCode(() -> scheduleService.update(id,
                new ScheduleUpdateRequest(P1, null, null), ACTOR), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("修改课次：改教室成功")
    void updateChangesRoom() {
        ScheduleCreateResult created = create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        String id = created.schedules().get(0).id();

        ScheduleView updated = scheduleService.update(id,
                new ScheduleUpdateRequest(null, ROOM2, null), ACTOR);

        assertThat(updated.roomId()).isEqualTo(ROOM2);
        assertThat(updated.roomName()).isEqualTo("A3 测试教室 102");
    }

    @Test
    @DisplayName("修改课次：没有任何可改字段时拒绝")
    void updateRejectsEmptyRequest() {
        ScheduleCreateResult created = create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        String id = created.schedules().get(0).id();

        assertCode(() -> scheduleService.update(id, new ScheduleUpdateRequest(null, null, null), ACTOR),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("删除课次成功；重复删除返回 404")
    void deletesSession() {
        ScheduleCreateResult created = create(TC1, 1, 2, TUESDAY, P1, ROOM1);
        String id = created.schedules().get(0).id();

        scheduleService.delete(id, ACTOR);
        assertThat(countSessions()).isEqualTo(1);

        assertCode(() -> scheduleService.delete(id, ACTOR), ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("删除不存在的课次返回 404")
    void deleteMissingSession() {
        assertCode(() -> scheduleService.delete("no-such-session", ACTOR), ErrorCode.BIZ_NOT_FOUND);
    }

    // ------------------------------------------------------------------ 学生 / 教师课表

    @Test
    @DisplayName("学生课表只包含本人名单内教学班的课次")
    void studentTimetableOnlyOwnClasses() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        create(TC2, 1, 1, TUESDAY, P2, ROOM2);

        List<TimetableView> timetable = timetableService.studentTimetable(S1, SEM, null);

        assertThat(timetable).hasSize(1);
        assertThat(timetable.get(0).teachingClassId()).isEqualTo(TC1);
        assertThat(timetable.get(0).courseName()).isEqualTo("A3 课程一");
        assertThat(timetable).noneMatch(item -> TC2.equals(item.teachingClassId()));
    }

    @Test
    @DisplayName("学生课表：未入名单的学生看不到该教学班")
    void studentTimetableHidesOtherClasses() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        List<TimetableView> timetable = timetableService.studentTimetable(S3, SEM, null);

        assertThat(timetable).isEmpty();
    }

    @Test
    @DisplayName("学生课表：按周过滤，无课时返回空列表")
    void studentTimetableFiltersByWeek() {
        create(TC1, 1, 2, TUESDAY, P1, ROOM1);

        assertThat(timetableService.studentTimetable(S1, SEM, 1)).hasSize(1);
        assertThat(timetableService.studentTimetable(S1, SEM, 2)).hasSize(1);
        assertThat(timetableService.studentTimetable(S1, SEM, 5)).isEmpty();
    }

    @Test
    @DisplayName("学生课表：非法教学周次被拒绝")
    void studentTimetableRejectsIllegalWeek() {
        assertCode(() -> timetableService.studentTimetable(S1, SEM, 0), ErrorCode.PARAM_INVALID);
        assertCode(() -> timetableService.studentTimetable(S1, SEM, 99), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("学生课表：按星期与节次排序")
    void studentTimetableIsSorted() {
        create(TC1, 1, 1, 3, P2, ROOM2);
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);

        List<TimetableView> timetable = timetableService.studentTimetable(S1, SEM, 1);

        assertThat(timetable).hasSize(2);
        assertThat(timetable.get(0).weekday()).isEqualTo(TUESDAY);
        assertThat(timetable.get(0).bizDate()).isBefore(timetable.get(1).bizDate());
    }

    @Test
    @DisplayName("教师课表：只返回本人任教的课次")
    void teacherTimetableOnlyOwnClasses() {
        create(TC1, 1, 1, TUESDAY, P1, ROOM1);
        create(TC2, 1, 1, TUESDAY, P2, ROOM2);
        create(TC3, 1, 1, 3, P1, ROOM1);

        List<TimetableView> teacher1 = timetableService.teacherTimetable(T1, SEM, null);
        List<TimetableView> teacher2 = timetableService.teacherTimetable(T2, SEM, null);

        assertThat(teacher1).hasSize(2);
        assertThat(teacher1).allMatch(item -> T1.equals(item.teacherId()));
        assertThat(teacher2).hasSize(1);
        assertThat(teacher2.get(0).teachingClassId()).isEqualTo(TC3);
    }

    // ------------------------------------------------------------------ 列表查询与 Mapper

    @Test
    @DisplayName("排课列表：分页、稳定排序、多条件筛选")
    void pagesAndFiltersSchedules() {
        create(TC1, 1, 4, TUESDAY, P1, ROOM1);

        PageResult<ScheduleView> firstPage = scheduleService.page(SEM, null, null, null, null, null, null,
                new PageQuery(1, 2));
        PageResult<ScheduleView> secondPage = scheduleService.page(SEM, null, null, null, null, null, null,
                new PageQuery(2, 2));

        assertThat(firstPage.total()).isEqualTo(4);
        assertThat(firstPage.items()).hasSize(2);
        assertThat(secondPage.items()).hasSize(2);
        assertThat(firstPage.items().get(0).bizDate()).isBefore(secondPage.items().get(0).bizDate());

        assertThat(scheduleService.page(SEM, TC1, null, null, null, null, null,
                new PageQuery(1, 20)).total()).isEqualTo(4);
        assertThat(scheduleService.page(SEM, null, CRS1, T1, null, null, null,
                new PageQuery(1, 20)).total()).isEqualTo(4);
        assertThat(scheduleService.page(SEM, null, null, null, ROOM1_CODE, null, null,
                new PageQuery(1, 20)).total()).isEqualTo(4);
        assertThat(scheduleService.page(SEM, null, null, null, "no-such-room", null, null,
                new PageQuery(1, 20)).total()).isZero();
        assertThat(scheduleService.page(SEM, null, null, null, null, TUESDAY, 2,
                new PageQuery(1, 20)).items()).hasSize(1);
        assertThat(scheduleService.page(SEM, null, null, null, null, 3, null,
                new PageQuery(1, 20)).total()).isZero();
    }

    @Test
    @DisplayName("按 week 或 weekday 过滤必须提供 semesterId")
    void rejectsWeekFilterWithoutSemester() {
        assertCode(() -> scheduleService.page(null, null, null, null, null, null, 2, new PageQuery(1, 20)),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> scheduleService.page(null, null, null, null, null, TUESDAY, null,
                new PageQuery(1, 20)), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("教室引用支持空间主键与空间编码，未知引用返回 null")
    void resolvesRoomReferences() {
        assertThat(scheduleMapper.selectRoomSpaceId(ROOM1)).isEqualTo(ROOM1);
        assertThat(scheduleMapper.selectRoomSpaceId(ROOM1_CODE)).isEqualTo(ROOM1);
        assertThat(scheduleMapper.selectRoomSpaceId("no-such-room")).isNull();
    }

    @Test
    @DisplayName("排课 Mapper 语句均由 XML 绑定")
    void bindsScheduleStatements() {
        var configuration = sqlSessionFactory.getConfiguration();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScheduleMapper.selectPage")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScheduleMapper.selectConflicts")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScheduleMapper.selectStudentTimetable")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScheduleMapper.selectTeacherTimetable")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScheduleMapper.insert")).isTrue();
        assertThat(configuration.hasStatement(
                "com.campus.modules.academic.mapper.ScheduleMapper.deleteById")).isTrue();
    }

    @Test
    @DisplayName("课表详情：不存在时返回 404")
    void detailMissing() {
        assertCode(() -> scheduleService.detail("no-such-session"), ErrorCode.BIZ_NOT_FOUND);
    }

    // ------------------------------------------------------------------ 工具

    private ScheduleCreateResult create(String teachingClassId, int weekStart, int weekEnd,
                                        int weekday, String periodId, String roomId) {
        return scheduleService.create(new ScheduleCreateRequest(teachingClassId, weekStart, weekEnd,
                weekday, periodId, roomId), ACTOR);
    }

    private void assertCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).code())
                .isEqualTo(expected);
    }

    private String messageOf(Runnable action) {
        try {
            action.run();
        } catch (BizException e) {
            return e.getMessage();
        }
        throw new AssertionError("预期抛出 BizException，但调用成功");
    }

    private long countSessions() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM acad_class_session", Long.class);
        return count == null ? 0 : count;
    }

    private void insertAccount(String id, String accountNo, String displayName) {
        jdbc.update("INSERT INTO sys_account (id, account_no, display_name, enabled) VALUES (?,?,?,TRUE)",
                id, accountNo, displayName);
    }

    private void insertRoom(String id, String spaceCode, String name) {
        jdbc.update("INSERT INTO space_node (id, space_code, name, node_type, enabled) "
                + "VALUES (?,?,?, 'ROOM', TRUE)", id, spaceCode, name);
    }

    private Semester semester(String id, String code) {
        Semester semester = new Semester();
        semester.setId(id);
        semester.setSemesterCode(code);
        semester.setName("A3 测试学期" + code.substring(code.length() - 1));
        semester.setStartDate(START);
        semester.setEndDate(END);
        semester.setEnabled(true);
        return semester;
    }

    private Course course(String id, String code, String name, boolean enabled) {
        Course course = new Course();
        course.setId(id);
        course.setCourseCode(code);
        course.setName(name);
        course.setCredits(new BigDecimal("3.00"));
        course.setEnabled(enabled);
        return course;
    }

    private TeachingClass teachingClass(String id, String semesterId, String courseId,
                                        String teacherId, String classCode) {
        TeachingClass teachingClass = new TeachingClass();
        teachingClass.setId(id);
        teachingClass.setSemesterId(semesterId);
        teachingClass.setCourseId(courseId);
        teachingClass.setTeacherId(teacherId);
        teachingClass.setClassCode(classCode);
        teachingClass.setCapacity(40);
        return teachingClass;
    }

    private AcademicPeriod period(String id, String semesterId, int no, String name,
                                  LocalTime start, LocalTime end) {
        AcademicPeriod period = new AcademicPeriod();
        period.setId(id);
        period.setSemesterId(semesterId);
        period.setPeriodNo(no);
        period.setName(name);
        period.setStartTime(start);
        period.setEndTime(end);
        return period;
    }
}
