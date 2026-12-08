package com.campus.modules.attendance.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.campus.common.api.ErrorCode;
import com.campus.modules.attendance.dto.AttendanceCorrectionRequest;
import com.campus.modules.attendance.dto.AttendanceRecordView;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.support.AttendanceTestBase;
import com.campus.modules.leave.service.LeaveReadService;
import com.campus.modules.leave.service.LeaveReadService.ApprovedLeave;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * 请假联动（只读集成成员 5 的 LeaveReadService）。
 *
 * <p>测试替身严格按契约查询 leave_request 中 APPROVED 的记录，不做任何"把请假映射成缺勤豁免"
 * 的额外逻辑；时间重叠判断、只影响本人等规则由考勤 Service 自己负责。</p>
 */
class AttendanceLeaveIntegrationTest extends AttendanceTestBase {

    @Autowired
    private LeaveReadService leaveReadService;

    @Autowired
    private AttendanceLeaveSupport leaveSupport;

    // ------------------------------------------------------------------ 创建 / 关闭同步

    @Test
    @DisplayName("已批准且与课次重叠的请假：创建任务时直接生成 LEAVE 并关联 leave_id")
    void approvedLeaveAtCreationBecomesLeave() {
        assertThat(leaveSupport.available()).isTrue();
        insertLeave("att-leave-1", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");

        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.LEAVE);
        assertThat(jdbc.queryForObject(
                "SELECT leave_id FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, created.task().id(), S2)).isEqualTo("att-leave-1");
        assertThat(created.statistics().totalStudents()).isEqualTo(3);
        assertThat(created.statistics().leaveCount()).isEqualTo(1);
        assertThat(created.statistics().absentCount()).isEqualTo(2);
        assertThat(created.statistics().checkedCount()).isZero();
        assertThat(created.statistics().attendanceRate()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("未批准请假不产生 LEAVE")
    void pendingLeaveIsIgnored() {
        insertLeave("att-leave-pending", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "PENDING");

        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(created.statistics().leaveCount()).isZero();
    }

    @Test
    @DisplayName("时间不重叠的批准请假不产生 LEAVE（整日请假不等于整日免除）")
    void nonOverlappingLeaveIsIgnored() {
        insertLeave("att-leave-early", S2, TODAY.atTime(8, 0), TODAY.atTime(9, 0), "APPROVED");
        insertLeave("att-leave-next-day", S3, TODAY.plusDays(1).atTime(10, 0),
                TODAY.plusDays(1).atTime(11, 40), "APPROVED");

        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(recordStatus(created.task().id(), S3)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(created.statistics().leaveCount()).isZero();
    }

    @Test
    @DisplayName("请假只影响对应学生，不扩散到同班其他人")
    void leaveOnlyAffectsThatStudent() {
        insertLeave("att-leave-s2", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");

        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.LEAVE);
        assertThat(recordStatus(created.task().id(), S1)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(recordStatus(created.task().id(), S3)).isEqualTo(AttendanceStatus.ABSENT);
    }

    @Test
    @DisplayName("请假审批晚于任务创建：关闭任务时把未签到记录同步为 LEAVE")
    void closeSyncsLateApprovedLeave() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);

        insertLeave("att-leave-late", S2, TODAY.atTime(10, 10), TODAY.atTime(11, 0), "APPROVED");
        AttendanceTaskDetailView closed = taskService.close(created.task().id(), TEACHER_1);

        assertThat(closed.task().status()).isEqualTo(AttendanceStatus.TASK_CLOSED);
        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.LEAVE);
        assertThat(closed.statistics().leaveCount()).isEqualTo(1);
        assertThat(closed.statistics().absentCount()).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "SELECT leave_id FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, created.task().id(), S2)).isEqualTo("att-leave-late");
    }

    @Test
    @DisplayName("部分重叠的已批准请假同样视为请假（与阶段说明一致，记录与团队文档差异）")
    void partiallyOverlappingLeaveCountsAsLeave() {
        insertLeave("att-leave-partial", S2, TODAY.atTime(11, 0), TODAY.atTime(12, 0), "APPROVED");

        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.LEAVE);
    }

    @Test
    @DisplayName("请假刚好在课次开始时结束：不算重叠")
    void leaveEndingAtSessionStartIsNotOverlap() {
        insertLeave("att-leave-boundary", S2, TODAY.atTime(9, 0), TODAY.atTime(10, 0), "APPROVED");

        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);
    }

    // ------------------------------------------------------------------ 签到联动

    @Test
    @DisplayName("已批准请假不能通过普通签到改变状态；同班其他学生可正常签到")
    void approvedLeaveBlocksCheckInButOthersCanCheckIn() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        insertLeave("att-leave-block", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");

        String s2Message = messageOf(() -> checkIn(created.task().id(), STUDENT_2));
        assertThat(s2Message).contains("已批准请假");
        assertThat(recordStatus(created.task().id(), S2)).isEqualTo(AttendanceStatus.ABSENT);

        assertThat(checkIn(created.task().id(), STUDENT_1).status()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(recordStatus(created.task().id(), S1)).isEqualTo(AttendanceStatus.PRESENT);
    }

    @Test
    @DisplayName("任务创建后请假才批准：签到仍被拒绝，避免覆盖请假事实")
    void leaveApprovedAfterCreationStillBlocksCheckIn() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        insertLeave("att-leave-after", S3, TODAY.atTime(9, 55), TODAY.atTime(10, 20), "APPROVED");

        String message = messageOf(() -> checkIn(created.task().id(), STUDENT_3));
        assertThat(message).contains("已批准请假");
        assertThat(recordStatus(created.task().id(), S3)).isEqualTo(AttendanceStatus.ABSENT);
    }

    // ------------------------------------------------------------------ 更正 / 统计

    @Test
    @DisplayName("人工更正为 LEAVE 必须有重叠的批准请假，否则拒绝")
    void correctionToLeaveRequiresApprovedOverlap() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        insertLeave("att-leave-correct", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");
        String taskId = created.task().id();

        AttendanceRecordView corrected = recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.LEAVE, "已批准病假", null), TEACHER_1);
        assertThat(corrected.status()).isEqualTo(AttendanceStatus.LEAVE);
        assertThat(corrected.checkedAt()).isNull();
        assertThat(jdbc.queryForObject(
                "SELECT leave_id FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, taskId, S2)).isEqualTo("att-leave-correct");

        assertCode(() -> recordService.correct(taskId, S3,
                new AttendanceCorrectionRequest(AttendanceStatus.LEAVE, "无请假记录", null), TEACHER_1),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(recordStatus(taskId, S3)).isEqualTo(AttendanceStatus.ABSENT);
    }

    @Test
    @DisplayName("从 LEAVE 更正为出勤时清空 leave_id，但审计保留请假历史")
    void correctionFromLeaveClearsLeaveLink() {
        insertLeave("att-leave-clear", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();
        assertThat(recordStatus(taskId, S2)).isEqualTo(AttendanceStatus.LEAVE);

        AttendanceRecordView corrected = recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "请假取消，实际出勤", null), TEACHER_1);
        assertThat(corrected.status()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(corrected.checkedAt()).isEqualTo(NOW);
        assertThat(jdbc.queryForObject(
                "SELECT leave_id FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, taskId, S2)).isNull();
        assertThat(recordService.corrections(taskId, S2, TEACHER_1)).hasSize(1);
    }

    @Test
    @DisplayName("出勤率分母排除请假：1 出勤 / (3 人 - 1 请假) = 0.5")
    void attendanceRateExcludesLeave() {
        insertLeave("att-leave-rate", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");
        AttendanceTaskDetailView created = createOpenTask(CS1);
        checkIn(created.task().id(), STUDENT_1);

        AttendanceTaskDetailView detail = taskService.detail(created.task().id(), TEACHER_1);

        assertThat(detail.statistics().totalStudents()).isEqualTo(3);
        assertThat(detail.statistics().presentCount()).isEqualTo(1);
        assertThat(detail.statistics().leaveCount()).isEqualTo(1);
        assertThat(detail.statistics().absentCount()).isEqualTo(1);
        assertThat(detail.statistics().attendanceRate()).isEqualTo(0.5);
    }

    @Test
    @DisplayName("已批准请假列表只读：考勤不修改 leave_request")
    void neverWritesLeaveData() {
        insertLeave("att-leave-readonly", S2, TODAY.atTime(10, 0), TODAY.atTime(11, 40), "APPROVED");
        AttendanceTaskDetailView created = createOpenTask(CS1);
        taskService.close(created.task().id(), TEACHER_1);
        recordService.correct(created.task().id(), S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "核验后出勤", null), TEACHER_1);

        assertThat(jdbc.queryForObject(
                "SELECT status FROM leave_request WHERE id = ?", String.class, "att-leave-readonly"))
                .isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM leave_request WHERE id LIKE 'att-%'", Long.class)).isEqualTo(1);
    }

}
