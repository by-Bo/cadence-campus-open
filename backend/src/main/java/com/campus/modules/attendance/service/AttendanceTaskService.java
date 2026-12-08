package com.campus.modules.attendance.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.attendance.dto.AttendancePublishSession;
import com.campus.modules.attendance.dto.AttendanceStatisticsView;
import com.campus.modules.attendance.dto.AttendanceTaskCreateRequest;
import com.campus.modules.attendance.dto.AttendanceTaskDetailView;
import com.campus.modules.attendance.dto.AttendanceTaskView;
import com.campus.modules.attendance.mapper.AttendanceRecordMapper;
import com.campus.modules.attendance.mapper.AttendanceTaskMapper;
import com.campus.modules.attendance.model.AttendanceRecord;
import com.campus.modules.attendance.model.AttendanceStatisticsRow;
import com.campus.modules.attendance.model.AttendanceStatus;
import com.campus.modules.attendance.model.AttendanceTask;
import com.campus.modules.attendance.model.AttendanceTaskRow;
import com.campus.modules.leave.service.LeaveReadService.ApprovedLeave;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A16 教师考勤任务管理：创建、列表、详情、关闭、取消。
 *
 * <p>关键规则：</p>
 * <ul>
 *   <li>任务必须绑定本教学班的真实课次；时间窗口取课次日期，且必须与上课时段有交集；</li>
 *   <li>一个课次只能有一个任务（DB 唯一约束 + 业务预检查）；</li>
 *   <li>创建时按"当前在册名单"生成 att_record 快照，之后的名单变化不回溯历史任务；</li>
 *   <li>创建任务与名单快照在同一事务内完成，任一学生写入失败整单回滚；</li>
 *   <li>状态只持久化 NOT_STARTED / CLOSED / CANCELLED，OPEN 由时间实时推导。</li>
 * </ul>
 */
@Service
public class AttendanceTaskService {

    private static final Logger LOG = LoggerFactory.getLogger(AttendanceTaskService.class);

    /** 未显式指定迟到阈值时，默认签到开始后 10 分钟内算正常出勤。 */
    private static final int DEFAULT_LATE_GRACE_MINUTES = 10;

    private final AttendanceTaskMapper taskMapper;
    private final AttendanceRecordMapper recordMapper;
    private final AttendanceLeaveSupport leaveSupport;
    private final AttendanceClock clock;

    public AttendanceTaskService(AttendanceTaskMapper taskMapper,
                                 AttendanceRecordMapper recordMapper,
                                 AttendanceLeaveSupport leaveSupport,
                                 AttendanceClock clock) {
        this.taskMapper = taskMapper;
        this.recordMapper = recordMapper;
        this.leaveSupport = leaveSupport;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ 创建

    @Transactional(rollbackFor = Exception.class)
    public AttendanceTaskDetailView create(AttendanceTaskCreateRequest request, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        if (request == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请求体不能为空");
        }
        String teachingClassId = requireText(request.teachingClassId(), "教学班不能为空");
        String classSessionId = requireText(request.classSessionId(), "课次不能为空");

        if (taskMapper.countTeachingClass(teachingClassId) == 0) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "教学班不存在：" + teachingClassId);
        }
        AttendanceTaskRow context = taskMapper.selectSessionContext(classSessionId);
        if (context == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "课次不存在：" + classSessionId);
        }
        if (!teachingClassId.equals(context.getTeachingClassId())) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "课次不属于该教学班：session=" + classSessionId + ", class=" + teachingClassId);
        }
        AttendanceAuthorization.requireClassManager(actor, context.getTeacherId());

        if (!context.isSemesterEnabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "学期已停用，不能创建考勤任务：" + context.getSemesterName());
        }
        if (!context.isCourseEnabled()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "课程已停用，不能创建考勤任务：" + context.getCourseCode());
        }
        if (!ScheduleSessionStatus.ACTIVE.equals(context.getSessionStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "课次状态不允许创建考勤：" + context.getSessionStatus());
        }
        if (taskMapper.countBySessionId(classSessionId) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该课次已创建考勤任务，不能重复创建");
        }

        Window window = validateWindow(request, context);

        AttendanceTask task = new AttendanceTask();
        task.setId(Ids.next());
        task.setClassSessionId(classSessionId);
        task.setOpensAt(window.opensAt());
        task.setClosesAt(window.closesAt());
        task.setLateAt(window.lateAt());
        task.setStatus(AttendanceStatus.TASK_NOT_STARTED);
        task.setCreatedBy(AttendanceAuthorization.accountId(actor));
        task.setUpdatedBy(AttendanceAuthorization.accountId(actor));
        try {
            if (taskMapper.insert(task) != 1) {
                throw new BizException(ErrorCode.SYS_INTERNAL, "考勤任务写入失败");
            }
        } catch (DataIntegrityViolationException duplicate) {
            // 并发创建同一课次时由 UNIQUE(class_session_id) 兜底
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该课次已创建考勤任务，不能重复创建");
        }

        createRosterSnapshot(task, context, actor);

        return detail(task.getId(), actor);
    }

    /**
     * 名单快照：为创建任务时教学班的每一名在册学生生成一条 ABSENT 记录；
     * 若成员 5 的请假只读服务可用且存在与课次重叠的批准请假，则直接生成 LEAVE。
     */
    private void createRosterSnapshot(AttendanceTask task, AttendanceTaskRow context, Actor actor) {
        List<String> roster = taskMapper.selectRosterStudentIds(context.getTeachingClassId());
        if (roster.isEmpty()) {
            return;
        }
        LocalDateTime sessionStart = AttendanceTimes.startOfSession(context);
        LocalDateTime sessionEnd = AttendanceTimes.endOfSession(context);
        String actorId = AttendanceAuthorization.accountId(actor);
        List<AttendanceRecord> records = new ArrayList<>(roster.size());
        for (String studentId : roster) {
            Optional<ApprovedLeave> leave = leaveSupport.overlap(studentId, sessionStart, sessionEnd, actor);
            AttendanceRecord record = new AttendanceRecord();
            record.setId(Ids.next());
            record.setTaskId(task.getId());
            record.setStudentId(studentId);
            record.setLeaveId(leave.map(ApprovedLeave::id).orElse(null));
            record.setStatus(leave.isPresent() ? AttendanceStatus.LEAVE : AttendanceStatus.ABSENT);
            record.setSource(AttendanceStatus.SOURCE_SYSTEM);
            record.setCreatedBy(actorId);
            record.setUpdatedBy(actorId);
            records.add(record);
        }
        int inserted = recordMapper.insertBatch(records);
        if (inserted != records.size()) {
            throw new BizException(ErrorCode.SYS_INTERNAL,
                    "考勤名单写入不完整：" + inserted + "/" + records.size());
        }
    }

    // ------------------------------------------------------------------ 查询

    @Transactional(readOnly = true)
    public List<AttendancePublishSession> publishableSessions(LocalDate from, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        LocalDateTime now = now();
        LocalDate today = now.toLocalDate();
        LocalDate start = from == null || from.isBefore(today) ? today : from;
        String teacherId = AttendanceAuthorization.isTeacher(actor) ? actor.accountId() : null;
        return taskMapper.selectPublishableSessions(start, start.plusDays(6), today,
                now.getHour() * 60 + now.getMinute(), teacherId);
    }

    @Transactional(readOnly = true)
    public PageResult<AttendanceTaskView> page(String semesterId, String teachingClassId,
                                               String taskStatus, LocalDate dateFrom, LocalDate dateTo,
                                               PageQuery query, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        String normalizedStatus = normalizeTaskStatus(taskStatus);
        requireDateRange(dateFrom, dateTo);
        String ownerTeacherId = AttendanceAuthorization.isTeacher(actor) ? actor.accountId() : null;
        LocalDateTime now = now();

        long total = taskMapper.countPage(normalize(semesterId), normalize(teachingClassId),
                normalizedStatus, dateFrom, dateTo, ownerTeacherId, now);
        if (total == 0) {
            return PageResult.of(List.of(), 0, query);
        }
        List<AttendanceTaskView> items = taskMapper.selectPage(normalize(semesterId),
                        normalize(teachingClassId), normalizedStatus, dateFrom, dateTo,
                        ownerTeacherId, now, query.offset(), query.size())
                .stream()
                .map(row -> toView(row, now))
                .toList();
        return PageResult.of(items, total, query);
    }

    @Transactional(readOnly = true)
    public AttendanceTaskDetailView detail(String taskId, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        AttendanceTaskRow row = requireTaskRow(taskId);
        AttendanceAuthorization.requireClassManager(actor, row.getTeacherId());
        LocalDateTime now = now();
        return new AttendanceTaskDetailView(toView(row, now), statistics(taskId));
    }

    /** 统计全部来自 att_record 聚合，不在内存里拼假数据。 */
    private AttendanceStatisticsView statistics(String taskId) {
        AttendanceStatisticsRow row = recordMapper.selectStatistics(taskId);
        int total = row == null ? 0 : row.getTotalStudents();
        int present = row == null ? 0 : row.getPresentCount();
        int late = row == null ? 0 : row.getLateCount();
        int absent = row == null ? 0 : row.getAbsentCount();
        int leave = row == null ? 0 : row.getLeaveCount();
        int checked = present + late;
        int denominator = total - leave;
        Double rate = denominator <= 0 ? null : Math.round(checked * 10000.0 / denominator) / 10000.0;
        return new AttendanceStatisticsView(total, present, late, absent, leave, checked, rate);
    }

    // ------------------------------------------------------------------ 关闭 / 取消

    @Transactional(rollbackFor = Exception.class)
    public AttendanceTaskDetailView close(String taskId, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        AttendanceTask task = lockTask(taskId);
        AttendanceTaskRow row = requireTaskRow(taskId);
        AttendanceAuthorization.requireClassManager(actor, row.getTeacherId());

        if (AttendanceStatus.TASK_CANCELLED.equals(task.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已取消的考勤任务不能关闭");
        }
        if (AttendanceStatus.TASK_CLOSED.equals(task.getStatus())) {
            // 重复关闭按幂等处理：返回当前详情，不重复写审计/请假
            return new AttendanceTaskDetailView(toView(row, now()), statistics(taskId));
        }
        String actorId = AttendanceAuthorization.accountId(actor);
        int updated = taskMapper.updateToClosed(taskId, actorId);
        if (updated != 1) {
            AttendanceTask latest = taskMapper.selectById(taskId);
            if (latest != null && AttendanceStatus.TASK_CLOSED.equals(latest.getStatus())) {
                AttendanceTaskRow latestRow = taskMapper.selectDetail(taskId);
                return new AttendanceTaskDetailView(toView(latestRow, now()), statistics(taskId));
            }
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "任务状态已变化，请刷新后重试");
        }
        syncApprovedLeaves(taskId, row, actor);
        return detail(taskId, actor);
    }

    /**
     * 关闭任务时把仍然 ABSENT（从未签到）且存在批准请假的学生同步为 LEAVE。
     * 这样"请假审批晚于任务创建"也能在关闭时生效；已签到记录不覆盖。
     */
    private void syncApprovedLeaves(String taskId, AttendanceTaskRow row, Actor actor) {
        if (!leaveSupport.available()) {
            return;
        }
        LocalDateTime sessionStart = AttendanceTimes.startOfSession(row);
        LocalDateTime sessionEnd = AttendanceTimes.endOfSession(row);
        String actorId = AttendanceAuthorization.accountId(actor);
        for (AttendanceRecord record : recordMapper.selectByTaskId(taskId)) {
            if (!AttendanceStatus.ABSENT.equals(record.getStatus())) {
                continue;
            }
            leaveSupport.overlap(record.getStudentId(), sessionStart, sessionEnd, actor)
                    .ifPresent(leave -> recordMapper.updateToLeave(record.getId(), leave.id(), actorId));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceTaskDetailView cancel(String taskId, String reason, Actor actor) {
        AttendanceAuthorization.requireStaff(actor);
        AttendanceTask task = lockTask(taskId);
        AttendanceTaskRow row = requireTaskRow(taskId);
        AttendanceAuthorization.requireClassManager(actor, row.getTeacherId());

        if (AttendanceStatus.TASK_CANCELLED.equals(task.getStatus())) {
            return new AttendanceTaskDetailView(toView(row, now()), statistics(taskId));
        }
        if (AttendanceStatus.TASK_CLOSED.equals(task.getStatus())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已关闭的考勤任务不能取消");
        }
        if (!now().isBefore(task.getOpensAt())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "签到已经开始，不能取消；如需停止签到请关闭任务");
        }
        if (recordMapper.countChecked(taskId) > 0) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "任务已有签到记录，不能取消；请保留记录并关闭任务");
        }
        String normalizedReason = normalize(reason);
        if (normalizedReason != null && normalizedReason.length() > 500) {
            throw new BizException(ErrorCode.PARAM_INVALID, "取消原因不能超过 500 字");
        }
        int updated = taskMapper.updateToCancelled(taskId, normalizedReason,
                AttendanceAuthorization.accountId(actor));
        if (updated != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "任务状态已变化，请刷新后重试");
        }
        LOG.info("考勤任务已取消：task={}, operator={}", taskId, AttendanceAuthorization.accountId(actor));
        return detail(taskId, actor);
    }

    // ------------------------------------------------------------------ 内部

    private Window validateWindow(AttendanceTaskCreateRequest request, AttendanceTaskRow context) {
        LocalDateTime opensAt = request.opensAt();
        LocalDateTime closesAt = request.closesAt();
        if (opensAt == null || closesAt == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "签到开始与结束时间不能为空");
        }
        if (!opensAt.isBefore(closesAt)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "签到开始时间必须早于结束时间");
        }
        LocalDate sessionDate = context.getSessionDate();
        if (!sessionDate.equals(opensAt.toLocalDate()) || !sessionDate.equals(closesAt.toLocalDate())) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "签到时间必须与课次日期同一天：" + sessionDate);
        }
        LocalDateTime sessionStart = AttendanceTimes.startOfSession(context);
        LocalDateTime sessionEnd = AttendanceTimes.endOfSession(context);
        if (!AttendanceTimes.overlaps(opensAt, closesAt, sessionStart, sessionEnd)) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "签到时间与课次上课时间不重叠：" + sessionStart + "–" + sessionEnd);
        }
        LocalDateTime lateAt = request.lateAt();
        if (lateAt == null) {
            lateAt = opensAt.plusMinutes(DEFAULT_LATE_GRACE_MINUTES);
            if (lateAt.isAfter(closesAt)) {
                lateAt = closesAt;
            }
        }
        if (lateAt.isBefore(opensAt) || lateAt.isAfter(closesAt)) {
            throw new BizException(ErrorCode.PARAM_INVALID,
                    "迟到阈值必须位于签到开始与结束时间之间");
        }
        return new Window(opensAt, closesAt, lateAt);
    }

    private AttendanceTask lockTask(String taskId) {
        String normalized = requireText(taskId, "考勤任务 ID 不能为空");
        AttendanceTask task = taskMapper.selectByIdForUpdate(normalized);
        if (task == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        return task;
    }

    private AttendanceTaskRow requireTaskRow(String taskId) {
        String normalized = requireText(taskId, "考勤任务 ID 不能为空");
        AttendanceTaskRow row = taskMapper.selectDetail(normalized);
        if (row == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "考勤任务不存在：" + taskId);
        }
        return row;
    }

    private AttendanceTaskView toView(AttendanceTaskRow row, LocalDateTime now) {
        String status = AttendanceStatus.effectiveTaskStatus(row.getStatus(),
                row.getOpensAt(), row.getClosesAt(), now);
        return new AttendanceTaskView(row.getId(), row.getClassSessionId(),
                row.getTeachingClassId(), row.getClassCode(),
                row.getSemesterId(), row.getSemesterName(),
                row.getCourseId(), row.getCourseCode(), row.getCourseName(),
                row.getTeacherId(), row.getTeacherName(),
                row.getSessionDate(),
                AttendanceTimes.timeOf(row.getStartMinute()), AttendanceTimes.timeOf(row.getEndMinute()),
                row.getStartMinute(), row.getEndMinute(),
                row.getOpensAt(), row.getClosesAt(), row.getLateAt(),
                status, row.getCancelReason(), row.getCreatedAt(), row.getUpdatedAt());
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

    private record Window(LocalDateTime opensAt, LocalDateTime closesAt, LocalDateTime lateAt) {
    }

    /** academic 模块产出的课次状态；只有 ACTIVE 的课次允许创建考勤。 */
    private static final class ScheduleSessionStatus {
        private static final String ACTIVE = "ACTIVE";

        private ScheduleSessionStatus() {
        }
    }
}
