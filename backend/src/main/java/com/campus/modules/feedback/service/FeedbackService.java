package com.campus.modules.feedback.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.feedback.dto.FeedbackAssignRequest;
import com.campus.modules.feedback.dto.FeedbackCreateRequest;
import com.campus.modules.feedback.dto.FeedbackRateRequest;
import com.campus.modules.feedback.dto.FeedbackReplyRequest;
import com.campus.modules.feedback.dto.FeedbackSummary;
import com.campus.modules.feedback.dto.FeedbackView;
import com.campus.modules.feedback.mapper.FeedbackMapper;
import com.campus.modules.feedback.model.FbActionRow;
import com.campus.modules.feedback.model.FbIdemRow;
import com.campus.modules.feedback.model.FbTicketRow;
import com.campus.modules.feedback.model.FeedbackCategory;
import com.campus.modules.feedback.model.FeedbackStatus;
import com.campus.modules.notify.service.NotificationOutboxService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Feedback loop: submit → cross-department dispatch → notes / reply → rating → close. */
@Service
public class FeedbackService {

    private static final Logger LOG = LoggerFactory.getLogger(FeedbackService.class);
    private static final String SUBMIT = "SUBMIT";
    private static final String ASSIGN = "ASSIGN";
    private static final String NOTE = "NOTE";
    private static final String REPLY = "REPLY";
    private static final String RATE = "RATE";
    private static final String CLOSE = "CLOSE";

    private final FeedbackMapper mapper;
    private final ObjectProvider<NotificationOutboxService> outbox;

    public FeedbackService(FeedbackMapper mapper, ObjectProvider<NotificationOutboxService> outbox) {
        this.mapper = mapper;
        this.outbox = outbox;
    }

    // ---------------------------------------------------------------- student side

    @Transactional
    public FeedbackView submit(Actor actor, String idemKey, FeedbackCreateRequest request) {
        requireSubmitter(actor);
        if (request == null) throw new BizException(ErrorCode.PARAM_INVALID, "反馈内容不能为空");
        String description = request.description() == null ? "" : request.description().trim();
        if (description.isEmpty() || description.length() > 2000) {
            throw new BizException(ErrorCode.PARAM_INVALID, "反馈描述为 1–2000 字");
        }
        FeedbackCategory category = FeedbackCategory.parse(request.categoryCode());
        var token = claim(actor.accountId(), "FEEDBACK_CREATE", idemKey,
                hash(category.name() + "|" + description + "|" + String.join(",", request.attachmentIds())));
        if (token.replayedId != null) return ownView(actor, token.replayedId);

        String id = Ids.next();
        mapper.insertTicket(id, actor.accountId(), null, category.name(), description, actor.accountId());
        mapper.insertAction(Ids.next(), id, actor.accountId(), SUBMIT, null, FeedbackStatus.SUBMITTED.name(), null);
        if (!request.attachmentIds().isEmpty()) {
            int bound = mapper.bindDraftAttachments(actor.accountId(), id, request.attachmentIds());
            if (bound != request.attachmentIds().size()) {
                throw new BizException(ErrorCode.PARAM_INVALID, "附件不存在或不属于当前用户");
            }
        }
        String departmentAccount = mapper.selectFirstEnabledByRole(category.departmentRole());
        notify(departmentAccount, "FEEDBACK_SUBMITTED", id, "新的意见反馈",
                category.label() + "：收到一条新的学生反馈，请及时分派处理。", "/p/A33?id=" + id);
        complete(token, id);
        return ownView(actor, id);
    }

    public PageResult<FeedbackSummary> ownPage(Actor actor, PageQuery query, String statusCode) {
        requireSubmitter(actor);
        String status = statusCode == null || statusCode.isBlank() ? null : FeedbackStatus.parse(statusCode).name();
        long total = mapper.countOwn(actor.accountId(), status);
        List<FeedbackSummary> items = mapper.selectOwnPage(actor.accountId(), status, query.offset(), query.size())
                .stream().map(this::summary).toList();
        return PageResult.of(items, total, query);
    }

    public FeedbackView ownView(Actor actor, String id) {
        requireSubmitter(actor);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !row.submitterId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return view(row, actor, true);
    }

    @Transactional
    public FeedbackView addNote(Actor actor, String id, String note) {
        requireSubmitter(actor);
        String text = requiredNote(note);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !row.submitterId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (FeedbackStatus.CLOSED.name().equals(row.status) || FeedbackStatus.RATED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已评价或已关闭的反馈不能再补充说明");
        }
        move(row, FeedbackStatus.PROCESSING, actor.accountId(), NOTE, text);
        notify(row.assigneeId, "FEEDBACK_NOTE_ADDED", row.id, "学生补充了反馈说明", text, "/p/A33?id=" + id);
        return view(mapper.selectById(id), actor, true);
    }

    @Transactional
    public FeedbackView rate(Actor actor, String id, FeedbackRateRequest request) {
        requireSubmitter(actor);
        if (request == null || request.score() == null || request.score() < 1 || request.score() > 5) {
            throw new BizException(ErrorCode.PARAM_INVALID, "评价分数为 1–5");
        }
        String comment = optionalText(request.comment(), 500, "评价说明不能超过 500 字");
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !row.submitterId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!FeedbackStatus.REPLIED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "仅已回复的反馈可以评价");
        }
        int updated = mapper.rateTicket(row.id, row.status, FeedbackStatus.RATED.name(), row.version,
                request.score(), comment, actor.accountId());
        if (updated == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "业务状态已变化，请刷新");
        mapper.insertAction(Ids.next(), row.id, actor.accountId(), RATE, row.status,
                FeedbackStatus.RATED.name(), "评分 " + request.score() + (comment == null ? "" : "：" + comment));
        return view(mapper.selectById(id), actor, true);
    }

    @Transactional
    public FeedbackView studentClose(Actor actor, String id) {
        requireSubmitter(actor);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !row.submitterId.equals(actor.accountId())) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (!FeedbackStatus.REPLIED.name().equals(row.status) && !FeedbackStatus.RATED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已回复或已评价的反馈可以关闭");
        }
        close(row, actor.accountId());
        return view(mapper.selectById(id), actor, true);
    }

    // ---------------------------------------------------------------- handler side (A33)

    public PageResult<FeedbackSummary> adminPage(Actor actor, PageQuery query, String statusCode, String keyword) {
        List<String> categories = categoryScope(actor);
        String assigneeFilter = categories == null && !isAdmin(actor) ? actor.accountId() : null;
        String status = statusCode == null || statusCode.isBlank() ? null : FeedbackStatus.parse(statusCode).name();
        long total = mapper.countAdmin(categories, assigneeFilter, status, blankToNull(keyword));
        List<FeedbackSummary> items = mapper.selectAdminPage(categories, assigneeFilter, status, blankToNull(keyword),
                        query.offset(), query.size())
                .stream().map(this::summary).toList();
        return PageResult.of(items, total, query);
    }

    public FeedbackView adminView(Actor actor, String id) {
        requireHandler(actor);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !canHandle(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        return view(row, actor, false);
    }

    @Transactional
    public FeedbackView assign(Actor actor, String id, FeedbackAssignRequest request) {
        requireHandler(actor);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !canHandle(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (FeedbackStatus.CLOSED.name().equals(row.status) || FeedbackStatus.RATED.name().equals(row.status)
                || FeedbackStatus.REPLIED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "当前状态不能重新分派");
        }
        String assigneeId = request == null ? null : blankToNull(request.assigneeId());
        if (assigneeId != null) {
            if (mapper.countEnabledAccount(assigneeId) == 0) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "处理人不存在或已停用");
        } else {
            assigneeId = mapper.selectFirstEnabledByRole(FeedbackCategory.departmentOf(row.categoryCode));
            if (assigneeId == null) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "目标部门暂无可用处理人");
        }
        int updated = mapper.assignTicket(row.id, row.status, FeedbackStatus.ASSIGNED.name(), row.version,
                assigneeId, actor.accountId());
        if (updated == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "业务状态已变化，请刷新");
        String note = request == null ? null : optionalText(request.note(), 500, "分派说明不能超过 500 字");
        mapper.insertAction(Ids.next(), row.id, actor.accountId(), ASSIGN, row.status,
                FeedbackStatus.ASSIGNED.name(), note);
        notify(assigneeId, "FEEDBACK_ASSIGNED", row.id, "有一条意见反馈分派给你",
                "分类：" + FeedbackCategory.labelOf(row.categoryCode) + "，请及时处理并回复。", "/p/A33?id=" + id);
        return view(mapper.selectById(id), actor, false);
    }

    @Transactional
    public FeedbackView reply(Actor actor, String id, FeedbackReplyRequest request) {
        requireHandler(actor);
        String content = requiredNote(request == null ? null : request.content());
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !canHandle(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (FeedbackStatus.CLOSED.name().equals(row.status) || FeedbackStatus.RATED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已评价或已关闭的反馈不能再回复");
        }
        if (row.assigneeId == null) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "请先分派处理人");
        if (!row.assigneeId.equals(actor.accountId()) && !isAdmin(actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅当前处理人可以回复");
        }
        move(row, FeedbackStatus.REPLIED, actor.accountId(), REPLY, content);
        notify(row.submitterId, "FEEDBACK_REPLIED", row.id, "你的意见反馈已回复", content, "/p/M34?id=" + id);
        return view(mapper.selectById(id), actor, false);
    }

    @Transactional
    public FeedbackView addHandlerNote(Actor actor, String id, String note) {
        requireHandler(actor);
        String text = requiredNote(note);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !canHandle(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (FeedbackStatus.CLOSED.name().equals(row.status)) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "已关闭的反馈不能再追加说明");
        }
        if (row.assigneeId == null) {
            String assigneeId = mapper.selectFirstEnabledByRole(FeedbackCategory.departmentOf(row.categoryCode));
            if (assigneeId != null) mapper.assignTicket(row.id, row.status, row.status, row.version,
                    assigneeId, actor.accountId());
        }
        move(row, FeedbackStatus.PROCESSING, actor.accountId(), NOTE, text);
        return view(mapper.selectById(id), actor, false);
    }

    @Transactional
    public FeedbackView adminClose(Actor actor, String id) {
        requireHandler(actor);
        FbTicketRow row = mapper.selectById(id);
        if (row == null || !canHandle(row, actor)) throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        if (FeedbackStatus.CLOSED.name().equals(row.status)) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "反馈已关闭");
        close(row, actor.accountId());
        notify(row.submitterId, "FEEDBACK_CLOSED", row.id, "你的意见反馈已办结", "感谢你的反馈。", "/p/M34?id=" + id);
        return view(mapper.selectById(id), actor, false);
    }

    // ---------------------------------------------------------------- helpers

    private void move(FbTicketRow row, FeedbackStatus target, String actorId, String action, String note) {
        int updated = mapper.updateStatusCas(row.id, row.status, target.name(), row.version, actorId);
        if (updated == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "业务状态已变化，请刷新");
        mapper.insertAction(Ids.next(), row.id, actorId, action, row.status, target.name(), note);
    }

    private void close(FbTicketRow row, String actorId) {
        int updated = mapper.closeTicket(row.id, row.status, FeedbackStatus.CLOSED.name(), row.version, actorId);
        if (updated == 0) throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "业务状态已变化，请刷新");
        mapper.insertAction(Ids.next(), row.id, actorId, CLOSE, row.status, FeedbackStatus.CLOSED.name(), null);
    }

    private FeedbackView view(FbTicketRow row, Actor actor, boolean ownerSide) {
        List<FbActionRow> actions = mapper.selectActions(row.id);
        List<String> allowed = new ArrayList<>();
        boolean owner = actor.accountId().equals(row.submitterId);
        boolean handler = !ownerSide && canHandle(row, actor);
        String status = row.status;
        if (owner) {
            if (FeedbackStatus.SUBMITTED.name().equals(status) || FeedbackStatus.ASSIGNED.name().equals(status)
                    || FeedbackStatus.PROCESSING.name().equals(status) || FeedbackStatus.REPLIED.name().equals(status)) {
                allowed.add("NOTE");
            }
            if (FeedbackStatus.REPLIED.name().equals(status)) allowed.add("RATE");
            if (FeedbackStatus.REPLIED.name().equals(status) || FeedbackStatus.RATED.name().equals(status)) allowed.add("CLOSE");
        }
        if (handler) {
            if (!FeedbackStatus.CLOSED.name().equals(status)) allowed.add("CLOSE");
            if (!FeedbackStatus.CLOSED.name().equals(status) && !FeedbackStatus.RATED.name().equals(status)
                    && !FeedbackStatus.REPLIED.name().equals(status)) {
                allowed.add("ASSIGN");
                allowed.add("NOTE");
            }
            if (!FeedbackStatus.CLOSED.name().equals(status) && !FeedbackStatus.RATED.name().equals(status)
                    && row.assigneeId != null) {
                allowed.add("REPLY");
            }
        }
        boolean overdue = !FeedbackStatus.CLOSED.name().equals(status) && !FeedbackStatus.RATED.name().equals(status)
                && row.createdAt != null
                && Duration.between(row.createdAt, LocalDateTime.now(CampusConstants.CAMPUS_ZONE)).toHours() > 48;
        List<FeedbackView.TimelineItem> timeline = actions.stream()
                .map(item -> new FeedbackView.TimelineItem(item.actionCode, actionLabel(item.actionCode),
                        item.fromStatus, item.toStatus, item.note,
                        item.actorName == null ? "系统" : item.actorName, epoch(item.createdAt)))
                .toList();
        return new FeedbackView(row.id, row.submitterId, row.submitterName, row.categoryCode,
                FeedbackCategory.labelOf(row.categoryCode), row.description, status, FeedbackStatus.labelOf(status),
                row.version == null ? 0 : row.version, row.assigneeId, row.assigneeName,
                FeedbackCategory.departmentOf(row.categoryCode), row.rating, row.ratingComment,
                epochNullable(row.ratedAt), epochNullable(row.closedAt), overdue, allowed, timeline);
    }

    private FeedbackSummary summary(FbTicketRow row) {
        return new FeedbackSummary(row.id, row.submitterId, row.submitterName, row.categoryCode,
                FeedbackCategory.labelOf(row.categoryCode), row.description, row.status,
                FeedbackStatus.labelOf(row.status), row.assigneeName, row.rating,
                epochNullable(row.createdAt), epochNullable(row.updatedAt));
    }

    private String actionLabel(String code) {
        switch (code) {
            case SUBMIT: return "提交反馈";
            case ASSIGN: return "分派";
            case NOTE: return "追加说明";
            case REPLY: return "回复";
            case RATE: return "评价";
            case CLOSE: return "关闭";
            default: return code;
        }
    }

    private List<String> categoryScope(Actor actor) {
        requireHandler(actor);
        if (isAdmin(actor)) return null;
        String role = String.valueOf(actor.role()).toLowerCase();
        return switch (role) {
            case "logistics" -> List.of(FeedbackCategory.DORM.name(), FeedbackCategory.REPAIR.name(),
                    FeedbackCategory.CANTEEN.name());
            case "academic" -> List.of(FeedbackCategory.TEACHING.name());
            case "operator" -> List.of(FeedbackCategory.SERVICE.name());
            default -> null;
        };
    }

    private boolean canHandle(FbTicketRow row, Actor actor) {
        if (isAdmin(actor)) return true;
        if (row.assigneeId != null && row.assigneeId.equals(actor.accountId())) return true;
        List<String> categories = categoryScopeQuiet(actor);
        return categories != null && categories.contains(row.categoryCode);
    }

    private List<String> categoryScopeQuiet(Actor actor) {
        String role = String.valueOf(actor.role()).toLowerCase();
        return switch (role) {
            case "logistics" -> List.of(FeedbackCategory.DORM.name(), FeedbackCategory.REPAIR.name(),
                    FeedbackCategory.CANTEEN.name());
            case "academic" -> List.of(FeedbackCategory.TEACHING.name());
            case "operator" -> List.of(FeedbackCategory.SERVICE.name());
            default -> null;
        };
    }

    private void requireSubmitter(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        String role = String.valueOf(actor.role());
        if (!role.equalsIgnoreCase("student") && !role.equalsIgnoreCase("teacher")) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN, "仅学生或教师可以提交与查看本人反馈");
        }
    }

    private void requireHandler(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        boolean handler = isAdmin(actor) || categoryScopeQuiet(actor) != null;
        if (!handler) throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前身份没有反馈处理权限");
    }

    private boolean isAdmin(Actor actor) {
        return "admin".equalsIgnoreCase(String.valueOf(actor.role()));
    }

    private record IdemToken(String recordId, String replayedId, boolean enabled) {}

    private IdemToken claim(String accountId, String bizType, String key, String payload) {
        if (key == null || key.isBlank()) return new IdemToken(null, null, false);
        if (key.length() > 128) throw new BizException(ErrorCode.PARAM_INVALID, "Idempotency-Key 过长");
        String hash = hash(payload);
        List<FbIdemRow> rows = mapper.selectIdempotency(accountId, bizType, key);
        if (!rows.isEmpty()) {
            FbIdemRow row = rows.get(0);
            if (!row.payloadHash.equals(hash)) throw new BizException(ErrorCode.IDEMPOTENCY_PAYLOAD_MISMATCH);
            if ("SUCCESS".equals(row.status)) return new IdemToken(row.id, row.resultSnapshot, true);
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "同一请求正在处理中，请稍后重试");
        }
        String id = Ids.next();
        try {
            mapper.insertIdempotency(id, accountId, bizType, key, hash, accountId);
        } catch (DuplicateKeyException concurrent) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "同一请求正在处理中，请稍后重试");
        }
        return new IdemToken(id, null, true);
    }

    private void complete(IdemToken token, String bizId) {
        if (!token.enabled) return;
        mapper.completeIdempotency(token.recordId, bizId);
    }

    private static String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder text = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) text.append(String.format("%02x", b));
            return text.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private void notify(String recipientId, String templateCode, String bizId, String title, String body,
                        String targetPath) {
        if (recipientId == null || recipientId.isBlank()) return;
        NotificationOutboxService service = outbox.getIfAvailable();
        if (service == null) {
            LOG.debug("NotificationOutboxService not installed; feedback notification {} skipped", templateCode);
            return;
        }
        service.append(new NotificationOutboxService.Event(Ids.next(), "FEEDBACK", bizId, recipientId, "IN_APP",
                templateCode, Map.of("title", title, "body", body), targetPath));
    }

    private static String requiredNote(String value) {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) throw new BizException(ErrorCode.PARAM_INVALID, "说明内容不能为空");
        if (text.length() > 2000) throw new BizException(ErrorCode.PARAM_INVALID, "说明不能超过 2000 字");
        return text;
    }

    private static String optionalText(String value, int max, String message) {
        if (value == null) return null;
        String text = value.trim();
        if (text.isEmpty()) return null;
        if (text.length() > max) throw new BizException(ErrorCode.PARAM_INVALID, message);
        return text;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static long epoch(LocalDateTime time) {
        return time == null ? 0L : time.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();
    }

    private static Long epochNullable(LocalDateTime time) {
        return time == null ? null : epoch(time);
    }

    static LocalDateTime toLocal(long epochMillis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), CampusConstants.CAMPUS_ZONE);
    }
}
