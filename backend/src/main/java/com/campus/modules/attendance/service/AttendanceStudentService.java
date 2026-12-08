package com.campus.modules.attendance.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendanceCheckInResult;
import com.campus.modules.attendance.dto.StudentAttendanceTaskView;
import com.campus.modules.attendance.mapper.AttendanceRecordMapper;
import com.campus.modules.attendance.mapper.AttendanceTaskMapper;
import com.campus.modules.attendance.model.AttendanceRecord;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.model.AttendanceTask;
import com.campus.modules.attendance.model.AttendanceTaskRow;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * M13 学生考勤与签到。
 *
 * <p>学生身份只来自 {@link Actor#accountId()}，不接受请求参数里的 studentId/accountId。
 * 可见范围由 att_record 名单快照决定：任务创建后才加入教学班的学生看不到历史任务。</p>
 *
 * <p>签到状态完全由服务端时间决定：签到窗口内且早于迟到阈值 → PRESENT；
 * 达到迟到阈值但仍在窗口内 → LATE；窗口外/已关闭/已取消一律拒绝。
 * 客户端不传时间，也无法影响判定。</p>
 */
@Service
public class AttendanceStudentService {

    private final AttendanceTaskMapper taskMapper;
    private final AttendanceRecordMapper recordMapper;
    private final AttendanceLeaveSupport leaveSupport;
    private final AttendanceClock clock;

    public AttendanceStudentService(AttendanceTaskMapper taskMapper,
                                    AttendanceRecordMapper recordMapper,
                                    AttendanceLeaveSupport leaveSupport,
                                    AttendanceClock clock) {
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
        this.leaveSupport = leaveSupport;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<StudentAttendanceTaskView> myTasks(String semesterId, String courseId,
                                                         String taskStatus, LocalDate dateFrom,
                                                         LocalDate dateTo, PageQuery query,
                                                         Actor actor) {
        AttendanceAuthorization.requireStudent(actor);
        String normalizedStatus = normalizeTaskStatus(taskStatus);
        requireDateRange(dateFrom, dateTo);
        String studentId = actor.accountId();
        LocalDateTime now = now();

        long total = taskMapper.countStudentTasks(studentId, normalize(semesterId),
                normalize(courseId), normalizedStatus, dateFrom, dateTo, now);
        if (total == 0) {
            return PageResult.of(List.of(), 0, query);
        }
        List<StudentAttendanceTaskView> items = taskMapper.selectStudentTasks(studentId,
                        normalize(semesterId), normalize(courseId), normalizedStatus,
                        dateFrom, dateTo, now, query.offset(), query.size())
                .stream()
                .map(row -> toView(row, now))
                .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public StudentAttendanceTaskView detail(String taskId, Actor actor) {
        AttendanceAuthorization.requireStudent(actor);
        String normalized = requireText(taskId, "考勤任务 ID 不能为空");
        AttendanceTaskRow row = taskMapper.selectStudentTask(normalized, actor.accountId());
        if (row == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在或你不在名单中：" + taskId);
        }
        return toView(row, now());
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceCheckInResult checkIn(String taskId, Actor actor) {
        AttendanceAuthorization.requireStudent(actor);
        String normalizedTaskId = requireText(taskId, "考勤任务 ID 不能为空");
        String studentId = actor.accountId();
        LocalDateTime now = now();

        // 先锁任务行：关闭/取消/人工更正与签到在同一把行锁上串行，避免"已关闭还能签到"
        AttendanceTask task = taskMapper.selectByIdForUpdate(normalizedTaskId);
        if (task == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        String effectiveStatus = AttendanceStatus.effectiveTaskStatus(task.getStatus(),
                task.getOpensAt(), task.getClosesAt(), now);
        requireOpen(effectiveStatus);

        AttendanceRecord record = recordMapper.selectByTaskAndStudentForUpdate(normalizedTaskId, studentId);
        if (record == null) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前账号不在该考勤任务的名单中");
        }
        if (AttendanceStatus.LEAVE.equals(record.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "已批准请假，无需签到；如需出勤请联系教师人工更正");
        }
        if (record.getCheckedAt() != null) {
            // 网络重试/重复点击：返回同一记录，不覆盖首次签到时间
            return duplicate(record);
        }

        AttendanceTaskRow row = taskMapper.selectDetail(normalizedTaskId);
        if (row == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        if (leaveSupport.overlap(studentId, AttendanceTimes.startOfSession(row),
                AttendanceTimes.endOfSession(row), actor).isPresent()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "已批准请假，不能通过普通签到改变请假状态");
        }

        String checkInStatus = task.getLateAt() != null && !now.isBefore(task.getLateAt())
                ? AttendanceStatus.LATE
                : AttendanceStatus.PRESENT;
        int updated = recordMapper.updateCheckIn(record.getId(), checkInStatus, now, studentId);
        if (updated != 1) {
            AttendanceRecord latest = recordMapper.selectByTaskAndStudent(normalizedTaskId, studentId);
            if (latest != null && latest.getCheckedAt() != null) {
                return duplicate(latest);
            }
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "签到状态已变化，请刷新后重试");
        }
        return new AttendanceCheckInResult(normalizedTaskId, studentId, checkInStatus, now, false,
                AttendanceStatus.LATE.equals(checkInStatus));
    }

    private void requireOpen(String effectiveStatus) {
        if (AttendanceStatus.TASK_CANCELLED.equals(effectiveStatus)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "考勤任务已取消");
        }
        if (AttendanceStatus.TASK_NOT_STARTED.equals(effectiveStatus)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "签到尚未开始");
        }
        if (AttendanceStatus.TASK_CLOSED.equals(effectiveStatus)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "签到已结束或任务已关闭");
        }
    }

    private AttendanceCheckInResult duplicate(AttendanceRecord record) {
        return new AttendanceCheckInResult(record.getTaskId(), record.getStudentId(),
                record.getStatus(), record.getCheckedAt(), true,
                AttendanceStatus.LATE.equals(record.getStatus()));
    }

    private StudentAttendanceTaskView toView(AttendanceTaskRow row, LocalDateTime now) {
        String taskStatus = AttendanceStatus.effectiveTaskStatus(row.getStatus(),
                row.getOpensAt(), row.getClosesAt(), now);
        boolean canCheckIn = AttendanceStatus.openForCheckIn(taskStatus)
                && AttendanceStatus.ABSENT.equals(row.getMyStatus());
        return new StudentAttendanceTaskView(row.getId(), row.getClassSessionId(),
                row.getTeachingClassId(), row.getClassCode(),
                row.getSemesterId(), row.getSemesterName(),
                row.getCourseId(), row.getCourseCode(), row.getCourseName(),
                row.getTeacherName(), row.getSessionDate(),
                AttendanceTimes.timeOf(row.getStartMinute()), AttendanceTimes.timeOf(row.getEndMinute()),
                row.getStartMinute(), row.getEndMinute(),
                row.getOpensAt(), row.getClosesAt(), row.getLateAt(),
                taskStatus, row.getMyStatus(), row.getMyCheckedAt(), canCheckIn);
    }

    private String normalizeTaskStatus(String taskStatus) {
        String value = normalize(taskStatus);
        if (value != null && !AttendanceStatus.taskStatus(value)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的考勤任务状态：" + taskStatus);
        }
        return value;
    }

    private void requireDateRange(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "开始日期不能晚于结束日期");
        }
    }

    private LocalDateTime now() {
        return clock.now();
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, message);
        }
        return value.trim();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
