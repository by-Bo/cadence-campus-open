package com.campus.modules.leave.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.AuthContext.Scope;
import com.campus.modules.leave.dto.LeaveCreateRequest;
import com.campus.modules.leave.dto.LeaveSummary;
import com.campus.modules.leave.dto.LeaveView;
import com.campus.modules.leave.mapper.LeaveMapper;
import com.campus.modules.leave.model.LeaveActionCode;
import com.campus.modules.leave.model.LeaveActionRow;
import com.campus.modules.leave.model.LeaveAttachmentRow;
import com.campus.modules.leave.model.LeaveRequestRow;
import com.campus.modules.leave.model.LeaveStatus;
import com.campus.modules.notify.service.NotificationOutboxService;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Leave request workflow: submit, overlap guard, counselor approval, withdrawal, return confirmation. */
@Service
public class LeaveService implements LeaveReadService {

    private static final Logger LOG = LoggerFactory.getLogger(LeaveService.class);
    private static final int MAX_DAYS = 30;
    private static final DateTimeFormatter HUMAN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final LeaveMapper mapper;
    private final LeaveIdempotency idempotency;
    private final ObjectProvider<NotificationOutboxService> outbox;

    public LeaveService(LeaveMapper mapper, LeaveIdempotency idempotency,
                        ObjectProvider<NotificationOutboxService> outbox) {
        this.mapper = mapper;
        this.idempotency = idempotency;
        this.outbox = outbox;
    }

    // ---------------------------------------------------------------- student / teacher side

    @Transactional
    public LeaveView create(Actor actor, String idemKey, LeaveCreateRequest request) {
        requireStudentRole(actor);
        if (request == null || request.startsAt() == null || request.endsAt() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请假开始与结束时间不能为空");
        }
        String reason = request.reason() == null ? "" : request.reason().trim();
        if (reason.isEmpty() || reason.length() > 500) {
            throw new BizException(ErrorCode.PARAM_INVALID, "请假事由为 1–500 字");
        }
        if (request.contactPhone() != null && request.contactPhone().length() > 32) {
            throw new BizException(ErrorCode.PARAM_INVALID, "联系方式过长");
        }
        LocalDateTime startsAt = toLocal(request.startsAt());
        LocalDateTime endsAt = toLocal(request.endsAt());
        LocalDateTime now = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        if (!startsAt.isBefore(endsAt)) throw new BizException(ErrorCode.PARAM_INVALID, "结束时间必须晚于开始时间");
        if (startsAt.isBefore(now.minusHours(24))) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能提交 24 小时前已开始的请假");
        }
        if (Duration.between(startsAt, endsAt).toDays() > MAX_DAYS) {
            throw new BizException(ErrorCode.PARAM_INVALID, "单次请假不得超过 " + MAX_DAYS + " 天");
        }

        var token = idempotency.claim(actor.accountId(), "LEAVE_CREATE", idemKey,
                idempotency.hash(String.valueOf(request.startsAt()), String.valueOf(request.endsAt()), reason,
                        String.join(",", request.attachmentIds())));
        if (token.replay()) return view(mapper.selectById(token.existingBizId()), actor, true);

        List<LeaveRequestRow> overlaps = mapper.selectOverlapping(actor.accountId(), startsAt, endsAt, null);
        if (!overlaps.isEmpty()) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该时段已存在有效请假申请",
                    Map.of("leaveIds", overlaps.stream().map(row -> row.id).toList()));
        }

        LeaveRequestRow row = new LeaveRequestRow();
        row.id = Ids.next();
        row.studentId = actor.accountId();
        row.approverId = mapper.selectCounselorForStudent(actor.accountId());
        row.startsAt = startsAt;
        row.endsAt = endsAt;
        row.reason = reason;
        row.status = LeaveStatus.PENDING.name();
        mapper.insertRequest(row, actor.accountId());
        mapper.insertAction(Ids.next(), row.id, actor.accountId(), LeaveActionCode.SUBMIT.name(), null,
                LeaveStatus.PENDING.name(), null);

        if (!request.attachmentIds().isEmpty()) {
            int bound = mapper.bindDraftAttachments(actor.accountId(), row.id, request.attachmentIds());
            if (bound != request.attachmentIds().size()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "附件不存在或不属于当前用户");
            }
        }

        notify(row.approverId, "LEAVE_SUBMITTED", row.id, "新的请假申请",
                "学生 " + row.studentId + " 提交了 " + format(startsAt) + " 至 " + format(endsAt) + " 的请假，请审批。",
                "/p/A19?id=" + row.id);
        LeaveView view = view(mapper.selectById(row.id), actor, true);
        idempotency.complete(token, row.id);
        return view;
    }

    public PageResult<LeaveSummary> ownPage(Actor actor, PageQuery query, String statusCode) {
        requireStudentRole(actor);
        String status = statusCode == null || statusCode.isBlank() ? null : LeaveStatus.parse(statusCode).name();
        long total = mapper.countOwn(actor.accountId(), status);
        List<LeaveSummary> items = mapper.selectOwnPage(actor.accountId(), status, query.offset(), query.size())
                .stream().map(this::summary).toList();
        return PageResult.of(items, total, query);
    }

    public LeaveView ownView(Actor actor, String id) {
        requireStudentRole(actor);
        LeaveRequestRow row = mapper.selectById(id);
        if (row == null || !row.studentId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return view(row, actor, true);
    }

    @Transactional
    public LeaveView withdraw(Actor actor, String id, String idemKey, String reason) {
        requireStudentRole(actor);
        var token = idempotency.claim(actor.accountId(), "LEAVE_WITHDRAW", idemKey, idempotency.hash(id));
        if (token.replay()) return view(mapper.selectById(token.existingBizId()), actor, true);
        LeaveRequestRow row = mapper.selectById(id);
        if (row == null || !row.studentId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!LeaveStatus.PENDING.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "仅待审批的请假可以撤回");
        }
        changeStatus(row, LeaveStatus.WITHDRAWN, actor.accountId(), LeaveActionCode.WITHDRAW, trimReason(reason));
        idempotency.complete(token, row.id);
        return view(mapper.selectById(id), actor, true);
    }

    @Transactional
    public LeaveView requestClose(Actor actor, String id, String idemKey, String reason) {
        requireStudentRole(actor);
        var token = idempotency.claim(actor.accountId(), "LEAVE_CLOSE", idemKey, idempotency.hash(id));
        if (token.replay()) return view(mapper.selectById(token.existingBizId()), actor, true);
        LeaveRequestRow row = mapper.selectById(id);
        if (row == null || !row.studentId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!LeaveStatus.APPROVED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "仅已通过的请假可以销假");
        }
        changeStatus(row, LeaveStatus.CLOSE_PENDING, actor.accountId(), LeaveActionCode.CLOSE_REQUEST, trimReason(reason));
        notify(row.approverId, "LEAVE_CLOSE_REQUESTED", row.id, "学生申请销假",
                "学生申请为 " + format(row.startsAt) + " 至 " + format(row.endsAt) + " 的请假办理销假确认。",
                "/p/A19?id=" + row.id);
        idempotency.complete(token, row.id);
        return view(mapper.selectById(id), actor, true);
    }

    // ---------------------------------------------------------------- counselor / admin side

    public PageResult<LeaveSummary> adminPage(Actor actor, PageQuery query, String statusCode,
                                              String studentId, Long from, Long through, String keyword) {
        List<String> classIds = scopeClassIds(actor);
        String status = statusCode == null || statusCode.isBlank() ? null : LeaveStatus.parse(statusCode).name();
        LocalDateTime fromTime = from == null ? null : toLocal(from);
        LocalDateTime throughTime = through == null ? null : toLocal(through);
        long total = mapper.countAdmin(classIds, blankToNull(studentId), status, fromTime, throughTime, blankToNull(keyword));
        List<LeaveSummary> items = mapper.selectAdminPage(classIds, blankToNull(studentId), status, fromTime,
                        throughTime, blankToNull(keyword), query.offset(), query.size())
                .stream().map(this::summary).toList();
        return PageResult.of(items, total, query);
    }

    public LeaveView adminView(Actor actor, String id) {
        LeaveRequestRow row = mapper.selectById(id);
        if (row == null || !canAccess(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return view(row, actor, false);
    }

    @Transactional
    public LeaveView approve(Actor actor, String id, String idemKey, String reason) {
        return decide(actor, id, idemKey, LeaveStatus.APPROVED, LeaveActionCode.APPROVE, reason, true);
    }

    @Transactional
    public LeaveView reject(Actor actor, String id, String idemKey, String reason) {
        String note = trimReason(reason);
        if (note == null) throw new BizException(ErrorCode.PARAM_INVALID, "驳回请假需要填写原因");
        return decide(actor, id, idemKey, LeaveStatus.REJECTED, LeaveActionCode.REJECT, note, false);
    }

    @Transactional
    public LeaveView confirmClose(Actor actor, String id, String idemKey, String reason) {
        requireApproverRole(actor);
        var token = idempotency.claim(actor.accountId(), "LEAVE_CLOSE_CONFIRM", idemKey, idempotency.hash(id));
        if (token.replay()) return view(mapper.selectById(token.existingBizId()), actor, false);
        LeaveRequestRow row = mapper.selectById(id);
        if (row == null || !canAccess(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!LeaveStatus.CLOSE_PENDING.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "仅待销假确认的请假可以确认销假");
        }
        changeStatus(row, LeaveStatus.CLOSED, actor.accountId(), LeaveActionCode.CLOSE_CONFIRM, trimReason(reason));
        notify(row.studentId, "LEAVE_CLOSED", row.id, "销假已确认",
                "你的请假（" + format(row.startsAt) + " 至 " + format(row.endsAt) + "）已完成销假确认。",
                "/p/M16?id=" + row.id);
        idempotency.complete(token, row.id);
        return view(mapper.selectById(id), actor, false);
    }

    // ---------------------------------------------------------------- scheduled maintenance

    /** Sends one reminder per approved-but-not-returned leave every day and expires stale pending requests. */
    @Transactional
    public int remindOverdue() {
        LocalDateTime now = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        List<LeaveRequestRow> candidates = mapper.selectRemindCandidates(now, now.minusDays(1));
        for (LeaveRequestRow row : candidates) {
            mapper.insertAction(Ids.next(), row.id, null, LeaveActionCode.REMIND.name(), row.status, row.status,
                    "请假已到期，请及时销假");
            notify(row.studentId, "LEAVE_OVERDUE", row.id, "请假已到期",
                    "你的请假已于 " + format(row.endsAt) + " 结束，请及时提交销假。", "/p/M16?id=" + row.id);
        }
        List<LeaveRequestRow> stale = mapper.selectPendingToExpire(now.minusDays(2));
        int expired = 0;
        for (LeaveRequestRow row : stale) {
            int updated = mapper.updateStatusCas(row.id, LeaveStatus.PENDING.name(), LeaveStatus.EXPIRED.name(),
                    row.version, null);
            if (updated > 0) {
                mapper.insertAction(Ids.next(), row.id, null, LeaveActionCode.EXPIRE.name(), LeaveStatus.PENDING.name(),
                        LeaveStatus.EXPIRED.name(), "开始时间已过 48 小时未审批");
                expired++;
            }
        }
        return candidates.size() + expired;
    }

    // ---------------------------------------------------------------- LeaveReadService (consumed by attendance)

    @Override
    public List<ApprovedLeave> approved(String studentId, LocalDateTime from, LocalDateTime until, Actor actor) {
        String role = actor == null ? "" : String.valueOf(actor.role());
        if (!(role.equalsIgnoreCase("teacher") || role.equalsIgnoreCase("counselor")
                || role.equalsIgnoreCase("admin") || role.equalsIgnoreCase("academic")
                || (role.equalsIgnoreCase("student") && actor.accountId().equals(studentId)))) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前身份不能查询请假数据");
        }
        if (studentId == null || from == null || until == null) throw new BizException(ErrorCode.PARAM_INVALID);
        return mapper.selectApproved(studentId, from, until).stream()
                .map(row -> new ApprovedLeave(row.id, row.studentId, row.startsAt, row.endsAt))
                .toList();
    }

    // ---------------------------------------------------------------- helpers

    private LeaveView decide(Actor actor, String id, String idemKey, LeaveStatus target, LeaveActionCode action,
                             String reason, boolean assignApprover) {
        requireApproverRole(actor);
        var token = idempotency.claim(actor.accountId(), "LEAVE_" + action.name(), idemKey, idempotency.hash(id));
        if (token.replay()) return view(mapper.selectById(token.existingBizId()), actor, false);
        LeaveRequestRow row = mapper.selectById(id);
        if (row == null || !canAccess(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!LeaveStatus.PENDING.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该请假已被处理，请刷新后查看最新状态");
        }
        changeStatus(row, target, actor.accountId(), action, trimReason(reason));
        if (assignApprover) mapper.assignApproverIfAbsent(row.id, actor.accountId());
        if (target == LeaveStatus.APPROVED) {
            notify(row.studentId, "LEAVE_APPROVED", row.id, "请假已通过",
                    "你的请假（" + format(row.startsAt) + " 至 " + format(row.endsAt) + "）已通过审批。",
                    "/p/M16?id=" + row.id);
        } else {
            notify(row.studentId, "LEAVE_REJECTED", row.id, "请假被驳回",
                    "你的请假被驳回：" + (reason == null ? "未说明原因" : reason), "/p/M16?id=" + row.id);
        }
        idempotency.complete(token, row.id);
        return view(mapper.selectById(id), actor, false);
    }

    private void changeStatus(LeaveRequestRow row, LeaveStatus target, String actorId, LeaveActionCode action,
                              String reason) {
        int updated = mapper.updateStatusCas(row.id, row.status, target.name(), row.version, actorId);
        if (updated == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "业务状态已变化，请刷新");
        mapper.insertAction(Ids.next(), row.id, actorId, action.name(), row.status, target.name(), reason);
    }

    private LeaveView view(LeaveRequestRow row, Actor actor, boolean ownerSide) {
        List<LeaveActionRow> actions = mapper.selectActions(row.id);
        List<LeaveAttachmentRow> attachments = mapper.selectAttachments("LEAVE", row.id);
        LocalDateTime now = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        boolean overdue = LeaveStatus.APPROVED.name().equals(row.status) && row.endsAt.isBefore(now);
        boolean owner = actor != null && actor.accountId().equals(row.studentId);
        boolean approver = actor != null && isApproverRole(actor) && canAccess(row, actor);
        String status = row.status;
        List<LeaveView.AttachmentView> attachmentViews = attachments.stream()
                .map(item -> new LeaveView.AttachmentView(item.id, item.originalName, item.mimeType,
                        item.sizeBytes == null ? 0L : item.sizeBytes)).toList();
        List<LeaveView.TimelineItem> timeline = actions.stream()
                .map(action -> new LeaveView.TimelineItem(action.actionCode, actionLabel(action.actionCode),
                        action.fromStatus, action.toStatus, action.reason,
                        action.actorName == null ? "系统" : action.actorName, epoch(action.createdAt)))
                .toList();
        return new LeaveView(row.id, row.studentId, row.studentName, row.className, row.approverId, row.approverName,
                epoch(row.startsAt), epoch(row.endsAt), row.reason, status, LeaveStatus.labelOf(status),
                row.version == null ? 0 : row.version, epochNullable(row.createdAt), epochNullable(row.updatedAt),
                overdue,
                owner && LeaveStatus.PENDING.name().equals(status),
                owner && LeaveStatus.APPROVED.name().equals(status),
                approver && !ownerSide && LeaveStatus.PENDING.name().equals(status),
                approver && !ownerSide && LeaveStatus.PENDING.name().equals(status),
                approver && !ownerSide && LeaveStatus.CLOSE_PENDING.name().equals(status),
                attachmentViews, timeline);
    }

    private LeaveSummary summary(LeaveRequestRow row) {
        LocalDateTime now = LocalDateTime.now(CampusConstants.CAMPUS_ZONE);
        boolean overdue = LeaveStatus.APPROVED.name().equals(row.status) && row.endsAt.isBefore(now);
        return new LeaveSummary(row.id, row.studentId, row.studentName, row.className, epoch(row.startsAt),
                epoch(row.endsAt), row.reason, row.status, LeaveStatus.labelOf(row.status), overdue,
                row.attachmentCount == null ? 0 : row.attachmentCount);
    }

    private String actionLabel(String code) {
        for (LeaveActionCode value : LeaveActionCode.values()) if (value.name().equals(code)) return value.label();
        return code;
    }

    private List<String> scopeClassIds(Actor actor) {
        requireApproverRole(actor);
        if (isAdminRole(actor)) return null;
        List<String> classIds = new ArrayList<>();
        List<String> collegeIds = new ArrayList<>();
        for (Scope scope : actor.scopes()) {
            if (scope == null || scope.id() == null) continue;
            String type = scope.type() == null ? "" : scope.type().toUpperCase();
            if ("CLASS".equals(type)) classIds.add(scope.id());
            else if ("COLLEGE".equals(type)) collegeIds.add(scope.id());
        }
        if (!collegeIds.isEmpty()) classIds.addAll(mapper.selectClassIdsUnderParents(collegeIds));
        if (classIds.isEmpty()) throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前身份没有授权班级");
        return classIds;
    }

    private boolean canAccess(LeaveRequestRow row, Actor actor) {
        if (isAdminRole(actor)) return true;
        if (!isApproverRole(actor)) return false;
        List<String> classIds = scopeClassIds(actor);
        return classIds == null || !classIds.isEmpty()
                && mapper.countStudentInClasses(row.studentId, classIds) > 0;
    }

    private void requireStudentRole(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        String role = String.valueOf(actor.role());
        if (!role.equalsIgnoreCase("student") && !role.equalsIgnoreCase("teacher")) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅学生或教师可以提交与查看本人请假");
        }
    }

    private void requireApproverRole(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        if (!isApproverRole(actor)) throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅辅导员或管理员可以处理请假审批");
    }

    private boolean isApproverRole(Actor actor) {
        String role = String.valueOf(actor.role());
        return role.equalsIgnoreCase("counselor") || isAdminRole(actor);
    }

    private boolean isAdminRole(Actor actor) {
        return "admin".equalsIgnoreCase(String.valueOf(actor.role()));
    }

    private void notify(String recipientId, String templateCode, String bizId, String title, String body,
                        String targetPath) {
        if (recipientId == null || recipientId.isBlank()) return;
        NotificationOutboxService service = outbox.getIfAvailable();
        if (service == null) {
            LOG.debug("NotificationOutboxService not installed; leave notification {} skipped", templateCode);
            return;
        }
        service.append(new NotificationOutboxService.Event(Ids.next(), "LEAVE", bizId, recipientId, "IN_APP",
                templateCode, Map.of("title", title, "body", body), targetPath));
    }

    private static LocalDateTime toLocal(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), CampusConstants.CAMPUS_ZONE);
    }

    private static long epoch(LocalDateTime time) {
        return time == null ? 0L : time.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();
    }

    private static Long epochNullable(LocalDateTime time) {
        return time == null ? null : epoch(time);
    }

    private static String format(LocalDateTime time) {
        return time == null ? "" : time.format(HUMAN);
    }

    private static String trimReason(String reason) {
        if (reason == null) return null;
        String value = reason.trim();
        if (value.isEmpty()) return null;
        if (value.length() > 500) throw new BizException(ErrorCode.PARAM_INVALID, "说明不能超过 500 字");
        return value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
