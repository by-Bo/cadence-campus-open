package com.campus.modules.activity.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.activity.dto.ActivityExportView;
import com.campus.modules.activity.dto.ActivityRequest;
import com.campus.modules.activity.dto.ActivityView;
import com.campus.modules.activity.dto.MyActivityView;
import com.campus.modules.activity.dto.SignupView;
import com.campus.modules.activity.mapper.ActivityMapper;
import com.campus.modules.activity.model.ActivityRecord;
import com.campus.modules.activity.model.SignupRecord;
import com.campus.modules.reservation.service.IdempotencyService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityServiceImpl implements ActivityService {
    private static final ZoneId ZONE = CampusConstants.CAMPUS_ZONE;
    private static final Set<String> STATUSES =
            Set.of("DRAFT", "PUBLISHED", "CANCELLED", "COMPLETED");
    private final ActivityMapper mapper;
    private final ActivityActorResolver actors;
    private final ActivityAccess access;
    private final IdempotencyService idempotency;
    private final Clock clock;

    public ActivityServiceImpl(ActivityMapper mapper, ActivityActorResolver actors,
                               ActivityAccess access, IdempotencyService idempotency,
                               Clock clock) {
        this.mapper = mapper;
        this.actors = actors;
        this.access = access;
        this.idempotency = idempotency;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ActivityView> mobileActivities(PageQuery page, LocalDate date, Actor actor) {
        LocalDateTime from = date == null
                ? LocalDateTime.now(clock) : date.atStartOfDay();
        LocalDateTime through = date == null ? null : date.plusDays(1).atStartOfDay();
        List<ActivityView> items = mapper.findPage(
                        "PUBLISHED", from, through, actor.accountId(), page.offset(), page.size())
                .stream().map(this::view).toList();
        long total = mapper.countPage("PUBLISHED", from, through);
        return PageResult.of(items, total, page);
    }

    @Override
    @Transactional(readOnly = true)
    public ActivityView mobileActivity(String activityId, Actor actor) {
        ActivityRecord record = mapper.findById(activityId, actor.accountId());
        if (record == null || !"PUBLISHED".equals(record.status())) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        return view(record);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<MyActivityView> myActivities(PageQuery page, Actor actor) {
        List<MyActivityView> items = mapper.findMine(
                        actor.accountId(), page.offset(), page.size())
                .stream().map(record -> new MyActivityView(view(record), signup(record)))
                .toList();
        return PageResult.of(items, mapper.countMine(actor.accountId()), page);
    }

    @Override
    @Transactional
    public SignupView signup(String activityId, String idempotencyKey) {
        Actor actor = actors.requireActor();
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "ACTIVITY_SIGNUP", idempotencyKey, new ActivityPayload(activityId));
        if (claim.existingSnapshot() != null) {
            return idempotency.read(claim.existingSnapshot(), SignupView.class);
        }
        ActivityRecord activity = mapper.lockById(activityId);
        if (activity == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        if (!"PUBLISHED".equals(activity.status())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "活动当前未开放报名");
        }
        if (!LocalDateTime.now(clock).isBefore(activity.startsAt())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "活动已经开始");
        }
        SignupRecord active = mapper.findActiveSignupForUpdate(activityId, actor.accountId());
        if (active != null) {
            SignupView existing = view(active);
            idempotency.finish(claim, actor, existing);
            return existing;
        }
        if (activity.remainQuota() <= 0 || mapper.decrementQuota(activityId, activity.version()) != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "活动名额已满");
        }
        String signupId = Ids.next();
        mapper.insertSignup(new SignupRecord(signupId, activityId, actor.accountId(), null,
                "ACTIVE", null, null, null), actor.accountId());
        SignupRecord created = mapper.findActiveSignupForUpdate(activityId, actor.accountId());
        SignupView result = view(created);
        idempotency.finish(claim, actor, result);
        return result;
    }

    @Override
    @Transactional
    public SignupView cancelSignup(String activityId, String idempotencyKey) {
        Actor actor = actors.requireActor();
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "ACTIVITY_CANCEL", idempotencyKey, new ActivityPayload(activityId));
        if (claim.existingSnapshot() != null) {
            return idempotency.read(claim.existingSnapshot(), SignupView.class);
        }
        ActivityRecord activity = mapper.lockById(activityId);
        if (activity == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        SignupRecord signup = mapper.findActiveSignupForUpdate(activityId, actor.accountId());
        if (signup == null) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "没有可取消的有效报名");
        }
        if (mapper.cancelSignup(signup.id(), actor.accountId()) != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
        }
        mapper.incrementQuota(activityId);
        SignupRecord cancelled = mapper.findSignupForUpdate(signup.id());
        SignupView result = view(cancelled);
        idempotency.finish(claim, actor, result);
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ActivityView> adminActivities(PageQuery page, String status, Actor actor) {
        access.requireManage(actor);
        String normalized = status == null || status.isBlank()
                ? null : status.toUpperCase(Locale.ROOT);
        List<ActivityView> items = mapper.findPage(
                        normalized, null, null, actor.accountId(), page.offset(), page.size())
                .stream().map(this::view).toList();
        return PageResult.of(items, mapper.countPage(normalized, null, null), page);
    }

    @Override
    @Transactional(readOnly = true)
    public ActivityView adminActivity(String activityId, Actor actor) {
        access.requireManage(actor);
        ActivityRecord record = mapper.findById(activityId, actor.accountId());
        if (record == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        return view(record);
    }

    @Override
    @Transactional
    public ActivityView create(ActivityRequest request, Actor actor) {
        access.requireManage(actor);
        ActivityRecord draft = toDraft(Ids.next(), request, 0, "DRAFT");
        mapper.insert(draft, actor.accountId());
        return view(mapper.findById(draft.id(), actor.accountId()));
    }

    @Override
    @Transactional
    public ActivityView update(String activityId, ActivityRequest request, Actor actor) {
        access.requireManage(actor);
        ActivityRecord existing = mapper.lockById(activityId);
        if (existing == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        ActivityRecord draft = toDraft(
                activityId, request, existing.version(), existing.status());
        int sold = existing.quota() - existing.remainQuota();
        if (draft.quota() < sold) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE,
                    "名额不能小于已有效报名人数");
        }
        ActivityRecord changed = new ActivityRecord(existing.id(), draft.title(),
                draft.spaceId(), draft.startsAt(), draft.endsAt(), draft.quota(),
                draft.quota() - sold, draft.status(), existing.version(), existing.createdAt(),
                existing.signupId(), existing.signupStatus(), existing.signupCheckedAt());
        if (mapper.update(changed, actor.accountId()) != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
        }
        return view(mapper.findById(activityId, actor.accountId()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<SignupView> signups(String activityId, PageQuery page, String status,
                                          Actor actor) {
        access.requireManage(actor);
        if (mapper.findById(activityId, actor.accountId()) == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        String normalized = status == null || status.isBlank()
                ? null : status.toUpperCase(Locale.ROOT);
        List<SignupView> items = mapper.findSignups(activityId, normalized,
                        page.offset(), page.size())
                .stream().map(this::view).toList();
        return PageResult.of(items, mapper.countSignups(activityId, normalized), page);
    }

    @Override
    @Transactional
    public SignupView checkIn(String activityId, String signupId, String idempotencyKey) {
        Actor actor = actors.requireActor();
        access.requireManage(actor);
        IdempotencyService.Claim claim = idempotency.claim(
                actor, "ACTIVITY_CHECK_IN", idempotencyKey,
                new CheckInPayload(activityId, signupId));
        if (claim.existingSnapshot() != null) {
            return idempotency.read(claim.existingSnapshot(), SignupView.class);
        }
        ActivityRecord activity = mapper.lockById(activityId);
        if (activity == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        if (!"PUBLISHED".equals(activity.status())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "活动当前未开放签到");
        }
        SignupRecord signup = mapper.findSignupForUpdate(signupId);
        if (signup == null || !activityId.equals(signup.activityId())) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        if (signup.checkedAt() != null) {
            SignupView result = view(signup);
            idempotency.finish(claim, actor, result);
            return result;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isBefore(activity.startsAt().minusMinutes(30))
                || now.isAfter(activity.endsAt())) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE, "当前不在活动签到时段");
        }
        if (mapper.checkInSignup(signupId, now, actor.accountId()) != 1) {
            throw new BizException(ErrorCode.BIZ_CONFLICT_STATE);
        }
        SignupView result = view(mapper.findSignupForUpdate(signupId));
        idempotency.finish(claim, actor, result);
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public ActivityExportView exportSignups(String activityId, Actor actor) {
        access.requireManage(actor);
        ActivityRecord activity = mapper.findById(activityId, actor.accountId());
        if (activity == null) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND);
        }
        StringBuilder csv = new StringBuilder("报名编号,活动编号,账号,姓名,状态,报名时间,签到时间\r\n");
        for (SignupRecord signup : mapper.findSignupsForExport(activityId)) {
            csv.append(csv(signup.id())).append(',')
                    .append(csv(signup.activityId())).append(',')
                    .append(csv(signup.accountId())).append(',')
                    .append(csv(signup.owner())).append(',')
                    .append(csv(signup.status())).append(',')
                    .append(csv(epoch(signup.createdAt()))).append(',')
                    .append(csv(epoch(signup.checkedAt()))).append("\r\n");
        }
        return new ActivityExportView(
                "activity-" + activityId + "-signups.csv", "text/csv;charset=UTF-8",
                csv.toString());
    }

    private ActivityRecord toDraft(String id, ActivityRequest request, int version,
                                   String fallbackStatus) {
        if (request.startsAt() >= request.endsAt()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "活动结束时间必须晚于开始时间");
        }
        String status = request.status() == null || request.status().isBlank()
                ? fallbackStatus : request.status().toUpperCase(Locale.ROOT);
        if (!STATUSES.contains(status)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "活动状态不合法");
        }
        return new ActivityRecord(id, request.title().trim(), blankToNull(request.spaceId()),
                Instant.ofEpochMilli(request.startsAt()).atZone(ZONE).toLocalDateTime(),
                Instant.ofEpochMilli(request.endsAt()).atZone(ZONE).toLocalDateTime(),
                request.quota(), request.quota(), status, version, null,
                null, null, null);
    }

    private ActivityView view(ActivityRecord record) {
        return new ActivityView(record.id(), record.title(), record.spaceId(),
                localEpoch(record.startsAt()), localEpoch(record.endsAt()),
                record.quota(), record.remainQuota(), record.status(), record.version(),
                localEpoch(record.createdAt()), signup(record));
    }

    private SignupView signup(ActivityRecord record) {
        if (record.signupId() == null) {
            return null;
        }
        return new SignupView(record.signupId(), record.id(), null, null,
                record.signupStatus(), null, null, epoch(record.signupCheckedAt()));
    }

    private SignupView view(SignupRecord record) {
        return new SignupView(record.id(), record.activityId(), record.accountId(),
                record.owner(), record.status(), epoch(record.createdAt()),
                epoch(record.cancelledAt()), epoch(record.checkedAt()));
    }

    private long localEpoch(LocalDateTime value) {
        return value.atZone(ZONE).toInstant().toEpochMilli();
    }

    private Long epoch(LocalDateTime value) {
        return value == null ? null : localEpoch(value);
    }

    private String csv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record ActivityPayload(String activityId) {
    }

    private record CheckInPayload(String activityId, String signupId) {
    }
}
