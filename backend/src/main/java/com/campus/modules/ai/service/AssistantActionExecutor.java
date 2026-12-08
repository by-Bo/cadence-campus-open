package com.campus.modules.ai.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.aop.ActorAccess;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.activity.dto.ActivityView;
import com.campus.modules.activity.dto.SignupView;
import com.campus.modules.activity.service.ActivityService;
import com.campus.modules.ai.dto.AssistantActionDtos.*;
import com.campus.modules.ai.engine.ActionTicketStore;
import com.campus.modules.ai.engine.ActionTicketStore.PendingAction;
import com.campus.modules.ai.engine.ConversationState;
import com.campus.modules.ai.engine.ConversationState.ContextSnapshot;
import com.campus.modules.leave.dto.LeaveCreateRequest;
import com.campus.modules.leave.dto.LeaveView;
import com.campus.modules.leave.service.LeaveService;
import com.campus.modules.repair.model.RepairModels;
import com.campus.modules.repair.service.impl.RepairService;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.BookingOutcome;
import com.campus.modules.reservation.dto.BookingRequest;
import com.campus.modules.reservation.dto.ReceiptView;
import com.campus.modules.reservation.service.ReservationService;
import com.campus.modules.reservation.service.RoomAvailabilityService;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

/**
 * 节律 AI 写操作确认卡签发与真实业务执行器。
 * AI 只准备结构化草稿，真正落库必须经用户明确确认并由业务后端重验权限、字段与实时冲突。
 */
@Service
public class AssistantActionExecutor {

    public static final String TYPE_ROOM_BOOKING = "ROOM_BOOKING";
    public static final String TYPE_REPAIR_CREATE = "REPAIR_CREATE";
    public static final String TYPE_LEAVE_CREATE = "LEAVE_CREATE";
    public static final String TYPE_ACTIVITY_SIGNUP = "ACTIVITY_SIGNUP";

    private static final DateTimeFormatter DT_INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter DT_HUMAN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ActorAccess actors;
    private final ActionTicketStore tickets;
    private final ConversationState memory;
    private final ObjectProvider<ReservationService> reservations;
    private final ObjectProvider<RoomAvailabilityService> rooms;
    private final ObjectProvider<RepairService> repairs;
    private final ObjectProvider<LeaveService> leaves;
    private final ObjectProvider<ActivityService> activities;

    public AssistantActionExecutor(ActorAccess actors,
                                   ActionTicketStore tickets,
                                   ConversationState memory,
                                   ObjectProvider<ReservationService> reservations,
                                   ObjectProvider<RoomAvailabilityService> rooms,
                                   ObjectProvider<RepairService> repairs,
                                   ObjectProvider<LeaveService> leaves,
                                   ObjectProvider<ActivityService> activities) {
        this.actors = actors;
        this.tickets = tickets;
        this.memory = memory;
        this.reservations = reservations;
        this.rooms = rooms;
        this.repairs = repairs;
        this.leaves = leaves;
        this.activities = activities;
    }

    // ------------------------------------------------------------------ 签发确认卡

    public ActionCard buildRoomBookingCard(Actor actor, String chatSessionId,
                                           BookingRequest draft, String roomName, String location) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("roomId", draft.roomId());
        fields.put("roomName", roomName == null ? draft.roomId() : roomName);
        fields.put("location", location == null ? "" : location);
        fields.put("date", draft.date().toString());
        fields.put("start", formatMinutes(draft.start()));
        fields.put("duration", draft.duration());
        fields.put("people", draft.people());
        fields.put("projector", draft.projector());
        fields.put("purpose", (draft.purpose() == null || "用户待确认用途".equals(draft.purpose()))
                ? "学习讨论/会议" : draft.purpose());

        PendingAction pending = tickets.issue(actor, chatSessionId, TYPE_ROOM_BOOKING, fields);
        List<ActionFieldSpec> specs = List.of(
                new ActionFieldSpec("date", "预约日期", "date", true),
                new ActionFieldSpec("start", "开始时间", "time", true),
                new ActionFieldSpec("duration", "时长（分钟）", "number", true),
                new ActionFieldSpec("people", "使用人数", "number", true),
                new ActionFieldSpec("projector", "需要投影设备", "checkbox", false),
                new ActionFieldSpec("purpose", "使用用途", "text", true)
        );
        String summary = (roomName == null ? draft.roomId() : roomName)
                + " · " + draft.date() + " " + formatMinutes(draft.start()) + "–" + formatMinutes(draft.start() + draft.duration())
                + " · " + draft.people() + " 人" + (draft.projector() ? " · 含投影" : "");
        return new ActionCard(pending.ticket(), TYPE_ROOM_BOOKING, "确认提交教室预约", summary,
                pending.expiresAt(), true, fields, specs, "确认预约");
    }

    public ActionCard buildRepairCard(Actor actor, String chatSessionId,
                                      String spaceId, String spaceLabel,
                                      String categoryCode, String description) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("spaceId", spaceId);
        fields.put("spaceLabel", spaceLabel);
        fields.put("categoryCode", categoryCode == null || categoryCode.isBlank() ? "GENERAL" : categoryCode);
        fields.put("description", description);

        PendingAction pending = tickets.issue(actor, chatSessionId, TYPE_REPAIR_CREATE, fields);
        List<OptionItem> categories = List.of(
                new OptionItem("MULTIMEDIA", "多媒体设备"),
                new OptionItem("ELECTRICAL", "照明电路"),
                new OptionItem("HVAC", "空调暖通"),
                new OptionItem("PLUMBING", "给排水"),
                new OptionItem("FURNITURE", "门窗桌椅"),
                new OptionItem("GENERAL", "综合报修")
        );
        List<ActionFieldSpec> specs = List.of(
                new ActionFieldSpec("categoryCode", "故障分类", "select", true, categories),
                new ActionFieldSpec("description", "故障描述", "textarea", true)
        );
        String summary = spaceLabel + " · " + categoryLabel(String.valueOf(fields.get("categoryCode")));
        return new ActionCard(pending.ticket(), TYPE_REPAIR_CREATE, "确认提交校园报修", summary,
                pending.expiresAt(), true, fields, specs, "确认报修");
    }

    public ActionCard buildLeaveCard(Actor actor, String chatSessionId,
                                     LocalDateTime startsAt, LocalDateTime endsAt,
                                     String reason, String contactPhone) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("startsAt", startsAt.format(DT_INPUT));
        fields.put("endsAt", endsAt.format(DT_INPUT));
        fields.put("reason", reason);
        fields.put("contactPhone", contactPhone == null ? "" : contactPhone);

        PendingAction pending = tickets.issue(actor, chatSessionId, TYPE_LEAVE_CREATE, fields);
        List<ActionFieldSpec> specs = List.of(
                new ActionFieldSpec("startsAt", "开始时间", "datetime", true),
                new ActionFieldSpec("endsAt", "结束时间", "datetime", true),
                new ActionFieldSpec("reason", "请假事由", "textarea", true),
                new ActionFieldSpec("contactPhone", "联系电话", "text", false)
        );
        String summary = startsAt.format(DT_HUMAN) + " 至 " + endsAt.format(DT_HUMAN);
        return new ActionCard(pending.ticket(), TYPE_LEAVE_CREATE, "确认提交请假申请", summary,
                pending.expiresAt(), true, fields, specs, "确认提交请假");
    }

    public ActionCard buildActivitySignupCard(Actor actor, String chatSessionId, ActivityCard activity) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("activityId", activity.activityId());
        fields.put("title", activity.title());
        fields.put("timeRange", activity.date() + " " + activity.timeRange());
        fields.put("location", activity.location());
        fields.put("remainQuota", activity.remainQuota());

        PendingAction pending = tickets.issue(actor, chatSessionId, TYPE_ACTIVITY_SIGNUP, fields);
        String summary = activity.title() + " · " + activity.date() + " " + activity.timeRange()
                + " · 余位 " + activity.remainQuota();
        return new ActionCard(pending.ticket(), TYPE_ACTIVITY_SIGNUP, "确认报名校园活动", summary,
                pending.expiresAt(), false, fields, List.of(), "确认报名");
    }

    /** 前端点击聊天中的某个候选教室或活动卡片时，由后端校验快照并签发确认卡。 */
    public ActionCard prepare(PrepareActionRequest req) {
        Actor actor = actors.require();
        if (req == null || req.actionType() == null || req.targetId() == null || req.targetId().isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少目标业务标识");
        }
        String chatSid = req.sessionId() == null ? "default" : req.sessionId();
        String ctxKey = contextKey(actor, chatSid);
        ContextSnapshot snap = memory.readSnapshot(ctxKey);

        if (TYPE_ROOM_BOOKING.equals(req.actionType())) {
            AvailabilityView matched = snap == null ? null : snap.lastRooms().stream()
                    .filter(r -> r.room().id().equals(req.targetId()))
                    .findFirst().orElse(null);
            Map<String, Object> params = req.params() == null ? Map.of() : req.params();
            LocalDate date = parseDate(params.get("date"), matched != null ? matched.date()
                    : (snap != null && snap.slots() != null && snap.slots().date() != null
                    ? snap.slots().date() : LocalDate.now(CampusConstants.CAMPUS_ZONE)));
            int duration = parseInt(params.get("duration"), snap != null && snap.slots() != null && snap.slots().duration() != null
                    ? snap.slots().duration() : 60);
            int people = parseInt(params.get("people"), snap != null && snap.slots() != null && snap.slots().people() != null
                    ? snap.slots().people() : 1);
            boolean projector = parseBool(params.get("projector"), snap != null && snap.slots() != null
                    && Boolean.TRUE.equals(snap.slots().projector()));
            int defaultStart = snap != null && snap.slots() != null && snap.slots().start() != null
                    ? snap.slots().start()
                    : (matched != null ? matched.segments().stream()
                    .filter(s -> "free".equals(s.kind()) && (s.end() - s.start()) >= duration)
                    .mapToInt(AvailabilityView.Segment::start).findFirst().orElse(540) : 540);
            int start = parseMinutes(params.get("start"), defaultStart);
            String purpose = stringVal(params.get("purpose"), "学习讨论/会议");
            BookingRequest draft = new BookingRequest(req.targetId(), date, start, duration, people, projector, purpose);
            AvailabilityView actual = matched != null && matched.date().equals(date) ? matched
                    : ActorAccess.dependency(rooms).availability(req.targetId(), date, actor);
            return buildRoomBookingCard(actor, chatSid, draft, actual.room().name(), actual.room().location());
        }

        if (TYPE_ACTIVITY_SIGNUP.equals(req.actionType())) {
            ActivityCard matched = snap == null ? null : snap.lastActivities().stream()
                    .filter(a -> a.activityId().equals(req.targetId()))
                    .findFirst().orElse(null);
            if (matched == null) {
                ActivityService svc = ActorAccess.dependency(activities);
                ActivityView view = svc.mobileActivity(req.targetId(), actor);
                matched = toActivityCard(1, view);
            }
            return buildActivitySignupCard(actor, chatSid, matched);
        }

        throw new BizException(ErrorCode.PARAM_INVALID, "不支持的确认操作类型：" + req.actionType());
    }

    // ------------------------------------------------------------------ 确认执行 & 取消

    public ActionConfirmResult confirm(String ticket, ActionConfirmRequest req, String idempotencyKey) {
        Actor actor = actors.require();
        PendingAction pending = tickets.peek(ticket, actor);
        String idemKey = "ai_" + pending.ticket();
        Map<String, Object> merged = new LinkedHashMap<>(pending.payload());
        if (req != null && req.overrides() != null) {
            Set<String> editable = switch (pending.actionType()) {
                case TYPE_ROOM_BOOKING -> Set.of("date", "start", "duration", "people", "projector", "purpose");
                case TYPE_REPAIR_CREATE -> Set.of("categoryCode", "description");
                case TYPE_LEAVE_CREATE -> Set.of("startsAt", "endsAt", "reason", "contactPhone");
                default -> Set.of();
            };
            req.overrides().forEach((key, value) -> {
                if (editable.contains(key)) merged.put(key, value);
                else if (!pending.payload().containsKey(key) || !Objects.equals(pending.payload().get(key), value))
                    throw new BizException(ErrorCode.PARAM_INVALID, "确认卡的目标不可更改，请重新选择");
            });
        }
        ActionConfirmResult receipt = tickets.begin(ticket, actor);
        if (receipt != null) return receipt;
        try {
            receipt = switch (pending.actionType()) {
                case TYPE_ROOM_BOOKING -> executeRoomBooking(merged, idemKey);
                case TYPE_REPAIR_CREATE -> executeRepairCreate(merged, actor);
                case TYPE_LEAVE_CREATE -> executeLeaveCreate(merged, idemKey, actor);
                case TYPE_ACTIVITY_SIGNUP -> executeActivitySignup(merged, idemKey);
                default -> throw new BizException(ErrorCode.PARAM_INVALID, "未知操作类型：" + pending.actionType());
            };
            return receipt;
        } finally {
            tickets.finish(ticket, receipt);
        }
    }

    public void cancel(String ticket) {
        tickets.cancel(ticket, actors.require());
    }

    public void cancelConversation(Actor actor, String chatSessionId) {
        tickets.cancelConversation(actor, chatSessionId);
        memory.clear(contextKey(actor, chatSessionId));
    }

    private ActionConfirmResult executeRoomBooking(Map<String, Object> fields, String idemKey) {
        ReservationService svc = ActorAccess.dependency(reservations);
        String roomId = requireText(fields.get("roomId"), "缺少教室编号");
        LocalDate date = parseDate(fields.get("date"), null);
        if (date == null) throw new BizException(ErrorCode.PARAM_INVALID, "预约日期格式不正确");
        int start = parseMinutes(fields.get("start"), -1);
        int duration = parseInt(fields.get("duration"), -1);
        int people = parseInt(fields.get("people"), -1);
        if (start < 0 || start > 1435 || start % 5 != 0) throw new BizException(ErrorCode.PARAM_INVALID, "开始时间须按 5 分钟对齐");
        if (duration < 5 || duration > 1440 || duration % 5 != 0 || start + duration > 1440) {
            throw new BizException(ErrorCode.PARAM_INVALID, "预约时长须按 5 分钟对齐且不可跨午夜");
        }
        if (people < 1 || people > 1000) throw new BizException(ErrorCode.PARAM_INVALID, "使用人数无效");
        boolean projector = parseBool(fields.get("projector"), false);
        String purpose = requireText(fields.get("purpose"), "请填写使用用途");

        BookingRequest request = new BookingRequest(roomId, date, start, duration, people, projector, purpose);
        try {
            BookingOutcome.Success outcome = svc.book(request, idemKey);
            ReceiptView receipt = outcome.receipt();
            String label = reservationStatusLabel(receipt.status());
            String msg = "预约已提交，单号 " + receipt.id() + "，当前状态：" + label
                    + "（" + receipt.roomId() + " · " + receipt.date() + " "
                    + formatMinutes(receipt.start()) + "–" + formatMinutes(receipt.start() + receipt.duration()) + "）。";
            return new ActionConfirmResult(TYPE_ROOM_BOOKING, receipt.status(), label, receipt.id(),
                    "教室预约" + label, msg, "/p/M25?id=" + receipt.id(), receipt, List.of());
        } catch (BizException ex) {
            if (ex.code() == ErrorCode.BIZ_CONFLICT_OCCUPANCY && ex.detail() instanceof BookingOutcome.Conflict conflict) {
                return new ActionConfirmResult(TYPE_ROOM_BOOKING, "CONFLICT", "时段已被占用", null,
                        "该时段已被占用", "提交时检测到该教室该时段已被占用，可从以下备选教室重新预约。",
                        "/p/M23", conflict, conflict.alternatives());
            }
            throw ex;
        }
    }

    private ActionConfirmResult executeRepairCreate(Map<String, Object> fields, Actor actor) {
        RepairService svc = ActorAccess.dependency(repairs);
        String spaceId = requireText(fields.get("spaceId"), "缺少报修地点");
        String categoryCode = requireText(fields.get("categoryCode"), "缺少故障分类");
        String description = requireText(fields.get("description"), "请填写故障描述");
        RepairModels.View view = svc.create(new RepairModels.Create(spaceId, categoryCode, description), actor);
        String label = repairStatusLabel(view.status());
        String msg = "报修工单已提交，工单号 " + view.id() + "，当前状态：" + label
                + "（地点：" + (view.spaceName() != null ? view.spaceName() : view.spaceCode()) + "）。后续可直接问我「报修进度怎么样了」。";
        return new ActionConfirmResult(TYPE_REPAIR_CREATE, view.status(), label, view.id(),
                "报修工单已创建", msg, "/p/M20?id=" + view.id(), view, List.of());
    }

    private ActionConfirmResult executeLeaveCreate(Map<String, Object> fields, String idemKey, Actor actor) {
        LeaveService svc = ActorAccess.dependency(leaves);
        long startsAt = parseEpochMillis(fields.get("startsAt"));
        long endsAt = parseEpochMillis(fields.get("endsAt"));
        String reason = requireText(fields.get("reason"), "请填写请假事由");
        String phone = stringVal(fields.get("contactPhone"), null);
        if (phone != null && phone.isBlank()) phone = null;

        LeaveView view = svc.create(actor, idemKey, new LeaveCreateRequest(startsAt, endsAt, reason, phone, List.of()));
        String msg = "请假申请已提交，编号 " + view.id() + "，当前状态：" + view.statusLabel()
                + (view.approverName() != null ? "（审批人：" + view.approverName() + "）" : "") + "。";
        return new ActionConfirmResult(TYPE_LEAVE_CREATE, view.status(), view.statusLabel(), view.id(),
                "请假申请已提交", msg, "/p/M16?id=" + view.id(), view, List.of());
    }

    private ActionConfirmResult executeActivitySignup(Map<String, Object> fields, String idemKey) {
        ActivityService svc = ActorAccess.dependency(activities);
        String activityId = requireText(fields.get("activityId"), "缺少活动编号");
        SignupView view = svc.signup(activityId, idemKey);
        String title = stringVal(fields.get("title"), activityId);
        String msg = "已成功报名活动「" + title + "」，报名编号 " + view.id() + "。";
        return new ActionConfirmResult(TYPE_ACTIVITY_SIGNUP, view.status(), "已报名", view.id(),
                "活动报名成功", msg, "/p/M28", view, List.of());
    }

    // ------------------------------------------------------------------ 辅助工具

    public static String contextKey(Actor actor, String chatSessionId) {
        return actor.accountId() + "|" + actor.role() + "|" + actor.sessionId() + "|" + chatSessionId;
    }

    public static ActivityCard toActivityCard(int idx, ActivityView v) {
        LocalDateTime start = Instant.ofEpochMilli(v.startsAt()).atZone(CampusConstants.CAMPUS_ZONE).toLocalDateTime();
        LocalDateTime end = Instant.ofEpochMilli(v.endsAt()).atZone(CampusConstants.CAMPUS_ZONE).toLocalDateTime();
        String date = start.toLocalDate().toString();
        String range = String.format("%02d:%02d–%02d:%02d", start.getHour(), start.getMinute(), end.getHour(), end.getMinute());
        boolean signedUp = v.signup() != null && !"CANCELLED".equalsIgnoreCase(v.signup().status());
        return new ActivityCard(idx, v.id(), v.title(), date, range,
                v.spaceId() == null ? "校内场地" : v.spaceId(), v.quota(), v.remainQuota(), v.status(), signedUp);
    }

    public static String formatMinutes(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }

    public static String reservationStatusLabel(String status) {
        if (status == null) return "处理中";
        return switch (status.toLowerCase(Locale.ROOT)) {
            case "confirmed" -> "已通过";
            case "pending" -> "待审核";
            case "in_use" -> "使用中";
            case "completed" -> "已完成";
            case "rejected" -> "已驳回";
            case "cancelled" -> "已取消";
            case "no_show" -> "已爽约";
            case "expired" -> "已过期";
            default -> status;
        };
    }

    public static String repairStatusLabel(String status) {
        if (status == null) return "处理中";
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "SUBMITTED" -> "已提交待派单";
            case "DISPATCHED" -> "已派单";
            case "PROCESSING" -> "维修处理中";
            case "RETURNED" -> "已退回重派";
            case "FINISHED" -> "已完工待确认";
            case "CONFIRMED" -> "已确认结案";
            case "REPAIR" -> "返修中";
            default -> status;
        };
    }

    public static String categoryLabel(String code) {
        if (code == null) return "综合报修";
        return switch (code.toUpperCase(Locale.ROOT)) {
            case "MULTIMEDIA" -> "多媒体设备";
            case "ELECTRICAL" -> "照明电路";
            case "HVAC" -> "空调暖通";
            case "PLUMBING" -> "给排水";
            case "FURNITURE" -> "门窗桌椅";
            default -> "综合报修";
        };
    }

    private static String requireText(Object val, String msg) {
        String s = val == null ? "" : String.valueOf(val).trim();
        if (s.isEmpty()) throw new BizException(ErrorCode.PARAM_INVALID, msg);
        return s;
    }

    private static String stringVal(Object val, String fallback) {
        if (val == null) return fallback;
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? fallback : s;
    }

    private static LocalDate parseDate(Object val, LocalDate fallback) {
        if (val == null) return fallback;
        try { return LocalDate.parse(String.valueOf(val).trim()); }
        catch (RuntimeException e) { return fallback; }
    }

    private static int parseMinutes(Object val, int fallback) {
        if (val == null) return fallback;
        if (val instanceof Number n) return n.intValue();
        String s = String.valueOf(val).trim();
        if (s.matches("\\d{1,4}")) return Integer.parseInt(s);
        if (s.matches("([01]?\\d|2[0-3]):[0-5]\\d")) {
            String[] p = s.split(":");
            return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        }
        return fallback;
    }

    private static int parseInt(Object val, int fallback) {
        if (val == null) return fallback;
        if (val instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(val).trim()); }
        catch (NumberFormatException e) { return fallback; }
    }

    private static boolean parseBool(Object val, boolean fallback) {
        if (val == null) return fallback;
        if (val instanceof Boolean b) return b;
        return Boolean.parseBoolean(String.valueOf(val).trim());
    }

    private static long parseEpochMillis(Object val) {
        if (val == null) throw new BizException(ErrorCode.PARAM_INVALID, "时间不能为空");
        if (val instanceof Number n) return n.longValue();
        String s = String.valueOf(val).trim();
        if (s.matches("\\d{12,}")) return Long.parseLong(s);
        try {
            String norm = s.contains("T") ? s : s.replace(" ", "T");
            LocalDateTime ldt = LocalDateTime.parse(norm);
            return ldt.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();
        } catch (RuntimeException e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "时间格式不正确，请使用 YYYY-MM-DD HH:mm");
        }
    }
}
