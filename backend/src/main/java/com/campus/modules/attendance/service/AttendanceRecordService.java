package com.campus.modules.attendance.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendanceCorrectionRequest;
import com.campus.modules.attendance.dto.AttendanceCorrectionView;
import com.campus.modules.attendance.dto.AttendanceRecordView;
import com.campus.modules.attendance.mapper.AttendanceCorrectionMapper;
import com.campus.modules.attendance.mapper.AttendanceRecordMapper;
import com.campus.modules.attendance.mapper.AttendanceTaskMapper;
import com.campus.modules.attendance.model.AttendanceCorrection;
import com.campus.modules.attendance.model.AttendanceCorrectionRow;
import com.campus.modules.attendance.model.AttendanceRecord;
import com.campus.modules.attendance.model.AttendanceRecordRow;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.model.AttendanceTask;
import com.campus.modules.attendance.model.AttendanceTaskRow;
import com.campus.modules.leave.service.LeaveReadService.ApprovedLeave;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A17 教师考勤记录管理：记录查询、人工更正、更正历史。
 *
 * <p>人工更正必须留痕：att_record 保存当前值与最近一次原因，att_correction 追加
 * 原状态/新状态/原新签到时间/原因/操作人。更正与审计在同一事务内提交。</p>
 *
 * <p>LEAVE 不是可以随便选的"备注状态"：只有成员 5 的已批准请假与课次时间重叠时，
 * 才允许更正为 LEAVE，并把 leave_id 关联到真实请假记录。</p>
 */
@Service
public class AttendanceRecordService {

    private final AttendanceTaskMapper taskMapper;
    private final AttendanceRecordMapper recordMapper;
    private final AttendanceCorrectionMapper correctionMapper;
    private final AttendanceLeaveSupport leaveSupport;
    private final AttendanceClock clock;

    public AttendanceRecordService(AttendanceTaskMapper taskMapper,
                                   AttendanceRecordMapper recordMapper,
                                   AttendanceCorrectionMapper correctionMapper,
                                   AttendanceLeaveSupport leaveSupport,
                                   AttendanceClock clock) {
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
        this.correctionMapper = correctionMapper;
        this.leaveSupport = leaveSupport;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ 查询

    @Transactional(readOnly = true)
    public PageResult<AttendanceRecordView> page(String taskId, String teachingClassId,
                                                 String studentNo, String studentName,
                                                 String attendanceStatus, LocalDate dateFrom,
                                                 LocalDate dateTo, PageQuery query, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        String status = normalizeRecordStatus(attendanceStatus);
        requireDateRange(dateFrom, dateTo);
        String ownerTeacherId = AttendanceAuthorization.isTeacher(actor) ? actor.accountId() : null;

        long total = recordMapper.countPage(normalize(taskId), normalize(teachingClassId),
                normalize(studentNo), normalize(studentName), status, dateFrom, dateTo, ownerTeacherId);
        if (total == 0) {
            return PageResult.of(List.of(), 0, query);
        }
        List<AttendanceRecordView> items = recordMapper.selectPage(normalize(taskId),
                        normalize(teachingClassId), normalize(studentNo), normalize(studentName),
                        status, dateFrom, dateTo, ownerTeacherId, query.offset(), query.size())
                .stream()
                .map(this::toView)
                .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public List<AttendanceCorrectionView> corrections(String taskId, String studentId, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        AttendanceTaskRow task = requireTask(taskId);
        AttendanceAuthorization.requireClassManager(actor, task.getTeacherId());
        return correctionMapper.selectByTaskAndStudent(task.getId(), requireText(studentId, "学生 ID 不能为空"))
                .stream()
                .map(this::toView)
                .toList();
    }

    // ------------------------------------------------------------------ 人工更正

    @Transactional(rollbackFor = Exception.class)
    public AttendanceRecordView correct(String taskId, String studentId,
                                        AttendanceCorrectionRequest request, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        String normalizedTaskId = requireText(taskId, "考勤任务 ID 不能为空");
        String normalizedStudentId = requireText(studentId, "学生 ID 不能为空");
        String newStatus = requireText(request.status(), "考勤状态不能为空").toUpperCase();
        if (!AttendanceStatus.recordStatus(newStatus)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的考勤状态：" + request.status());
        }
        String reason = requireText(request.reason(), "更正原因不能为空");
        if (reason.length() > 500) {
            throw new BizException(ErrorCode.PARAM_INVALID, "更正原因不能超过 500 字");
        }

        // 与签到/关闭/取消使用同一把任务行锁，保证状态迁移串行
        AttendanceTask task = taskMapper.selectByIdForUpdate(normalizedTaskId);
        if (task == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        AttendanceTaskRow taskRow = taskMapper.selectDetail(normalizedTaskId);
        if (taskRow == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        AttendanceAuthorization.requireClassManager(actor, taskRow.getTeacherId());
        if (AttendanceStatus.TASK_CANCELLED.equals(task.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已取消的考勤任务不能更正记录");
        }

        AttendanceRecord record = recordMapper.selectByTaskAndStudentForUpdate(normalizedTaskId,
                normalizedStudentId);
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND,
                    "该学生不在本次考勤任务名单中：" + normalizedStudentId);
        }

        LocalDateTime now = clock.now();
        LocalDateTime checkedAt = null;
        String leaveId = null;
        if (AttendanceStatus.checkedStatus(newStatus)) {
            checkedAt = request.checkedAt() == null ? now : request.checkedAt();
            if (checkedAt.isAfter(now)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "签到时间不能晚于当前时间");
            }
        } else if (AttendanceStatus.LEAVE.equals(newStatus)) {
            ApprovedLeave leave = leaveSupport.requireOverlap(normalizedStudentId,
                    AttendanceTimes.startOfSession(taskRow),
                    AttendanceTimes.endOfSession(taskRow), actor);
            leaveId = leave.id();
        }

        if (newStatus.equals(record.getStatus()) && Objects.equals(checkedAt, record.getCheckedAt())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "考勤状态未发生变化，无需更正");
        }

        AttendanceRecord update = new AttendanceRecord();
        update.setId(record.getId());
        update.setStatus(newStatus);
        update.setCheckedAt(checkedAt);
        update.setLeaveId(leaveId);
        update.setSource(AttendanceStatus.SOURCE_TEACHER);
        update.setCorrectionReason(reason);
        update.setUpdatedBy(AttendanceAuthorization.accountId(actor));
        if (recordMapper.updateByCorrection(update) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "考勤记录更正失败");
        }

        AttendanceCorrection correction = new AttendanceCorrection();
        correction.setId(Ids.next());
        correction.setRecordId(record.getId());
        correction.setTaskId(normalizedTaskId);
        correction.setStudentId(normalizedStudentId);
        correction.setOldStatus(record.getStatus());
        correction.setNewStatus(newStatus);
        correction.setOldCheckedAt(record.getCheckedAt());
        correction.setNewCheckedAt(checkedAt);
        correction.setReason(reason);
        correction.setOperatorId(AttendanceAuthorization.accountId(actor));
        correction.setCreatedBy(AttendanceAuthorization.accountId(actor));
        if (correctionMapper.insert(correction) != 1) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "考勤更正审计写入失败");
        }

        AttendanceRecordRow updated = recordMapper.selectViewById(normalizedTaskId, normalizedStudentId);
        if (updated == null) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "考勤更正后读取失败");
        }
        return toView(updated);
    }

    // ------------------------------------------------------------------ 转换

    private AttendanceTaskRow requireTask(String taskId) {
        String normalized = requireText(taskId, "考勤任务 ID 不能为空");
        AttendanceTaskRow row = taskMapper.selectDetail(normalized);
        if (row == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        return row;
    }

    private AttendanceRecordView toView(AttendanceRecordRow row) {
        return new AttendanceRecordView(row.getId(), row.getTaskId(), row.getStudentId(),
                row.getStudentNo(), row.getStudentName(), row.getStatus(), row.getCheckedAt(),
                row.getSource(), row.getRemark(), row.getTaskDate(),
                AttendanceTimes.timeOf(row.getStartMinute()), AttendanceTimes.timeOf(row.getEndMinute()),
                row.getTeachingClassId(), row.getClassCode(), row.getCourseName());
    }

    private AttendanceCorrectionView toView(AttendanceCorrectionRow row) {
        return new AttendanceCorrectionView(row.getId(), row.getRecordId(), row.getOldStatus(),
                row.getNewStatus(), row.getOldCheckedAt(), row.getNewCheckedAt(), row.getReason(),
                row.getOperatorId(), row.getOperatorName(), row.getCreatedAt());
    }

    private String normalizeRecordStatus(String status) {
        String value = normalize(status);
        if (value == null) {
            return null;
        }
        String upper = value.toUpperCase();
        if (!AttendanceStatus.recordStatus(upper)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "未知的考勤状态：" + status);
        }
        return upper;
    }

    private void requireDateRange(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "开始日期不能晚于结束日期");
        }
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
