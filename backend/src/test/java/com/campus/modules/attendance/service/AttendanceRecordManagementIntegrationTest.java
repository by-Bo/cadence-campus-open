package com.campus.modules.attendance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.modules.attendance.dto.AttendanceCorrectionRequest;
import com.campus.modules.attendance.dto.AttendanceCorrectionView;
import com.campus.modules.attendance.dto.AttendanceRecordView;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.support.AttendanceTestBase;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A17 考勤记录管理：真实 SQL 查询、分页/关键词/状态/日期过滤、权限范围、人工更正与审计。
 */
class AttendanceRecordManagementIntegrationTest extends AttendanceTestBase {

    // ------------------------------------------------------------------ 查询

    @Test
    @DisplayName("记录查询：按任务/班级/学号/姓名/状态/日期过滤，分页与稳定排序")
    void queriesRecordsWithFiltersAndPagination() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();
        checkIn(taskId, STUDENT_1);

        PageResult<AttendanceRecordView> all = recordService.page(taskId, null, null, null, null,
                null, null, new PageQuery(1, 20), TEACHER_1);
        assertThat(all.total()).isEqualTo(3);
        assertThat(all.items()).extracting(AttendanceRecordView::studentNo)
                .containsExactly("ATT2024001", "ATT2024002", "ATT2024003");
        AttendanceRecordView present = all.items().get(0);
        assertThat(present.studentId()).isEqualTo(S1);
        assertThat(present.studentName()).isEqualTo("艾考勤");
        assertThat(present.status()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(present.checkedAt()).isEqualTo(NOW);
        assertThat(present.source()).isEqualTo("STUDENT");
        assertThat(present.taskDate()).isEqualTo(TODAY);
        assertThat(present.startTime()).hasToString("10:00");
        assertThat(present.endTime()).hasToString("11:40");
        assertThat(present.teachingClassId()).isEqualTo(TC1);
        assertThat(present.classCode()).isEqualTo("ATT-C1");
        assertThat(present.courseName()).isEqualTo("考勤课程一");
        assertThat(all.items().get(1).status()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(all.items().get(1).checkedAt()).isNull();
        assertThat(all.items().get(1).remark()).isNull();

        assertThat(recordService.page(null, TC1, null, null, null, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(3);
        assertThat(recordService.page(null, null, "2024002", null, null, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(1);
        assertThat(recordService.page(null, null, null, "白", null, null, null,
                new PageQuery(1, 20), TEACHER_1).items().get(0).studentId()).isEqualTo(S2);
        assertThat(recordService.page(taskId, null, null, null, AttendanceStatus.PRESENT, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(1);
        assertThat(recordService.page(taskId, null, null, null, AttendanceStatus.ABSENT, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(2);
        assertThat(recordService.page(null, null, null, null, null, TODAY, TODAY,
                new PageQuery(1, 20), TEACHER_1).total()).isEqualTo(3);
        assertThat(recordService.page(null, null, null, null, null, TODAY.plusDays(1), TODAY.plusDays(1),
                new PageQuery(1, 20), TEACHER_1).total()).isZero();
        assertThat(recordService.page("att-no-such-task", null, null, null, null, null, null,
                new PageQuery(1, 20), TEACHER_1).total()).isZero();

        PageResult<AttendanceRecordView> firstPage = recordService.page(taskId, null, null, null, null,
                null, null, new PageQuery(1, 2), TEACHER_1);
        PageResult<AttendanceRecordView> secondPage = recordService.page(taskId, null, null, null, null,
                null, null, new PageQuery(2, 2), TEACHER_1);
        assertThat(firstPage.items()).hasSize(2);
        assertThat(secondPage.items()).hasSize(1);
        assertThat(firstPage.total()).isEqualTo(3);

        assertCode(() -> recordService.page(taskId, null, null, null, "UNKNOWN", null, null,
                new PageQuery(1, 20), TEACHER_1), ErrorCode.PARAM_INVALID);
        assertCode(() -> recordService.page(taskId, null, null, null, null, TODAY.plusDays(1), TODAY,
                new PageQuery(1, 20), TEACHER_1), ErrorCode.PARAM_INVALID);
        assertCode(() -> recordService.page(taskId, null, null, null, null, null, null,
                new PageQuery(1, 20), STUDENT_1), ErrorCode.AUTH_FORBIDDEN);
    }

    @Test
    @DisplayName("记录查询按教师任教范围隔离；管理员可跨班查看")
    void queryIsScopedToTeacherClasses() {
        AttendanceTaskDetailView created = createOpenTask(CS1);

        assertThat(recordService.page(null, null, null, null, null, null, null,
                new PageQuery(1, 20), TEACHER_2).total()).isZero();
        assertThat(recordService.page(created.task().id(), null, null, null, null, null, null,
                new PageQuery(1, 20), ADMIN).total()).isEqualTo(3);
        assertThat(recordService.page(created.task().id(), null, null, null, null, null, null,
                new PageQuery(1, 20), ACADEMIC).total()).isEqualTo(3);
    }

    // ------------------------------------------------------------------ 人工更正

    @Test
    @DisplayName("人工更正：状态、来源、原因、签到时间与审计一次事务提交")
    void correctsRecordAndKeepsAudit() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        AttendanceRecordView corrected = recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "补签：网络故障", null),
                TEACHER_1);

        assertThat(corrected.studentId()).isEqualTo(S2);
        assertThat(corrected.status()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(corrected.source()).isEqualTo("TEACHER");
        assertThat(corrected.remark()).isEqualTo("补签：网络故障");
        assertThat(corrected.checkedAt()).isEqualTo(NOW);

        List<AttendanceCorrectionView> history = recordService.corrections(taskId, S2, TEACHER_1);
        assertThat(history).hasSize(1);
        AttendanceCorrectionView audit = history.get(0);
        assertThat(audit.oldStatus()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(audit.newStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(audit.oldCheckedAt()).isNull();
        assertThat(audit.newCheckedAt()).isEqualTo(NOW);
        assertThat(audit.reason()).isEqualTo("补签：网络故障");
        assertThat(audit.operatorId()).isEqualTo(T1);
        assertThat(audit.operatorName()).isEqualTo("考勤教师一");
        assertThat(audit.createdAt()).isNotNull();

        AttendanceTaskDetailView detail = taskService.detail(taskId, TEACHER_1);
        assertThat(detail.statistics().presentCount()).isEqualTo(1);
        assertThat(detail.statistics().absentCount()).isEqualTo(2);
        assertThat(detail.statistics().checkedCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("更正原因为空或超长、状态非法时拒绝，原记录不变")
    void rejectsInvalidCorrectionPayload() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        assertCode(() -> recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, " ", null), TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "x".repeat(501), null), TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest("NOT_A_STATUS", "原因", null), TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertCode(() -> recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "未来时间", NOW.plusMinutes(5)),
                TEACHER_1), ErrorCode.PARAM_INVALID);

        assertThat(recordStatus(taskId, S2)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(recordService.corrections(taskId, S2, TEACHER_1)).isEmpty();
    }

    @Test
    @DisplayName("更正为同一状态且签到时间未变化时拒绝，避免无意义审计")
    void rejectsUnchangedStatus() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();
        checkIn(taskId, STUDENT_1);

        assertCode(() -> recordService.correct(taskId, S1,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "重复提交", null), TEACHER_1),
                ErrorCode.PARAM_INVALID);
        assertThat(recordService.corrections(taskId, S1, TEACHER_1)).isEmpty();
    }

    @Test
    @DisplayName("不在任务名单的学生不能更正")
    void rejectsStudentOutsideRoster() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        assertCode(() -> recordService.correct(taskId, S4,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "补签", null), TEACHER_1),
                ErrorCode.BIZ_NOT_FOUND);
        assertCode(() -> recordService.correct(taskId, "att-no-such-student",
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "补签", null), TEACHER_1),
                ErrorCode.BIZ_NOT_FOUND);
    }

    @Test
    @DisplayName("非任课教师不能更正他人班级记录；教务/管理员可以")
    void correctionRequiresClassManager() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        assertCode(() -> recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "越权", null), TEACHER_2),
                ErrorCode.AUTH_FORBIDDEN);
        assertThat(recordStatus(taskId, S2)).isEqualTo(AttendanceStatus.ABSENT);

        AttendanceRecordView byAcademic = recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.LATE, "教务核验", NOW.minusMinutes(1)),
                ACADEMIC);
        assertThat(byAcademic.status()).isEqualTo(AttendanceStatus.LATE);
        assertThat(byAcademic.checkedAt()).isEqualTo(NOW.minusMinutes(1));
    }

    @Test
    @DisplayName("已关闭任务仍可人工更正；已取消任务不能更正")
    void correctionAllowedAfterCloseButNotAfterCancel() {
        AttendanceTaskDetailView open = createOpenTask(CS1);
        taskService.close(open.task().id(), TEACHER_1);
        assertThat(recordService.correct(open.task().id(), S3,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "课后核验", null), TEACHER_1)
                .status()).isEqualTo(AttendanceStatus.PRESENT);

        AttendanceTaskDetailView future = createTask(TC1, CS3,
                TODAY.atTime(13, 50), TODAY.atTime(14, 30), TODAY.atTime(14, 15), TEACHER_1);
        taskService.cancel(future.task().id(), "停课", TEACHER_1);
        assertCode(() -> recordService.correct(future.task().id(), S1,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "课后核验", null), TEACHER_1),
                ErrorCode.BIZ_CONFLICT_STATE);
    }

    @Test
    @DisplayName("更正历史只追加：两次更正保留完整链路，当前值取最后一次")
    void correctionHistoryIsAppendOnly() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "第一次：补签", null), TEACHER_1);
        recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.LATE, "第二次：改为迟到", NOW.minusMinutes(3)),
                TEACHER_1);

        List<AttendanceCorrectionView> history = recordService.corrections(taskId, S2, TEACHER_1);
        assertThat(history).hasSize(2);
        assertThat(history).extracting(view -> view.oldStatus() + "->" + view.newStatus())
                .containsExactlyInAnyOrder(
                        AttendanceStatus.ABSENT + "->" + AttendanceStatus.PRESENT,
                        AttendanceStatus.PRESENT + "->" + AttendanceStatus.LATE);
        assertThat(history).extracting(AttendanceCorrectionView::reason)
                .containsExactlyInAnyOrder("第一次：补签", "第二次：改为迟到");
        assertThat(recordStatus(taskId, S2)).isEqualTo(AttendanceStatus.LATE);
        assertThat(jdbc.queryForObject(
                "SELECT correction_reason FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, taskId, S2)).isEqualTo("第二次：改为迟到");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM att_correction WHERE task_id = ? AND student_id = ?",
                Long.class, taskId, S2)).isEqualTo(2);
    }

    @Test
    @DisplayName("更正为缺勤会清空签到时间与请假关联")
    void correctionToAbsentClearsCheckIn() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();
        checkIn(taskId, STUDENT_1);

        AttendanceRecordView corrected = recordService.correct(taskId, S1,
                new AttendanceCorrectionRequest(AttendanceStatus.ABSENT, "签到无效：代签", null), TEACHER_1);

        assertThat(corrected.status()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(corrected.checkedAt()).isNull();
        assertThat(jdbc.queryForObject(
                "SELECT leave_id FROM att_record WHERE task_id = ? AND student_id = ?",
                String.class, taskId, S1)).isNull();
        assertThat(taskService.detail(taskId, TEACHER_1).statistics().absentCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("没有已批准请假时不能更正为请假，也不留下审计")
    void cannotMarkLeaveWithoutApprovedLeave() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        assertCode(() -> recordService.correct(taskId, S2,
                new AttendanceCorrectionRequest(AttendanceStatus.LEAVE, "事假", null), TEACHER_1),
                ErrorCode.BIZ_CONFLICT_STATE);
        assertThat(recordStatus(taskId, S2)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(recordService.corrections(taskId, S2, TEACHER_1)).isEmpty();
    }

    @Test
    @DisplayName("审计写入失败时状态更新一并回滚，不出现无痕更正")
    void auditFailureRollsBackStatusChange() {
        AttendanceTaskDetailView created = createOpenTask(CS1);
        String taskId = created.task().id();

        jdbc.execute("ALTER TABLE att_correction ADD CONSTRAINT chk_att_audit_fail "
                + "CHECK (operator_id <> '" + T1 + "')");
        try {
            assertThatThrownBy(() -> recordService.correct(taskId, S2,
                    new AttendanceCorrectionRequest(AttendanceStatus.PRESENT, "补签", null), TEACHER_1))
                    .isInstanceOf(RuntimeException.class);
            assertThat(recordStatus(taskId, S2)).isEqualTo(AttendanceStatus.ABSENT);
            assertThat(jdbc.queryForObject(
                    "SELECT checked_at FROM att_record WHERE task_id = ? AND student_id = ?",
                    java.time.LocalDateTime.class, taskId, S2)).isNull();
            assertThat(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM att_correction WHERE task_id = ?", Long.class, taskId)).isZero();
        } finally {
            jdbc.execute("ALTER TABLE att_correction DROP CONSTRAINT chk_att_audit_fail");
        }
    }

    @Test
    @DisplayName("考勤记录 / 更正 Mapper XML 语句全部绑定")
    void bindsRecordMapperStatements() {
        var configuration = sqlSessionFactory.getConfiguration();
        List.of("insertBatch", "selectById", "selectByTaskAndStudent", "selectByTaskAndStudentForUpdate",
                        "selectByTaskId", "countChecked", "updateCheckIn", "updateByCorrection",
                        "updateToLeave", "selectStatistics", "selectViewById", "selectPage", "countPage")
                .forEach(statement -> assertThat(configuration.hasStatement(
                        "com.campus.modules.attendance.mapper.AttendanceRecordMapper." + statement))
                        .as(statement).isTrue());
        List.of("insert", "selectByTaskAndStudent").forEach(statement ->
                assertThat(configuration.hasStatement(
                        "com.campus.modules.attendance.mapper.AttendanceCorrectionMapper." + statement))
                        .as(statement).isTrue());
    }
}
