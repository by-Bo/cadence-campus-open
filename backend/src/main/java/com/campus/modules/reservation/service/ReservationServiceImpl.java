package com.campus.modules.reservation.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.common.util.TimeSlots;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.reservation.dto.AvailabilityQuery;
import com.campus.modules.reservation.dto.AvailabilityView;
import com.campus.modules.reservation.dto.BookingOutcome;
import com.campus.modules.reservation.dto.BookingRequest;
import com.campus.modules.reservation.dto.CheckInRequest;
import com.campus.modules.reservation.dto.CheckInResult;
import com.campus.modules.reservation.dto.ClosureRequest;
import com.campus.modules.reservation.dto.IdempotencyStateView;
import com.campus.modules.reservation.dto.OpenRuleRequest;
import com.campus.modules.reservation.dto.OpenRuleView;
import com.campus.modules.reservation.dto.ReceiptView;
import com.campus.modules.reservation.dto.ReservationDecisionRequest;
import com.campus.modules.reservation.dto.ResourceAdminView;
import com.campus.modules.reservation.dto.ResourceRequest;
import com.campus.modules.reservation.dto.RoomView;
import com.campus.modules.reservation.mapper.OccupiedSlotMapper;
import com.campus.modules.reservation.mapper.ReservationMapper;
import com.campus.modules.reservation.mapper.ResourceMapper;
import com.campus.modules.reservation.model.OpenRuleRecord;
import com.campus.modules.reservation.model.ReservationActionRecord;
import com.campus.modules.reservation.model.ReservationRecord;
import com.campus.modules.reservation.model.ResourceRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationServiceImpl implements ReservationService {
    private static final ZoneId ZONE = CampusConstants.CAMPUS_ZONE;
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String PROJECTOR = "\u6295\u5f71";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Set<String> ACTIVE_STATUSES =
            Set.of("pending", "confirmed", "in_use");

    private final ResourceMapper resources;
    private final ReservationMapper reservations;
    private final OccupiedSlotMapper slots;
    private final ActorResolver actors;
    private final ReservationAccess access;
    private final IdempotencyService idempotency;
    private final OccupancyService occupancy;
    private final RoomAvailabilityService availability;
    private final ReservationNotifications notifications;
    private final ReservationSystemSettings settings;
    private final ObjectMapper json;
    private final Clock clock;

    public ReservationServiceImpl(ResourceMapper resources, ReservationMapper reservations,
                                  OccupiedSlotMapper slots, ActorResolver actors,
                                  ReservationAccess access, IdempotencyService idempotency,
                                  OccupancyService occupancy, RoomAvailabilityService availability,
                                  ReservationNotifications notifications,
                                  ReservationSystemSettings settings, ObjectMapper json,
                                  Clock clock) {
        this.resources = resources;
        this.reservations = reservations;
        this.slots = slots;
        this.actors = actors;
        this.access = access;
        this.idempotency = idempotency;
        this.occupancy = occupancy;
        this.availability = availability;
        this.notifications = notifications;
        this.settings = settings;
        this.json = json;
        this.clock = clock;
    }

    @Override
    @Transactional
    public BookingOutcome.Success book(BookingRequest request, String idempotencyKey) {
        Actor actor = actors.requireActor();
        validateBooking(request);
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "RESERVATION_BOOK", idempotencyKey, request);
        if (claim.existingSnapshot() != null) {
            return new BookingOutcome.Success(
                    idempotency.read(claim.existingSnapshot(), ReceiptView.class));
        }

        ResourceRecord resource = resources.lockBySpaceCode(request.roomId());
        if (resource == null || !resource.enabled()) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "可预约场地不存在或已停用");
        }
        if (request.people() > resource.capacity()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "预约人数超过场地容量");
        }
        if (request.projector() && !equipment(resource).contains(PROJECTOR)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "该场地未配置投影设备");
        }
        TimeSlots.Window window = request.window();
        requireOpen(resource.id(), window);

        boolean confirmed = resource.autoApprove();
        String status = confirmed ? "confirmed" : "pending";
        String bizNo = businessNumber();
        ReservationRecord reservation = new ReservationRecord(
                bizNo, actor.accountId(), actor.accountId(), resource.id(), resource.roomId(),
                bizNo, request.date(), request.start(), request.start() + request.duration(),
                request.people(), request.projector(), request.purpose(), status, 0,
                confirmed ? null : window.date().atStartOfDay().plusMinutes(window.start()),
                null, now(), resource.buildingCode(), null);
        reservations.insert(reservation, actor.accountId());
        reservations.insertAction(new ReservationActionRecord(
                Ids.next(), "SUBMIT", null, status, request.purpose(), now()),
                reservation.id(), actor.accountId());
        try {
            occupancy.acquire(List.of(new OccupancyService.Interval(
                    resource.roomId(), window)), "RESERVATION", reservation.id(), actor);
        } catch (OccupancyConflictException conflict) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_OCCUPANCY,
                    ErrorCode.BIZ_CONFLICT_OCCUPANCY.message(),
                    bookingConflict(request, resource, actor));
        }
        notifications.reservationChanged(reservation, actor,
                confirmed ? "RESERVATION_CONFIRMED" : "RESERVATION_SUBMITTED",
                "/p/M25?id=" + reservation.id());
        ReceiptView receipt = receipt(reservations.findById(reservation.id()));
        idempotency.finish(claim, actor, receipt);
        return new BookingOutcome.Success(receipt);
    }

    @Override
    @Transactional(readOnly = true)
    public IdempotencyStateView reconcile(String idempotencyKey, Actor actor) {
        IdempotencyService.StateView state =
                idempotency.reconcile(actor, "RESERVATION_BOOK", idempotencyKey);
        ReceiptView receipt = state.snapshot() == null
                ? null : idempotency.read(state.snapshot(), ReceiptView.class);
        return new IdempotencyStateView(state.state(), receipt);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ReceiptView> ownReservations(PageQuery page, LocalDate date, Actor actor) {
        List<ReceiptView> items = reservations.findOwn(
                        actor.accountId(), date, page.offset(), page.size())
                .stream().map(this::receipt).toList();
        long total = reservations.countOwn(actor.accountId(), date);
        return PageResult.of(items, total, page);
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiptView reservation(String id, Actor actor) {
        ReservationRecord record = requireReservation(id);
        access.requireReservationRead(actor, record);
        return receipt(record);
    }

    @Override
    @Transactional
    public ReceiptView cancel(String id, String reason, String idempotencyKey) {
        Actor actor = actors.requireActor();
        String effectiveReason = reason == null || reason.isBlank() ? "学生取消预约" : reason.trim();
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "RESERVATION_CANCEL", idempotencyKey,
                new CancelPayload(id, effectiveReason));
        if (claim.existingSnapshot() != null) {
            return idempotency.read(claim.existingSnapshot(), ReceiptView.class);
        }
        ReservationRecord record = reservations.findByIdForUpdate(id);
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        access.requireReservationOwner(actor, record);
        if (!Set.of("pending", "confirmed").contains(record.status())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "当前状态不能取消");
        }
        occupancy.lock(List.of(new OccupancyService.SpaceDay(record.roomId(), record.date())));
        transition(record, record.status(), "cancelled", effectiveReason, "CANCEL", actor);
        occupancy.release("RESERVATION", record.id(), actor);
        notifications.reservationChanged(withStatus(record, "cancelled"), actor,
                "RESERVATION_CANCELLED", "/p/M25?id=" + record.id());
        ReceiptView result = receipt(reservations.findById(id));
        idempotency.finish(claim, actor, result);
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ReceiptView> adminReservations(PageQuery page, LocalDate date,
                                                     String spaceId, String status,
                                                     Actor actor) {
        access.requireAdminQueue(actor);
        List<String> scopeBuildings = access.scopeBuildings(actor);
        List<ReceiptView> items = reservations.findAdmin(
                        date, blankToNull(spaceId), blankToNull(status), scopeBuildings,
                        page.offset(), page.size())
                .stream().map(this::receipt).toList();
        long total = reservations.countAdmin(
                date, blankToNull(spaceId), blankToNull(status), scopeBuildings);
        return PageResult.of(items, total, page);
    }

    @Override
    @Transactional
    public ReceiptView decision(String id, ReservationDecisionRequest request,
                                String idempotencyKey) {
        Actor actor = actors.requireActor();
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "RESERVATION_DECISION", idempotencyKey,
                new DecisionPayload(id, request.action().name(), request.reason()));
        if (claim.existingSnapshot() != null) {
            return idempotency.read(claim.existingSnapshot(), ReceiptView.class);
        }
        ReservationRecord record = reservations.findByIdForUpdate(id);
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        access.requireReservationManage(actor, record);
        occupancy.lock(List.of(new OccupancyService.SpaceDay(record.roomId(), record.date())));
        String reason = trimmed(request.reason());
        String next;
        String action;
        switch (request.action()) {
            case APPROVE -> {
                requireStatus(record, "pending");
                next = "confirmed";
                action = "APPROVE";
                if (reason == null) {
                    reason = "场地管理员审批通过";
                }
            }
            case REJECT -> {
                requireStatus(record, "pending");
                if (reason == null) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "驳回预约必须填写原因");
                }
                next = "rejected";
                action = "REJECT";
            }
            case CANCEL -> {
                if (!Set.of("pending", "confirmed").contains(record.status())) {
                    throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "当前状态不能取消");
                }
                if (reason == null) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "取消预约必须填写原因");
                }
                next = "cancelled";
                action = "ADMIN_CANCEL";
            }
            default -> throw new BizException(ErrorCode.PARAM_INVALID);
        }
        transition(record, record.status(), next, reason, action, actor);
        if (!"confirmed".equals(next)) {
            occupancy.release("RESERVATION", record.id(), actor);
        }
        notifications.reservationChanged(withStatus(record, next), actor,
                "RESERVATION_" + next.toUpperCase(Locale.ROOT),
                "/p/M25?id=" + record.id());
        ReceiptView result = receipt(reservations.findById(id));
        idempotency.finish(claim, actor, result);
        return result;
    }

    @Override
    @Transactional
    public CheckInResult checkIn(CheckInRequest request, String idempotencyKey) {
        Actor actor = actors.requireActor();
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "RESERVATION_CHECK_IN", idempotencyKey, request);
        if (claim.existingSnapshot() != null) {
            return idempotency.read(claim.existingSnapshot(), CheckInResult.class);
        }
        if (request.mode() == CheckInRequest.Mode.BACKFILL) {
            if (isBlank(request.reservationId()) || isBlank(request.reason())
                    || request.actualTime() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "人工补录必须提供 reservationId、reason 和 actualTime");
            }
        } else if (isBlank(request.code())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "核销码不能为空");
        }

        String fullCode = null;
        String shortCode = null;
        if (request.mode() != CheckInRequest.Mode.BACKFILL) {
            fullCode = request.code().replace(" ", "");
            String digits = fullCode.replaceAll("\\D", "");
            shortCode = digits.length() >= 8 ? digits.substring(digits.length() - 8) : digits;
        }
        ReservationRecord found = request.mode() == CheckInRequest.Mode.BACKFILL
                ? reservations.findById(request.reservationId())
                : reservations.findByCode(fullCode, shortCode);
        if (found == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "未找到匹配的预约凭证");
        }
        ReservationRecord record = reservations.findByIdForUpdate(found.id());
        boolean backfill = request.mode() == CheckInRequest.Mode.BACKFILL;
        access.requireCheckIn(actor, record, backfill);

        LocalDateTime checkedAt;
        if (record.checkedAt() != null) {
            checkedAt = record.checkedAt();
        } else {
            requireStatus(record, "confirmed");
            checkedAt = backfill
                    ? Instant.ofEpochMilli(request.actualTime()).atZone(ZONE).toLocalDateTime()
                    : LocalDateTime.now(clock);
            validateCheckInWindow(record, checkedAt, backfill);
            int changed = reservations.updateStatus(record.id(), "confirmed", "in_use",
                    record.version(), checkedAt, actor.accountId());
            if (changed != 1) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
            }
            reservations.insertAction(new ReservationActionRecord(
                    Ids.next(), "CHECK_IN", "confirmed", "in_use", trimmed(request.reason()), now()),
                    record.id(), actor.accountId());
            reservations.insertCheckIn(Ids.next(), record.id(), actor.accountId(),
                    checkedAt, request.mode().name(), trimmed(request.reason()));
            slots.insertEvent(Ids.next(), slotSpaceId(record.id()), record.date(),
                    record.startMinute(), "RESERVATION", record.id(), "CHECKED_IN",
                    checkedAt, actor.accountId());
        }
        ReceiptView receipt = receipt(reservations.findById(record.id()));
        CheckInResult result = new CheckInResult(receipt,
                checkedAt.atZone(ZONE).toInstant().toEpochMilli());
        notifications.reservationChanged(reservations.findById(record.id()), actor,
                "RESERVATION_CHECKED_IN", "/p/M25?id=" + record.id());
        idempotency.finish(claim, actor, result);
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ResourceAdminView> resources(PageQuery page, String building,
                                                   Boolean enabled, Actor actor) {
        if (!access.canManage(actor)) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
        List<String> scopeBuildings = access.scopeBuildings(actor);
        List<ResourceAdminView> items = resources.findPage(
                        blankToNull(building), scopeBuildings, enabled, page.offset(), page.size())
                .stream().map(this::resourceView).toList();
        return PageResult.of(items,
                resources.countPage(blankToNull(building), scopeBuildings, enabled), page);
    }

    @Override
    @Transactional(readOnly = true)
    public ResourceAdminView resource(String resourceId, Actor actor) {
        ResourceRecord resource = requireResource(resourceId);
        access.requireResourceManage(actor, resource);
        return resourceView(resource);
    }

    @Override
    @Transactional
    public ResourceAdminView createResource(ResourceRequest request, Actor actor) {
        if (resources.spaceExists(request.spaceId()) == 0) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "空间主数据不存在");
        }
        ResourceRecord existing = resources.findById("res-" + request.spaceId());
        if (existing != null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "该空间已配置预约资源");
        }
        ResourceRecord draft = new ResourceRecord(
                "res-" + request.spaceId(), request.spaceId(), request.spaceId(), null, null,
                null, null, null, request.capacity(), writeJson(request.equipment()),
                request.autoApprove(), request.enabled(), null, null);
        resources.insertResource(draft, actor.accountId());
        for (int weekday = 1; weekday <= 7; weekday++) {
            resources.insertRule(new OpenRuleRecord(
                    Ids.next(), draft.id(), weekday, 480, 1260, true), actor.accountId());
        }
        ResourceRecord created = resources.findById(draft.id());
        access.requireResourceManage(actor, created);
        return resourceView(created);
    }

    @Override
    @Transactional
    public ResourceAdminView updateResource(String resourceId, ResourceRequest request,
                                            Actor actor) {
        ResourceRecord existing = resources.findById(resourceId);
        if (existing == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        access.requireResourceManage(actor, existing);
        if (!existing.spaceId().equals(request.spaceId())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能修改资源绑定的空间");
        }
        ResourceRecord draft = new ResourceRecord(
                existing.id(), existing.spaceId(), existing.roomId(), existing.number(),
                existing.name(), existing.location(), existing.buildingCode(), existing.floorNo(),
                request.capacity(), writeJson(request.equipment()), request.autoApprove(),
                request.enabled(), existing.open(), existing.close());
        resources.updateResource(draft, actor.accountId());
        return resourceView(resources.findById(resourceId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OpenRuleView> openRules(String resourceId, Actor actor) {
        ResourceRecord resource = requireResource(resourceId);
        access.requireResourceManage(actor, resource);
        return resources.findRules(resourceId).stream().map(this::ruleView).toList();
    }

    @Override
    @Transactional
    public List<OpenRuleView> saveOpenRules(OpenRuleRequest request, Actor actor) {
        ResourceRecord resource = resources.lockById(request.resourceId());
        if (resource == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        access.requireResourceManage(actor, resource);
        validateWindow(request.start(), request.end());
        Set<Integer> weekdays = new HashSet<>(request.weekdays());
        for (ReservationRecord reservation : futureActive(resource.id())) {
            if (weekdays.contains(reservation.date().getDayOfWeek().getValue())
                    && (reservation.startMinute() < request.start()
                    || reservation.endMinute() > request.end())) {
                throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                        "新开放规则会影响未来预约 " + reservation.id(),
                        List.of(reservation.id()));
            }
        }
        for (int weekday : weekdays) {
            List<OpenRuleRecord> ruleRows = resources.findRules(resource.id()).stream()
                    .filter(rule -> rule.weekday() == weekday && rule.enabled())
                    .toList();
            if (ruleRows.isEmpty()) {
                resources.insertRule(new OpenRuleRecord(Ids.next(), resource.id(), weekday,
                        request.start(), request.end(), request.enabled()), actor.accountId());
            } else {
                for (OpenRuleRecord rule : ruleRows) {
                    OpenRuleRecord changed = new OpenRuleRecord(rule.id(), rule.resourceId(),
                            rule.weekday(), request.start(), request.end(), request.enabled());
                    resources.updateRule(changed, actor.accountId());
                    resources.insertRuleHistory(Ids.next(), rule.id(), writeJson(rule),
                            actor.accountId());
                }
            }
        }
        return resources.findRules(resource.id()).stream().map(this::ruleView).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AvailabilityView calendar(String resourceId, LocalDate date, Actor actor) {
        ResourceRecord resource = requireResource(resourceId);
        access.requireResourceManage(actor, resource);
        return availability.availability(resource.roomId(), date, actor);
    }

    @Override
    @Transactional
    public void closeResource(String resourceId, ClosureRequest request, Actor actor) {
        ResourceRecord resource = resources.lockById(resourceId);
        if (resource == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        access.requireResourceManage(actor, resource);
        TimeSlots.Window window = closureWindow(request);
        occupancy.acquire(List.of(new OccupancyService.Interval(resource.roomId(), window)),
                "CLOSED", closureSource(resourceId, request), actor);
    }

    @Override
    @Transactional
    public void reopenResource(String resourceId, ClosureRequest request, Actor actor) {
        ResourceRecord resource = requireResource(resourceId);
        access.requireResourceManage(actor, resource);
        closureWindow(request);
        occupancy.release("CLOSED", closureSource(resourceId, request), actor);
    }

    private void transition(ReservationRecord record, String expected, String next, String reason,
                            String actionCode, Actor actor) {
        int changed = reservations.updateStatus(record.id(), expected, next,
                record.version(), null, actor.accountId());
        if (changed != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
        }
        reservations.insertAction(new ReservationActionRecord(
                Ids.next(), actionCode, expected, next, reason, now()),
                record.id(), actor.accountId());
    }

    private ReceiptView receipt(ReservationRecord record) {
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        List<String> history = reservations.findActions(record.id()).stream()
                .map(this::historyText).toList();
        return new ReceiptView(
                record.id(), record.roomId(), record.date(), record.startMinute(),
                record.endMinute() - record.startMinute(), record.people(), record.projector(),
                record.purpose(), record.status(), record.owner(), epoch(record.createdAt()),
                record.checkedAt() == null ? null : epoch(record.checkedAt()),
                record.reason(), history);
    }

    private String historyText(ReservationActionRecord action) {
        String label = switch (action.actionCode()) {
            case "SUBMIT" -> "提交预约";
            case "APPROVE" -> "审批通过";
            case "REJECT" -> "驳回预约";
            case "CANCEL", "ADMIN_CANCEL" -> "取消预约";
            case "CHECK_IN" -> "到场核销";
            case "EXPIRE" -> "审核超时释放";
            case "NO_SHOW" -> "超过宽限期爽约";
            case "COMPLETE" -> "使用完成";
            default -> action.actionCode();
        };
        return action.reason() == null || action.reason().isBlank()
                ? label : label + "：" + action.reason();
    }

    private BookingOutcome.Conflict bookingConflict(BookingRequest request,
                                                    ResourceRecord resource, Actor actor) {
        AvailabilityQuery query = new AvailabilityQuery(
                request.date(), request.start(), request.duration(), request.people(),
                request.projector(), resource.buildingCode());
        List<RoomView> alternatives = availability.search(query, actor).rooms()
                .stream()
                .filter(view -> !view.room().id().equals(request.roomId()))
                .filter(view -> containsFree(view, request.start(),
                        request.start() + request.duration()))
                .map(AvailabilityView::room)
                .limit(5)
                .toList();
        return new BookingOutcome.Conflict(request.start(),
                request.start() + request.duration(), alternatives);
    }

    private boolean containsFree(AvailabilityView view, int start, int end) {
        return view.segments().stream().anyMatch(segment ->
                "free".equals(segment.kind()) && segment.start() <= start && segment.end() >= end);
    }

    private void requireOpen(String resourceId, TimeSlots.Window window) {
        List<OpenRuleRecord> rules = resources.findRulesForDate(
                resourceId, window.date().getDayOfWeek().getValue());
        boolean covered = window.starts().stream().allMatch(slot -> rules.stream()
                .anyMatch(rule -> rule.startMinute() <= slot && slot < rule.endMinute()));
        if (!covered) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "预约时段不在场地开放时间内");
        }
    }

    private void validateBooking(BookingRequest request) {
        LocalDateTime start = request.date().atStartOfDay().plusMinutes(request.start());
        LocalDateTime current = LocalDateTime.now(clock).withSecond(0).withNano(0);
        if (start.isBefore(current)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不能预约已经过去的时段");
        }
        TimeSlots.Window window = request.window();
        if (window.end() - window.start() != request.duration()) {
            throw new BizException(ErrorCode.PARAM_TIME_SLOT);
        }
    }

    private void validateCheckInWindow(ReservationRecord record, LocalDateTime checkedAt,
                                       boolean backfill) {
        if (!record.date().equals(checkedAt.toLocalDate())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "核销时间与预约自然日不一致");
        }
        int minute = checkedAt.toLocalTime().getHour() * 60 + checkedAt.toLocalTime().getMinute();
        if (backfill) {
            if (minute < record.startMinute() || minute > record.endMinute()) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "补录时间必须落在预约使用区间内");
            }
            return;
        }
        int grace = settings.checkInGraceMinutes();
        if (minute < record.startMinute() || minute > record.startMinute() + grace) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "当前不在可核销时段 [" + record.startMinute() + ", "
                            + (record.startMinute() + grace) + "] 内");
        }
    }

    private List<ReservationRecord> futureActive(String resourceId) {
        return resources.findFutureActiveReservationIds(resourceId, LocalDate.now(clock)).stream()
                .map(reservations::findById)
                .filter(row -> row != null && ACTIVE_STATUSES.contains(row.status()))
                .toList();
    }

    private ReservationRecord requireReservation(String id) {
        ReservationRecord record = reservations.findById(id);
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        return record;
    }

    private ResourceRecord requireResource(String id) {
        ResourceRecord resource = resources.findById(id);
        if (resource == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        return resource;
    }

    private void requireStatus(ReservationRecord record, String status) {
        if (!status.equals(record.status())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "预约状态已从 " + status + " 变为 " + record.status());
        }
    }

    private ResourceAdminView resourceView(ResourceRecord resource) {
        return new ResourceAdminView(
                resource.id(), resource.roomId(), resource.number(), resource.name(),
                resource.location(), resource.capacity(), equipment(resource),
                resource.enabled(), resource.autoApprove(), resource.open(), resource.close());
    }

    private OpenRuleView ruleView(OpenRuleRecord rule) {
        return new OpenRuleView(rule.id(), rule.resourceId(), rule.weekday(),
                rule.startMinute(), rule.endMinute(), rule.enabled());
    }

    private List<String> equipment(ResourceRecord resource) {
        if (resource == null || resource.equipmentJson() == null) {
            return List.of();
        }
        try {
            return json.readValue(resource.equipmentJson(),
                    json.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (JsonProcessingException exception) {
            return List.of();
        }
    }

    private String businessNumber() {
        String date = LocalDate.now(clock).format(DAY);
        int code = 1000_0000 + RANDOM.nextInt(90_000_000);
        return "R" + date + "-" + code;
    }

    private String slotSpaceId(String reservationId) {
        ReservationRecord record = reservations.findById(reservationId);
        return resources.findById(record.resourceId()).roomId();
    }

    private TimeSlots.Window closureWindow(ClosureRequest request) {
        TimeSlots.Window window = TimeSlots.fromDuration(
                request.date(), request.start(), request.duration());
        return window;
    }

    private String closureSource(String resourceId, ClosureRequest request) {
        return "CLOSED:" + resourceId + ":" + request.date() + ":" + request.start() + ":"
                + (request.start() + request.duration());
    }

    private void validateWindow(int start, int end) {
        try {
            new TimeSlots.Window(LocalDate.now(clock), start, end);
        } catch (RuntimeException exception) {
            throw new BizException(ErrorCode.PARAM_TIME_SLOT);
        }
    }

    private ReservationRecord withStatus(ReservationRecord record, String status) {
        return new ReservationRecord(record.id(), record.accountId(), record.owner(),
                record.resourceId(), record.roomId(), record.bizNo(), record.date(),
                record.startMinute(), record.endMinute(), record.people(), record.projector(),
                record.purpose(), status, record.version(), record.reviewDeadline(),
                record.checkedAt(), record.createdAt(), record.buildingCode(), record.reason());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private Long epoch(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).toInstant().toEpochMilli();
    }

    private String writeJson(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new BizException(ErrorCode.SYS_INTERNAL);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String trimmed(String value) {
        return blankToNull(value);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private record CancelPayload(String reservationId, String reason) {
    }

    private record DecisionPayload(String reservationId, String action, String reason) {
    }
}
