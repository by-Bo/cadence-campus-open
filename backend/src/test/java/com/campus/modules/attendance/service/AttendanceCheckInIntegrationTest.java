package com.campus.modules.attendance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.modules.attendance.dto.AttendanceCheckInResult;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.dto.StudentAttendanceTaskView;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.support.AttendanceTestBase;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * M13 学生考勤与签到：时间窗口、迟到、重复签到、并发签到、身份与名单范围、并发边界。
 */
class AttendanceCheckInIntegrationTest extends AttendanceTestBase {

    // ------------------------------------------------------------------ 签到状态

    @Test
    @DisplayName("正常签到：服务端时间早于迟到阈值 → PRESENT，签到时间取服务端时钟")
    void checksInOnTimeAsPresent() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        AttendanceCheckInResult result = checkIn(taskId, STUDENT_1);

        assertThat(result.status()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(result.late()).isFalse();
        assertThat(result.alreadyCheckedIn()).isFalse();
        assertThat(result.checkedAt()).isEqualTo(NOW);
        assertThat(result.studentId()).isEqualTo(S1);
        assertThat(recordStatus(taskId, S1)).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(jdbc.queryForObject("SELECT source FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, taskId, S1)).isEqualTo("STUDENT");

        AttendanceTaskDetailView detail = taskService.detail(taskId, TEACHER_1);
        assertThat(detail.statistics().presentCount()).isEqualTo(1);
        assertThat(detail.statistics().absentCount()).isEqualTo(2);
        assertThat(detail.statistics().checkedCount()).isEqualTo(1);
        assertThat(detail.statistics().attendanceRate()).isEqualTo(0.3333);
    }

    @Test
    @DisplayName("迟到签到：达到迟到阈值仍在窗口内 → LATE")
    void checksInLateWhenPastLateThreshold() {
        AttendanceTaskDetailView created = createTask(TC1, CS1,
                TODAY.atTime(9, 50), TODAY.atTime(10, 30), TODAY.atTime(10, 0), TEACHER_1);

        AttendanceCheckInResult result = checkIn(created.task().id(), STUDENT_2);

        assertThat(result.status()).isEqualTo(AttendanceStatus.LATE);
        assertThat(result.late()).isTrue();
        assertThat(result.checkedAt()).isEqualTo(NOW);
        assertThat(taskService.detail(created.task().id(), TEACHER_1).statistics().lateCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("签到尚未开始时拒绝")
    void rejectsBeforeOpen() {
        AttendanceTaskDetailView created = createTask(TC1, CS1,
                TODAY.atTime(10, 10), TODAY.atTime(10, 40), TODAY.atTime(10, 30), TEACHER_1);

        String message = messageOf(() -> checkIn(created.task().id(), STUDENT_1));
        assertThat(message).contains("尚未开始");
        assertThat(recordStatus(created.task().id(), S1)).isEqualTo(AttendanceStatus.ABSENT);
    }

    @Test
    @DisplayName("签到时间窗口已结束时拒绝（未手动关闭也算结束）")
    void rejectsAfterWindow() {
        AttendanceTaskDetailView created = createTask(TC1, CS1,
                TODAY.atTime(10, 0), TODAY.atTime(10, 4), TODAY.atTime(10, 2), TEACHER_1);

        String message = messageOf(() -> checkIn(created.task().id(), STUDENT_1));
        assertThat(message).contains("已结束");
        assertThat(recordStatus(created.task().id(), S1)).isEqualTo(AttendanceStatus.ABSENT);
    }

    @Test
    @DisplayName("教师手动关闭后拒绝签到，已有记录保留")
    void rejectsAfterManualClose() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        taskService.close(created.task().id(), TEACHER_1);

        assertCode(() -> checkIn(created.task().id(), STUDENT_1), ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(recordStatus(created.task().id(), S1)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(countRecords(created.task().id())).isEqualTo(3);
    }

    @Test
    @DisplayName("已取消任务拒绝签到")
    void rejectsCancelled() {
        AttendanceTaskDetailView created = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        taskService.cancel(created.task().id(), "课程取消", TEACHER_1);

        String message = messageOf(() -> checkIn(created.task().id(), STUDENT_1));
        assertThat(message).contains("已取消");
    }

    @Test
    @DisplayName("签到只认服务端时钟：接口没有任何时间入参，签到时间与状态由服务器时间决定")
    void checkInUsesServerClockOnly() {
        AttendanceTaskDetailView created = createOpenTask(CS1);

        AttendanceCheckInResult result = checkIn(created.task().id(), STUDENT_1);

        // 固定服务端时钟为 10:05，早于迟到阈值 10:15 → PRESENT；真实墙钟时间不参与判断
        assertThat(result.checkedAt()).isEqualTo(NOW);
        assertThat(result.status()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(result.late()).isFalse();
        assertThat(jdbc.queryForObject(
                "SELECT checked_at FROM att_record WHERE task_id = ? AND student_id = ?",
                java.time.LocalDateTime.class, created.task().id(), S1)).isEqualTo(NOW);
    }

    // ------------------------------------------------------------------ 身份 / 名单

    @Test
    @DisplayName("学生不在任务名单（名单快照）时拒绝签到")
    void rejectsStudentNotInRoster() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        assertCode(() -> checkIn(created.task().id(), STUDENT_4), ErrorCode.AUTH_FORBIDDEN);
        assertThat(countRecords(created.task().id())).isEqualTo(3);
    }

    @Test
    @DisplayName("教师/管理员不能冒充学生签到")
    void rejectsNonStudentActor() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        assertCode(() -> checkIn(created.task().id(), TEACHER_1), ErrorCode.AUTH_FORBIDDEN);
        assertCode(() -> checkIn(created.task().id(), ADMIN), ErrorCode.AUTH_FORBIDDEN);
        assertCode(() -> checkIn(created.task().id(), null), ErrorCode.AUTH_UNAUTHORIZED);
    }

    @Test
    @DisplayName("任务不存在时返回 404")
    void rejectsUnknownTask() {
        assertCode(() -> checkIn("att-no-such-task", STUDENT_1), ErrorCode.BIZ_NOT_FOUND);
    }

    // ------------------------------------------------------------------ 重复 / 并发

    @Test
    @DisplayName("重复签到幂等：不新增记录、不覆盖首次签到时间")
    void duplicateCheckInIsIdempotent() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        AttendanceCheckInResult first = checkIn(taskId, STUDENT_1);
        AttendanceCheckInResult second = checkIn(taskId, STUDENT_1);

        assertThat(second.alreadyCheckedIn()).isTrue();
        assertThat(second.checkedAt()).isEqualTo(first.checkedAt());
        assertThat(second.status()).isEqualTo(first.status());
        assertThat(countRecords(taskId)).isEqualTo(3);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM att_record WHERE task_id = ? AND student_id = ?",
                Long.class, taskId, S1)).isEqualTo(1);
    }

    @Test
    @DisplayName("并发签到：数据库唯一约束 + 行锁 + 条件更新只产生一条签到")
    void concurrentCheckInProducesSingleCheckIn() throws Exception {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<AttendanceCheckInResult>> futures = new ArrayList<>();
        try {
            for (int index = 0; index < threads; index++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return checkIn(taskId, STUDENT_1);
                }));
            }
            start.countDown();
            List<AttendanceCheckInResult> results = new ArrayList<>();
            for (Future<AttendanceCheckInResult> future : futures) {
                results.add(future.get(20, TimeUnit.SECONDS));
            }

            assertThat(results).hasSize(threads);
            assertThat(results).allSatisfy(result -> {
                assertThat(result.status()).isEqualTo(AttendanceStatus.PRESENT);
                assertThat(result.checkedAt()).isEqualTo(NOW);
            });
            assertThat(results.stream().filter(result -> !result.alreadyCheckedIn()).count()).isEqualTo(1);
            assertThat(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM att_record WHERE task_id = ? AND student_id = ? AND checked_at IS NOT NULL",
                    Long.class, taskId, S1)).isEqualTo(1);
            assertThat(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM att_record WHERE task_id = ? AND student_id = ?",
                    Long.class, taskId, S1)).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("任务关闭与签到并发：要么签到先完成，要么关闭先发生并拒绝签到，不会出现关闭后写入")
    void closeAndCheckInRaceStaysConsistent() throws Exception {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<AttendanceCheckInResult> checkInFuture = pool.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            return checkIn(taskId, STUDENT_1);
        });
        Future<AttendanceTaskDetailView> closeFuture = pool.submit(() -> {
            start.await(5, TimeUnit.SECONDS);
            return taskService.close(taskId, TEACHER_1);
        });
        try {
            start.countDown();
            AttendanceTaskDetailView closed = closeFuture.get(20, TimeUnit.SECONDS);
            assertThat(closed.task().status()).isEqualTo(AttendanceStatus.TASK_CLOSED);

            AttendanceCheckInResult result = null;
            try {
                result = checkInFuture.get(20, TimeUnit.SECONDS);
            } catch (ExecutionException failure) {
                assertThat(failure.getCause()).isInstanceOf(BizException.class);
                assertThat(((BizException) failure.getCause()).code()).isEqualTo(ErrorCode.BIZ_CONFLICT_STATE);
            }
            if (result != null) {
                assertThat(recordStatus(taskId, S1)).isEqualTo(AttendanceStatus.PRESENT);
                assertThat(result.checkedAt()).isEqualTo(NOW);
            } else {
                assertThat(recordStatus(taskId, S1)).isEqualTo(AttendanceStatus.ABSENT);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    // ------------------------------------------------------------------ 学生查询

    @Test
    @DisplayName("学生任务列表：只看本人名单内的任务，按课次时间倒序，支持筛选与分页")
    void studentTaskListScopeAndFilters() {
        AttendanceTaskDetailView morning = createOpenTask(CS1);
        AttendanceTaskDetailView afternoon = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        checkIn(morning.task().id(), STUDENT_1);

        PageResult<StudentAttendanceTaskView> page = studentService.myTasks(null, null, null, null, null,
                new PageQuery(1, 20), STUDENT_1);
        assertThat(page.total()).isEqualTo(2);
        assertThat(page.items()).extracting(StudentAttendanceTaskView::taskId)
                .containsExactly(afternoon.task().id(), morning.task().id());
        StudentAttendanceTaskView checked = page.items().get(1);
        assertThat(checked.myStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(checked.myCheckedAt()).isEqualTo(NOW);
        assertThat(checked.canCheckIn()).isFalse();
        assertThat(page.items().get(0).canCheckIn()).isFalse();
        assertThat(page.items().get(0).status()).isEqualTo(AttendanceStatus.TASK_NOT_STARTED);

        assertThat(studentService.myTasks(null, null, null, null, null,
                new PageQuery(1, 20), STUDENT_2).items())
                .filteredOn(item -> morning.task().id().equals(item.taskId()))
                .singleElement()
                .satisfies(item -> assertThat(item.canCheckIn()).isTrue());
        assertThat(studentService.myTasks(null, null, null, null, null,
                new PageQuery(1, 20), STUDENT_4).total()).isZero();

        assertThat(studentService.myTasks(SEM, null, null, null, null,
                new PageQuery(1, 20), STUDENT_1).total()).isEqualTo(2);
        assertThat(studentService.myTasks(SEM_OFF, null, null, null, null,
                new PageQuery(1, 20), STUDENT_1).total()).isZero();
        assertThat(studentService.myTasks(null, C1, null, null, null,
                new PageQuery(1, 20), STUDENT_1).total()).isEqualTo(2);
        assertThat(studentService.myTasks(null, C_OFF, null, null, null,
                new PageQuery(1, 20), STUDENT_1).total()).isZero();
        assertThat(studentService.myTasks(null, null, AttendanceStatus.TASK_OPEN, null, null,
                new PageQuery(1, 20), STUDENT_1).total()).isEqualTo(1);
        assertThat(studentService.myTasks(null, null, AttendanceStatus.TASK_NOT_STARTED, null, null,
                new PageQuery(1, 20), STUDENT_1).total()).isEqualTo(1);
        assertThat(studentService.myTasks(null, null, null, TODAY, TODAY,
                new PageQuery(1, 20), STUDENT_1).total()).isEqualTo(2);
        assertThat(studentService.myTasks(null, null, null, TODAY.plusDays(1), TODAY.plusDays(1),
                new PageQuery(1, 20), STUDENT_1).total()).isZero();
        assertThat(studentService.myTasks(null, null, null, null, null,
                new PageQuery(2, 1), STUDENT_1).items()).hasSize(1);
        assertThat(studentService.myTasks(null, null, null, null, null,
                new PageQuery(3, 1), STUDENT_1).items()).isEmpty();

        assertCode(() -> studentService.myTasks(null, null, "BOGUS", null, null,
                new PageQuery(1, 20), STUDENT_1), ErrorCode.PARAM_INVALID);
        assertCode(() -> studentService.myTasks(null, null, null, TODAY.plusDays(1), TODAY,
                new PageQuery(1, 20), STUDENT_1), ErrorCode.PARAM_INVALID);
        assertCode(() -> studentService.myTasks(null, null, null, null, null,
                new PageQuery(1, 20), TEACHER_1), ErrorCode.AUTH_FORBIDDEN);
    }

    @Test
    @DisplayName("学生任务详情：不在名单返回 404，教师身份无权访问")
    void studentTaskDetailScope() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        StudentAttendanceTaskView view = studentService.detail(taskId, STUDENT_1);
        assertThat(view.taskId()).isEqualTo(taskId);
        assertThat(view.myStatus()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(view.canCheckIn()).isTrue();
        assertThat(view.courseName()).isEqualTo("考勤课程一");
        assertThat(view.classCode()).isEqualTo("ATT-C1");

        assertCode(() -> studentService.detail(taskId, STUDENT_4), ErrorCode.BIZ_NOT_FOUND);
        assertCode(() -> studentService.detail(taskId, TEACHER_1), ErrorCode.AUTH_FORBIDDEN);
        assertCode(() -> studentService.detail("att-no-such-task", STUDENT_1), ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("签到失败不影响记录：身份非法时不写入任何签到")
    void failedCheckInLeavesRecordUntouched() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        assertThatThrownBy(() -> checkIn(taskId, TEACHER_1))
                .isInstanceOf(BizException.class);
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM att_record WHERE task_id = ? AND checked_at IS NOT NULL",
                Long.class, taskId)).isZero();
        assertThat(recordStatus(taskId, S1)).isEqualTo(AttendanceStatus.ABSENT);
    }
}
