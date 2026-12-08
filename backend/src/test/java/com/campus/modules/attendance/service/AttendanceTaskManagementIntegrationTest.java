package com.campus.modules.attendance.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.dto.AttendanceTaskView;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.support.AttendanceTestBase;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * A16 教师考勤任务管理：创建校验、名单快照、事务回滚、状态推导、列表范围、关闭/取消、统计。
 */
class AttendanceTaskManagementIntegrationTest extends AttendanceTestBase {

    @Autowired
    private AttendanceLeaveSupport leaveSupport;

    // ------------------------------------------------------------------ 创建

    @Test
    @DisplayName("正常创建任务：按当前在册名单生成 ABSENT 快照，统计全部来自数据库")
    void createsTaskWithRosterSnapshot() {
        AttendanceTaskDetailView detail = createOpenTask(CS1);

        AttendanceTaskView task = detail.task();
        assertThat(task.id()).isNotBlank();
        assertThat(task.classSessionId()).isEqualTo(CS1);
        assertThat(task.teachingClassId()).isEqualTo(TC1);
        assertThat(task.classCode()).isEqualTo("ATT-C1");
        assertThat(task.courseName()).isEqualTo("考勤课程一");
        assertThat(task.teacherId()).isEqualTo(T1);
        assertThat(task.teacherName()).isEqualTo("考勤教师一");
        assertThat(task.sessionDate()).isEqualTo(TODAY);
        assertThat(task.startTime()).hasToString("10:00");
        assertThat(task.endTime()).hasToString("11:40");
        assertThat(task.startMinute()).isEqualTo(600);
        assertThat(task.endMinute()).isEqualTo(700);
        assertThat(task.opensAt()).isEqualTo(WINDOW_OPEN);
        assertThat(task.closesAt()).isEqualTo(WINDOW_CLOSE);
        assertThat(task.lateAt()).isEqualTo(LATE_AT);
        assertThat(task.status()).isEqualTo(AttendanceStatus.TASK_OPEN);

        assertThat(detail.statistics().totalStudents()).isEqualTo(3);
        assertThat(detail.statistics().presentCount()).isZero();
        assertThat(detail.statistics().lateCount()).isZero();
        assertThat(detail.statistics().absentCount()).isEqualTo(3);
        assertThat(detail.statistics().leaveCount()).isZero();
        assertThat(detail.statistics().checkedCount()).isZero();
        assertThat(detail.statistics().attendanceRate()).isEqualTo(0.0);

        assertThat(countRecords(task.id())).isEqualTo(3);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM att_record WHERE task_id = ? AND status = 'ABSENT' AND source = 'SYSTEM' "
                        + "AND checked_at IS NULL AND leave_id IS NULL", Long.class, task.id())).isEqualTo(3);
        assertThat(taskMapper.countBySessionId(CS1)).isEqualTo(1);
    }

    @Test
    void teacherCanSelectOnlyOwnActiveUpcomingSessionsWithoutAnAttendanceTask() {
        assertThat(taskService.publishableSessions(TODAY, TEACHER_1))
                .extracting(session -> session.classSessionId())
                .containsExactly(CS1, CS3);
        assertThat(taskService.publishableSessions(TODAY, TEACHER_2))
                .extracting(session -> session.classSessionId()).containsExactly(CS2);
        assertCode(() -> taskService.publishableSessions(TODAY, STUDENT_1), ErrorCode.AUTH_FORBIDDEN);
        createOpenTask(CS1);
        assertThat(taskService.publishableSessions(TODAY, TEACHER_1))
                .extracting(session -> session.classSessionId()).containsExactly(CS3);
        assertThat(taskService.publishableSessions(TODAY.plusDays(1), TEACHER_1)).isEmpty();
    }

    @Test
    @DisplayName("任务状态按时间推导：未开始/进行中/已结束，不依赖定时任务")
    void derivesTaskStatusFromTime() {
        AttendanceTaskDetailView open = createOpenTask(CS1);
        assertThat(open.task().status()).isEqualTo(AttendanceStatus.TASK_OPEN);

        AttendanceTaskDetailView future = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        assertThat(future.task().status()).isEqualTo(AttendanceStatus.TASK_NOT_STARTED);

        AttendanceTaskDetailView ended = createTask(TC2, CS2,
                TODAY.atTime(10, 0), TODAY.atTime(10, 4), TODAY.atTime(10, 2), TEACHER_2);
        assertThat(ended.task().status()).isEqualTo(AttendanceStatus.TASK_CLOSED);
    }

    @Test
    @DisplayName("教学班不存在时拒绝创建")
    void rejectsMissingTeachingClass() {
        assertCode(() -> createTask("att-no-such-class", CS1, WINDOW_OPEN, WINDOW_CLOSE, LATE_AT, TEACHER_1),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("课次不存在时拒绝创建")
    void rejectsMissingSession() {
        assertCode(() -> createTask(TC1, "att-no-such-session", WINDOW_OPEN, WINDOW_CLOSE, LATE_AT, TEACHER_1),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("学期停用视为教学班无效，拒绝创建")
    void rejectsDisabledSemester() {
        assertCode(() -> createTask(TC_OFF_SEM, CS_OFF, WINDOW_OPEN, WINDOW_CLOSE, LATE_AT, TEACHER_1),
                ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("课程停用视为教学班无效，拒绝创建")
    void rejectsDisabledCourse() {
        insertSession("att-session-offc", TC_OFF_COURSE, ROOM, TODAY, 600, 700, "ACTIVE");
        assertCode(() -> createTask(TC_OFF_COURSE, "att-session-offc", WINDOW_OPEN, WINDOW_CLOSE,
                LATE_AT, TEACHER_1), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("非任课教师不能为他人教学班创建任务")
    void rejectsTeacherWithoutPermission() {
        assertCode(() -> createTask(TC1, CS1, WINDOW_OPEN, WINDOW_CLOSE, LATE_AT, TEACHER_2),
                ErrorCode.AUTH_FORBIDDEN);
        assertThat(countTasks(CS1)).isZero();
    }

    @Test
    @DisplayName("课次属于其它教学班时拒绝创建")
    void rejectsSessionOfAnotherClass() {
        assertCode(() -> createTask(TC2, CS1, WINDOW_OPEN, WINDOW_CLOSE, LATE_AT, TEACHER_2),
                ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("签到时间非法：倒序、跨天、与课次不重叠、迟到阈值越界")
    void rejectsInvalidWindowVariants() {
        assertCode(() -> createTask(TC1, CS1, WINDOW_CLOSE, WINDOW_OPEN, null, TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> createTask(TC1, CS1, WINDOW_OPEN.plusDays(1), WINDOW_CLOSE.plusDays(1), null, TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> createTask(TC1, CS1, TODAY.atTime(7, 0), TODAY.atTime(8, 0), null, TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> createTask(TC1, CS1, WINDOW_OPEN, WINDOW_CLOSE, WINDOW_OPEN.minusMinutes(5), TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertThat(countTasks(CS1)).isZero();
    }

    @Test
    @DisplayName("同一课次重复创建任务被拒绝")
    void rejectsDuplicateTaskForSession() {
        createOpenTask(CS1);
        assertCode(() -> createOpenTask(CS1), ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(countTasks(CS1)).isEqualTo(1);
    }

    @Test
    @DisplayName("课次状态不是 ACTIVE 时拒绝创建")
    void rejectsInactiveSession() {
        assertCode(() -> createTask(TC1, CS_CANCELLED, TODAY.atTime(14, 0), TODAY.atTime(14, 30),
                null, TEACHER_1), ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("名单快照写入失败时任务创建整体回滚，不留半个任务")
    void rollsBackTaskWhenRosterSnapshotFails() {
        jdbc.execute("ALTER TABLE att_record ADD CONSTRAINT chk_att_rollback CHECK (student_id <> '" + S2 + "')");
        try {
            assertThatThrownByTaskCreation();
            assertThat(countTasks(CS1)).isZero();
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM att_record", Long.class)).isZero();
        } finally {
            jdbc.execute("ALTER TABLE att_record DROP CONSTRAINT chk_att_rollback");
        }
    }

    private void assertThatThrownByTaskCreation() {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            createOpenTask(CS1);
        } catch (RuntimeException exception) {
            failure.set(exception);
        }
        assertThat(failure.get()).as("名单快照写入失败应抛出异常").isNotNull();
    }

    // ------------------------------------------------------------------ 列表 / 详情

    @Test
    @DisplayName("任务列表：教师只看本人班级，管理员可跨班；筛选、日期、分页与排序")
    void listsTasksWithScopeAndFilters() {
        AttendanceTaskDetailView open = createOpenTask(CS1);
        AttendanceTaskDetailView future = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        createTask(TC2, CS2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), TODAY.atTime(10, 15), TEACHER_2);

        PageResult<AttendanceTaskView> teacherPage = taskService.page(SEM, null, null, null, null,
                new PageQuery(1, 20), TEACHER_1);
        assertThat(teacherPage.total()).isEqualTo(2);
        assertThat(teacherPage.items()).extracting(AttendanceTaskView::id)
                .containsExactlyInAnyOrder(open.task().id(), future.task().id());

        assertThat(taskService.page(SEM, null, null, null, null, new PageQuery(1, 20), ADMIN).total())
                .isEqualTo(3);
        assertThat(taskService.page(SEM, null, null, null, null, new PageQuery(1, 20), ACADEMIC).total())
                .isEqualTo(3);
        assertThat(taskService.page(SEM, null, null, null, null, new PageQuery(1, 20), TEACHER_2).total())
                .isEqualTo(1);

        assertThat(taskService.page(SEM, TC1, null, null, null, new PageQuery(1, 20), TEACHER_1).total())
                .isEqualTo(2);
        assertThat(taskService.page(SEM, null, AttendanceStatus.TASK_OPEN, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(1);
        assertThat(taskService.page(SEM, null, AttendanceStatus.TASK_NOT_STARTED, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(1);
        assertThat(taskService.page(SEM, null, AttendanceStatus.TASK_CLOSED, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isZero();
        assertThat(taskService.page(SEM, null, null, TODAY, TODAY, new PageQuery(1, 20), TEACHER_1).total())
                .isEqualTo(2);
        assertThat(taskService.page(SEM, null, null, TODAY.plusDays(1), TODAY.plusDays(1),
                new PageQuery(1, 20), TEACHER_1).total()).isZero();

        PageResult<AttendanceTaskView> firstPage = taskService.page(SEM, null, null, null, null,
                new PageQuery(1, 1), TEACHER_1);
        PageResult<AttendanceTaskView> secondPage = taskService.page(SEM, null, null, null, null,
                new PageQuery(2, 1), TEACHER_1);
        assertThat(firstPage.items()).hasSize(1);
        assertThat(secondPage.items()).hasSize(1);
        assertThat(firstPage.items().get(0).id()).isNotEqualTo(secondPage.items().get(0).id());
        assertThat(firstPage.items().get(0).sessionDate()).isAfterOrEqualTo(secondPage.items().get(0).sessionDate());

        assertCode(() -> taskService.page(SEM, null, "UNKNOWN", null, null,
                new PageQuery(1, 20), TEACHER_1), ErrorCode.PARAM_INVALID);
        assertCode(() -> taskService.page(SEM, null, null, TODAY.plusDays(1), TODAY,
                new PageQuery(1, 20), TEACHER_1), ErrorCode.PARAM_INVALID);
    }

    @Test
    @DisplayName("任务详情：任课教师与教务可看，其它教师与学生无权；不存在返回 404")
    void detailHonoursTaskScope() {
        AttendanceTaskDetailView detail = createOpenTask(CS1);
        String taskId = detail.task().id();

        assertThat(taskService.detail(taskId, TEACHER_1).task().id()).isEqualTo(taskId);
        assertThat(taskService.detail(taskId, ACADEMIC).task().id()).isEqualTo(taskId);
        assertThat(taskService.detail(taskId, ADMIN).statistics().totalStudents()).isEqualTo(3);

        assertCode(() -> taskService.detail(taskId, TEACHER_2), ErrorCode.AUTH_FORBIDDEN);
        assertCode(() -> taskService.detail(taskId, STUDENT_1), ErrorCode.AUTH_FORBIDDEN);
        assertCode(() -> taskService.detail("att-no-such-task", TEACHER_1), ErrorCode.BIZ_NOT_FOUND);
        assertCode(() -> taskService.detail(null, TEACHER_1), ErrorCode.PARAM_INVALID);
    }

    // ------------------------------------------------------------------ 关闭 / 取消

    @Test
    @DisplayName("关闭任务后禁止签到，记录不删除；重复关闭幂等")
    void closeTaskBlocksCheckInAndIsIdempotent() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        AttendanceTaskDetailView closed = taskService.close(taskId, TEACHER_1);
        assertThat(closed.task().status()).isEqualTo(AttendanceStatus.TASK_CLOSED);
        assertThat(closed.statistics().totalStudents()).isEqualTo(3);
        assertThat(closed.statistics().absentCount()).isEqualTo(3);
        assertThat(countRecords(taskId)).isEqualTo(3);

        AttendanceTaskDetailView closedAgain = taskService.close(taskId, TEACHER_1);
        assertThat(closedAgain.task().status()).isEqualTo(AttendanceStatus.TASK_CLOSED);

        assertCode(() -> checkIn(taskId, STUDENT_1), ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(recordStatus(taskId, S1)).isEqualTo(AttendanceStatus.ABSENT);
        assertCode(() -> taskService.close(taskId, TEACHER_2), ErrorCode.AUTH_FORBIDDEN);
    }

    @Test
    @DisplayName("未开始任务可以取消并保留名单快照；取消后签到与更正均被拒绝")
    void cancelBeforeStartKeepsRecordsAndBlocksOperations() {
        AttendanceTaskDetailView created = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        String taskId = created.task().id();

        AttendanceTaskDetailView cancelled = taskService.cancel(taskId, "教室临时调整", TEACHER_1);
        assertThat(cancelled.task().status()).isEqualTo(AttendanceStatus.TASK_CANCELLED);
        assertThat(cancelled.task().cancelReason()).isEqualTo("教室临时调整");
        assertThat(cancelled.statistics().totalStudents()).isEqualTo(3);
        assertThat(countRecords(taskId)).isEqualTo(3);

        assertCode(() -> checkIn(taskId, STUDENT_1), ErrorCode.BIZ_CONFLICT_STATE);
        assertCode(() -> recordService.correct(taskId, S1,
                new com.campus.modules.attendance.dto.AttendanceCorrectionRequest(
                        AttendanceStatus.PRESENT, "误操作", null), TEACHER_1),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(taskService.cancel(taskId, "重复取消", TEACHER_1).task().status())
                .isEqualTo(AttendanceStatus.TASK_CANCELLED);
    }

    @Test
    @DisplayName("签到已开始后不能取消任务")
    void cannotCancelAfterStart() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        assertCode(() -> taskService.cancel(created.task().id(), "临时取消", TEACHER_1),
                ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("未审批请假不能计入已批准请假，核心考勤正常")
    void doesNotFabricateLeaveWhenNoApprovedLeave() {
        assertThat(leaveSupport.available()).isTrue();
        insertLeave("att-leave-1", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "PENDING");

        AttendanceTaskDetailView created = createOpenTask(CS1);
        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(jdbc.queryForObject("SELECT leave_id FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, created.task().id(), S2)).isNull();

        AttendanceTaskDetailView closed = taskService.close(created.task().id(), TEACHER_1);
        assertThat(closed.statistics().leaveCount()).isZero();
        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(closed.statistics().absentCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("名单快照：任务创建后教学班加减学生不回溯历史任务")
    void rosterChangesDoNotAffectExistingTask() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id = ? AND student_id = ?", TC1, S3);
        insertEnrollment("att-enr-late", TC1, S4);

        AttendanceTaskDetailView detail = taskService.detail(taskId, TEACHER_1);
        assertThat(detail.statistics().totalStudents()).isEqualTo(3);
        assertThat(countRecords(taskId)).isEqualTo(3);
        assertThat(recordStatus(taskId, S3)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM att_record WHERE task_id = ? AND student_id = ?",
                Long.class, taskId, S4)).isZero();
    }

    @Test
    @DisplayName("考勤任务 Mapper XML 语句全部绑定")
    void bindsTaskMapperStatements() {
        var configuration = sqlSessionFactory.getConfiguration();
        List.of("insert", "selectById", "selectByIdForUpdate", "selectDetail", "selectSessionContext",
                        "selectPage", "countPage", "selectRosterStudentIds", "selectStudentTask",
                        "selectStudentTasks", "countStudentTasks", "updateToClosed", "updateToCancelled")
                .forEach(statement -> assertThat(configuration.hasStatement(
                        "com.campus.modules.attendance.mapper.AttendanceTaskMapper." + statement))
                        .as(statement).isTrue());
    }

    @Test
    @DisplayName("空名单教学班也能建任务：统计分母为 0 时出勤率为 null")
    void emptyRosterProducesNullRate() {
        jdbc.update("DELETE FROM acad_enrollment WHERE teaching_class_id = ?", TC1);
        AttendanceTaskDetailView created = createOpenTask(CS1);
        assertThat(created.statistics().totalStudents()).isZero();
        assertThat(created.statistics().attendanceRate()).isNull();
        assertThat(countRecords(created.task().id())).isZero();
    }

    @Test
    @DisplayName("取消原因超长被拒绝，任务保持未开始")
    void rejectsOverlongCancelReason() {
        AttendanceTaskDetailView created = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        String tooLong = "x".repeat(501);
        assertCode(() -> taskService.cancel(created.task().id(), tooLong, TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertThat(taskService.detail(created.task().id(), TEACHER_1).task().status())
                .isEqualTo(AttendanceStatus.TASK_NOT_STARTED);
    }

    @Test
    @DisplayName("默认迟到阈值：未指定 lateAt 时取 opensAt+10 分钟")
    void defaultsLateThreshold() {
        LocalDateTime opens = TODAY.atTime(9, 55);
        LocalDateTime closes = TODAY.atTime(10, 40);
        AttendanceTaskDetailView created = createTask(TC1, CS1, opens, closes, null, TEACHER_1);
        assertThat(created.task().lateAt()).isEqualTo(opens.plusMinutes(10));
    }
}
