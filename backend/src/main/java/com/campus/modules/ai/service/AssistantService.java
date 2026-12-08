package com.campus.modules.ai.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.aop.ActorAccess;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.academic.dto.ScheduleImportDtos.ChangeRequestView;
import com.campus.modules.academic.dto.TimetableView;
import com.campus.modules.academic.model.Semester;
import com.campus.modules.academic.service.SemesterService;
import com.campus.modules.academic.service.TeacherScheduleImportService;
import com.campus.modules.academic.service.TimetableService;
import com.campus.modules.activity.dto.ActivityView;
import com.campus.modules.activity.dto.MyActivityView;
import com.campus.modules.activity.service.ActivityService;
import com.campus.modules.ai.dto.*;
import com.campus.modules.ai.dto.AssistantActionDtos.*;
import com.campus.modules.ai.dto.AssistantQuery.Slots;
import com.campus.modules.ai.engine.*;
import com.campus.modules.ai.engine.ConversationState.ContextSnapshot;
import com.campus.modules.ai.mapper.AiMapper;
import com.campus.modules.leave.dto.LeaveSummary;
import com.campus.modules.leave.service.LeaveService;
import com.campus.modules.portal.service.GuideReadService.GuideSection;
import com.campus.modules.portal.service.PortalService;
import com.campus.modules.repair.model.RepairModels;
import com.campus.modules.repair.service.impl.RepairService;
import com.campus.modules.reservation.dto.*;
import com.campus.modules.reservation.service.ReservationService;
import com.campus.modules.reservation.service.RoomAvailabilityService;
import com.campus.modules.space.service.SpaceReadService;
import com.campus.modules.space.service.SpaceReadService.SpaceSummary;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class AssistantService {
    private static final DateTimeFormatter TIMETABLE_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd（EEE）", Locale.SIMPLIFIED_CHINESE);
    private static final DateTimeFormatter DT_SHORT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final ActorAccess actors;
    private final KnowledgeService knowledge;
    private final ModelGateway model;
    private final ConversationState memory;
    private final ObjectProvider<RoomAvailabilityService> rooms;
    private final ObjectProvider<ReservationService> reservations;
    private final ObjectProvider<TimetableService> timetables;
    private final ObjectProvider<SemesterService> semesters;
    private final ObjectProvider<TeacherScheduleImportService> scheduleImports;
    private final ObjectProvider<RepairService> repairs;
    private final ObjectProvider<LeaveService> leaves;
    private final ObjectProvider<ActivityService> activities;
    private final ObjectProvider<SpaceReadService> spaces;
    private final AssistantActionExecutor actionExecutor;
    private final AiMapper mapper;
    private final ObjectMapper json;

    public AssistantService(ActorAccess actors,
                            KnowledgeService knowledge,
                            ModelGateway model,
                            ConversationState memory,
                            ObjectProvider<RoomAvailabilityService> rooms,
                            ObjectProvider<ReservationService> reservations,
                            ObjectProvider<TimetableService> timetables,
                            ObjectProvider<SemesterService> semesters,
                            ObjectProvider<TeacherScheduleImportService> scheduleImports,
                            ObjectProvider<RepairService> repairs,
                            ObjectProvider<LeaveService> leaves,
                            ObjectProvider<ActivityService> activities,
                            ObjectProvider<SpaceReadService> spaces,
                            AssistantActionExecutor actionExecutor,
                            AiMapper mapper,
                            ObjectMapper json) {
        this.actors = actors;
        this.knowledge = knowledge;
        this.model = model;
        this.memory = memory;
        this.rooms = rooms;
        this.reservations = reservations;
        this.timetables = timetables;
        this.semesters = semesters;
        this.scheduleImports = scheduleImports;
        this.repairs = repairs;
        this.leaves = leaves;
        this.activities = activities;
        this.spaces = spaces;
        this.actionExecutor = actionExecutor;
        this.mapper = mapper;
        this.json = json;
    }

    public AssistantView query(AssistantQuery input) {
        return queryAt(input, actors.require(), LocalDateTime.now(PortalService.ZONE));
    }

    /** Deterministic clock entry point for the evaluation suite; actor must come from validated runtime context or test fixture. */
    public AssistantView queryAt(AssistantQuery input, Actor actor, LocalDateTime now) {
        return queryAt(input, actor, now, this.model, null);
    }

    AssistantView queryAt(AssistantQuery input, Actor actor, LocalDateTime now,
                          ModelGateway activeModel, RoomAvailabilityService activeRooms) {
        if (input.sessionId() == null || !input.sessionId().matches("[A-Za-z0-9_-]{1,64}")
                || input.question() == null || input.question().isBlank() || input.question().length() > 2000) {
            throw new BizException(ErrorCode.PARAM_INVALID);
        }
        final String q = input.question().trim();
        boolean privateQuestion = PrivacyFilter.sensitive(q)
                || q.matches("(?s).*(我的请假|我请假|我要请假|帮我请假|我的病假|病假条|医疗|诊断|诊断书|私人|个人资料|我的分数|考了多少分|考了[0-9一二三四五六七八九十]+分).*");
        String safe = privateQuestion ? "[REDACTED_SENSITIVE_TEXT]" : PrivacyFilter.redact(q);
        String context = AssistantActionExecutor.contextKey(actor, input.sessionId());
        ContextSnapshot snap = memory.readSnapshot(context);
        Slots existing = snap == null ? null : snap.slots();
        Slots parsed = SlotRules.parse(q, now.toLocalDate());

        if (input.overrides() == null && PortalIntentRules.isConversationCancel(q)) {
            return cancelConversation(input, actor, safe, privateQuestion);
        }

        if (input.overrides() == null && PortalIntentRules.isProgressQueryIntent(q)) {
            return handleProgressQuery(input, actor, now, safe, privateQuestion);
        }

        // 1. 教师课表上传入口
        if (input.overrides() == null && PortalIntentRules.isScheduleImportIntent(q)) {
            return handleScheduleImport(input, actor, now, safe, privateQuestion);
        }

        if (input.overrides() == null && PortalIntentRules.isAttendancePublishIntent(q)) {
            return handleAttendancePublish(input, actor, now, safe, privateQuestion);
        }

        // 2. 查本人课表
        if (input.overrides() == null && PortalIntentRules.isTimetableQueryIntent(q)) {
            return handleTimetableQuery(input, actor, now, safe, privateQuestion);
        }

        // 4. 在已有活动列表上下文中通过序号报名（如「报名第二个」）
        if (input.overrides() == null && snap != null && "ACTIVITY_LIST".equals(snap.activeIntent())
                && !snap.lastActivities().isEmpty() && PortalIntentRules.parseOrdinalSelection(q) != null
                && !q.contains("间") && !q.contains("教室")) {
            return handleActivityOrdinalSelect(input, actor, now, safe, privateQuestion, snap);
        }

        // 5. 校园活动查询 / 报名
        if (input.overrides() == null && PortalIntentRules.isActivityIntent(q)) {
            return handleActivityQuery(input, actor, now, safe, privateQuestion, context);
        }

        // 6. 报修申请（首轮或补全地点/故障的多轮追问）
        if (input.overrides() == null && PortalIntentRules.isRepairCreateIntent(q)) {
            return handleRepairCreate(input, actor, now, safe, privateQuestion, context, snap);
        }

        // 7. 请假申请（本地规则解析，不外发外部模型）
        if (input.overrides() == null && PortalIntentRules.isLeaveCreateIntent(q)) {
            return handleLeaveCreate(input, actor, now, safe, context, snap);
        }

        RoomBrowse.Selection roomSelection = input.overrides() == null ? RoomBrowse.parse(q) : null;
        if (input.overrides() == null && snap != null && "ROOM_SEARCH".equals(snap.activeIntent())) {
            if (roomSelection != null) {
                return executeImmediateRoomSearch(input, actor, now, activeRooms, safe, privateQuestion,
                        context, roomSelection.applyBuilding(snap.slots()), "ROOM_SEARCH", roomSelection);
            }
            if (!snap.lastRooms().isEmpty()) {
                Integer ordinal = PortalIntentRules.parseOrdinalSelection(q);
                String roomRef = PortalIntentRules.parseRoomRefSelection(q);
                if (ordinal != null || roomRef != null) {
                    return handleRoomSelectFromSnapshot(input, actor, safe, privateQuestion, snap, ordinal, roomRef);
                }
            }
            if (PortalIntentRules.isRoomFilterRefine(q) && SlotRules.hasUpdates(parsed)) {
                Slots refined = SlotRules.merge(snap.slots(), parsed);
                return executeImmediateRoomSearch(input, actor, now, activeRooms, safe, privateQuestion,
                        context, refined, "ROOM_SEARCH", null);
            }
        }

        if (input.overrides() == null && (PortalIntentRules.isQuickFreeRoomQuery(q, parsed)
                || roomSelection != null && q.contains("空教室"))) {
            Slots preferences = roomSelection == null ? parsed : roomSelection.applyBuilding(parsed);
            return executeImmediateRoomSearch(input, actor, now, activeRooms, safe, privateQuestion,
                    context, currentRoomSlots(now, preferences), "ROOM_SEARCH", roomSelection);
        }

        boolean roomNeed = PortalIntentRules.isRoomNeed(q);
        boolean defaultDuration = input.overrides() == null && PortalIntentRules.isDirectBookWithDefaultDuration(q, parsed);
        Slots directSlots = defaultDuration ? SlotRules.merge(parsed, new Slots(null, null, 60, null, null, null)) : parsed;
        if (input.overrides() == null && (roomNeed || defaultDuration)
                && directSlots.start() != null && SlotRules.missing(directSlots) == null) {
            return executeImmediateRoomSearch(input, actor, now, activeRooms, safe, privateQuestion,
                    context, directSlots, "ROOM_BOOKING", null);
        }

        if (input.overrides() == null && snap != null && "LEAVE_CREATE".equals(snap.activeIntent())
                && !roomNeed && !PortalIntentRules.isPolicyQuestion(q) && !SlotRules.bookingIntent(q)) {
            return handleLeaveCreate(input, actor, now, safe, context, snap);
        }

        if (input.overrides() == null && snap != null && "REPAIR_CREATE".equals(snap.activeIntent())
                && !roomNeed && !PortalIntentRules.isPolicyQuestion(q) && !SlotRules.bookingIntent(q)) {
            var repair = PortalIntentRules.parseRepair(q);
            if (repair.roomKeyword() != null || repair.buildingCode() != null
                    || (snap.draftFields().containsKey("spaceId") && !q.endsWith("？") && !q.endsWith("?"))) {
                return handleRepairCreate(input, actor, now, safe, privateQuestion, context, snap);
            }
        }

        if (input.overrides() == null && !roomNeed && !privateQuestion && !PortalIntentRules.isPolicyQuestion(q)
                && !q.matches("(?s).*(请假|身体不适|生病|就医|宿舍|寝室|家里|家中|隐私|成绩|密码).*")) {
            ModelGateway.Understanding meaning = activeModel.understand(safe, now.toLocalDate(),
                    snap == null ? null : snap.activeIntent(), existing);
            if (meaning != null) {
                AssistantView routed = routeUnderstood(input, actor, now, activeRooms, safe, context, snap, parsed, meaning);
                if (routed != null) return routed;
            }
        }
        return handleLegacyBookingAndPolicy(input, actor, now, activeModel, activeRooms,
                q, safe, privateQuestion, context, existing, parsed, roomNeed);
    }

    private AssistantView routeUnderstood(AssistantQuery input, Actor actor, LocalDateTime now,
                                          RoomAvailabilityService activeRooms, String safe, String context,
                                          ContextSnapshot snapshot, Slots local, ModelGateway.Understanding meaning) {
        return switch (meaning.intent()) {
            case CANCEL -> cancelConversation(input, actor, safe, false);
            case PROGRESS -> handleProgressQuery(input, actor, now, safe, false);
            case UPLOAD -> handleScheduleImport(input, actor, now, safe, false);
            case TIMETABLE -> handleTimetableQuery(input, actor, now, safe, false);
            case REPAIR -> handleRepairCreate(input, actor, now, safe, false, context, snapshot);
            case ACTIVITY -> handleActivityQuery(input, actor, now, safe, false, context);
            case ROOM_SEARCH, ROOM_BOOK, ROOM_REFINE -> {
                Slots changes = SlotRules.merge(SlotRules.valid(meaning.changes(), now.toLocalDate()), local);
                boolean refine = meaning.intent() == ModelGateway.Intent.ROOM_REFINE;
                Slots slots = refine && snapshot != null ? SlotRules.merge(snapshot.slots(), changes) : changes;
                boolean quick = meaning.intent() == ModelGateway.Intent.ROOM_SEARCH && slots.start() == null
                        && (slots.date() == null || slots.date().equals(now.toLocalDate()));
                if (quick) slots = currentRoomSlots(now, slots);
                else if (slots.date() != null && slots.start() != null && slots.duration() == null) {
                    slots = SlotRules.merge(slots, new Slots(null, null, 60, null, null, null));
                }
                if (slots.date() == null || slots.start() == null || slots.duration() == null
                        || slots.start() + slots.duration() > 1440 || (refine && !SlotRules.hasUpdates(changes))) yield null;
                yield executeImmediateRoomSearch(input, actor, now, activeRooms, safe, false, context, slots,
                        meaning.intent() == ModelGateway.Intent.ROOM_BOOK ? "ROOM_BOOKING" : "ROOM_SEARCH", null);
            }
            case HELP, UNKNOWN -> null;
        };
    }

    private AssistantView cancelConversation(AssistantQuery input, Actor actor, String safe, boolean privateQuestion) {
        actionExecutor.cancelConversation(actor, input.sessionId());
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(), null, null,
                        "已结束当前办理，已提交的业务可在进度里查看。", null, List.of(),
                        "CANCEL", null, null, List.of(), List.of(), List.of()));
    }

    private static Slots currentRoomSlots(LocalDateTime now, Slots preferences) {
        int start = ceilTo5Minutes(now.toLocalTime());
        LocalDate date = now.toLocalDate();
        if (start >= 1380) {
            date = date.plusDays(1);
            start = 480;
        }
        return new Slots(date, start, preferences.duration() == null ? 60 : preferences.duration(),
                preferences.people() == null ? 1 : preferences.people(), preferences.projector(), preferences.building());
    }

    // ------------------------------------------------------------------ 各办事技能实现

    private AssistantView handleAttendancePublish(AssistantQuery input, Actor actor, LocalDateTime now,
                                                   String safe, boolean privateQuestion) {
        boolean teacher = "teacher".equals(actor.role());
        LocalDate date = PortalIntentRules.parseTimetableFilter(input.question(), now.toLocalDate()).date();
        UiDirective directive = teacher ? new UiDirective("OPEN_ATTENDANCE_PUBLISH", "选择课次并发布",
                null, null, null, Map.of("date", date.toString())) : null;
        String answer = teacher ? "请从你的教学课表选择课次，核对签到时段后发布考勤。"
                : "任课教师可以发布考勤。学生可在「考勤与签到」查看自己的签到任务。";
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        null, null, answer, null, List.of(), "ATTENDANCE_PUBLISH", null, directive,
                        List.of(), List.of(), List.of()));
    }

    private AssistantView handleScheduleImport(AssistantQuery input, Actor actor, LocalDateTime now,
                                               String safe, boolean privateQuestion) {
        boolean canImport = actor.permissions().contains("academic:teaching") || TeacherScheduleImportService.canManage(actor);
        if (!canImport) {
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            null, null, "课表上传仅对任课教师或教务管理员开放。如需查看个人课表，可以直接问我「我明天第一节在哪？」。",
                            null, List.of(), "SCHEDULE_IMPORT", null, null, List.of(), List.of(), List.of()));
        }
        Optional<Semester> activeSem = semesters.getIfAvailable() == null
                ? Optional.empty() : semesters.getIfAvailable().findActiveOnDate(now.toLocalDate());
        Map<String, Object> meta = new LinkedHashMap<>();
        if (activeSem.isPresent()) {
            meta.put("semesterId", activeSem.get().getId());
            meta.put("semesterName", activeSem.get().getName());
            meta.put("semesterCode", activeSem.get().getSemesterCode());
        }
        meta.put("accept", ".xlsx,.xls");
        UiDirective directive = new UiDirective(
                "OPEN_FILE_PICKER",
                "上传课表 Excel（支持冲突预检与权限分流）",
                "选择 Excel 课表文件后，系统会预览导入范围、标出教师/教室/教学班时间冲突，并按学校权限规则判定直接导入或提交教务审核。",
                "/api/mobile/schedules/import/preview",
                "/api/mobile/schedules/import/template",
                meta
        );
        String answer = "已为您打开课表上传入口。"
                + (activeSem.isPresent() ? "当前默认学期：" + activeSem.get().getName() + "。" : "")
                + "请选择 Excel 文件，系统将先预览导入范围与时间冲突，经您确认后再按学校权限规则导入或提交教务审核。";
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, answer, null, List.of(),
                        "SCHEDULE_IMPORT", null, directive, List.of(), List.of(), List.of()));
    }

    private AssistantView handleTimetableQuery(AssistantQuery input, Actor actor, LocalDateTime now,
                                               String safe, boolean privateQuestion) {
        TimetableService ttSvc = timetables.getIfAvailable();
        SemesterService semSvc = semesters.getIfAvailable();
        if (ttSvc == null || semSvc == null) {
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("DEGRADED", SlotRules.empty(), null, List.of(), List.of(),
                            null, null, "课表服务暂不可用，请稍后再试。", null,
                            List.of("课表服务暂不可用"), "TIMETABLE_QUERY", null, null, List.of(), List.of(), List.of()));
        }
        PortalIntentRules.TimetableFilter filter = PortalIntentRules.parseTimetableFilter(input.question(), now.toLocalDate());
        Optional<Semester> semOpt = semSvc.findActiveOnDate(filter.date());
        if (semOpt.isEmpty()) {
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            System.currentTimeMillis(), null, filter.date().format(TIMETABLE_DATE) + "不在已启用的学期内，暂无法查询这一天的课表。",
                            null, List.of(), "TIMETABLE_QUERY", null, null, List.of(), List.of(), List.of()));
        }
        Semester semester = semOpt.get();
        int week = semSvc.weekOf(semester, filter.date());

        boolean isTeacher = "teacher".equals(actor.role()) || (actor.permissions().contains("academic:teaching") && !actor.permissions().contains("academic:self"));
        boolean isStudent = "student".equals(actor.role()) || actor.permissions().contains("academic:self");
        if (!isTeacher && !isStudent) {
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            System.currentTimeMillis(), null, "当前身份不是学生或任课教师，无个人课表记录。请切换师生身份后再查。",
                            null, List.of(), "TIMETABLE_QUERY", null, null, List.of(), List.of(), List.of()));
        }

        List<TimetableView> semesterRows = isTeacher
                ? ttSvc.teacherTimetable(actor.accountId(), semester.getId(), null)
                : ttSvc.studentTimetable(actor.accountId(), semester.getId(), null);
        LocalDate first = filter.wholeWeek() ? filter.date().with(DayOfWeek.MONDAY) : filter.date();
        LocalDate last = filter.wholeWeek() ? first.plusDays(6) : first;

        List<TimetableView> matched = semesterRows.stream()
                .filter(item -> !item.bizDate().isBefore(first) && !item.bizDate().isAfter(last))
                .filter(item -> filter.periodNo() == null || Objects.equals(filter.periodNo(), item.periodNo()))
                .sorted(Comparator.comparing(TimetableView::bizDate).thenComparing(TimetableView::startTime))
                .toList();

        List<TimetableCard> cards = matched.stream().map(v -> new TimetableCard(
                v.scheduleId(), v.bizDate(), v.week(), v.weekday(), v.periodNo(), v.periodName(),
                v.startTime().toString().substring(0, 5), v.endTime().toString().substring(0, 5),
                v.courseName(), v.classCode(), v.teacherName(),
                v.roomName() != null ? v.roomName() : v.roomCode()
        )).toList();

        String dateLabel = filter.wholeWeek()
                ? first + " 至 " + last + (week > 0 ? "（第 " + week + " 教学周）" : "")
                : filter.date().format(TIMETABLE_DATE);
        String periodLabel = filter.periodNo() == null ? "" : (" 第 " + filter.periodNo() + " 节");
        String answer;
        if (cards.isEmpty()) {
            answer = dateLabel + periodLabel + "未查到你的课程。"
                    + (semesterRows.isEmpty()
                    ? "你的账号在「" + semester.getName() + "」也没有可查课次，请核对选课关联。"
                    : "你的账号本学期有 " + semesterRows.size() + " 节已排课程，可打开课表查看其他日期。");
        } else if (cards.size() == 1) {
            TimetableCard c = cards.get(0);
            answer = dateLabel + periodLabel + "是《" + c.courseName() + "》，时间 "
                    + c.startTime() + "–" + c.endTime() + "，地点 " + c.roomName()
                    + (c.teacherName() != null ? "（" + c.teacherName() + "）" : "") + "。";
        } else {
            answer = "为您查到 " + dateLabel + periodLabel + " 共 " + cards.size() + " 节课程，详情如下：";
        }

        UiDirective timetableLink = new UiDirective("OPEN_TIMETABLE", "查看我的课表", null, "/p/M09", null,
                Map.of("date", first.toString(), "semesterId", semester.getId()));
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, answer, null, List.of(),
                        "TIMETABLE_QUERY", null, timetableLink, cards, List.of(), List.of()));
    }

    private AssistantView handleProgressQuery(AssistantQuery input, Actor actor, LocalDateTime now,
                                              String safe, boolean privateQuestion) {
        String domain = PortalIntentRules.parseProgressDomain(input.question());
        List<ProgressCard> items = new ArrayList<>();
        PageQuery top5 = new PageQuery(1, 5);

        if (domain == null || "REPAIR".equals(domain)) {
            RepairService svc = repairs.getIfAvailable();
            if (svc != null && Set.of("student", "teacher").contains(actor.role())) {
                PageResult<RepairModels.View> res = svc.mine(top5, null, actor);
                for (RepairModels.View r : res.items()) {
                    String loc = r.spaceName() != null ? r.spaceName() : r.spaceCode();
                    items.add(new ProgressCard("REPAIR", "报修工单", r.id(),
                            (loc == null ? "校园报修" : loc) + " · " + AssistantActionExecutor.categoryLabel(r.categoryCode()),
                            r.status(), AssistantActionExecutor.repairStatusLabel(r.status()),
                            r.description(), formatEpoch(r.createdAt()), "/p/M20?id=" + r.id()));
                }
            }
        }
        if (domain == null || "LEAVE".equals(domain)) {
            LeaveService svc = leaves.getIfAvailable();
            if (svc != null && "student".equals(actor.role())) {
                PageResult<LeaveSummary> res = svc.ownPage(actor, top5, null);
                for (LeaveSummary l : res.items()) {
                    items.add(new ProgressCard("LEAVE", "请假申请", l.id(),
                            "请假：" + l.reason(), l.status(), l.statusLabel(),
                            formatEpoch(l.startsAt()) + " 至 " + formatEpoch(l.endsAt()),
                            formatEpoch(l.startsAt()), "/p/M16?id=" + l.id()));
                }
            }
        }
        if (domain == null || "RESERVATION".equals(domain)) {
            ReservationService svc = reservations.getIfAvailable();
            if (svc != null) {
                PageResult<ReceiptView> res = svc.ownReservations(top5, null, actor);
                for (ReceiptView r : res.items()) {
                    items.add(new ProgressCard("RESERVATION", "教室预约", r.id(),
                            r.roomId() + " · " + r.purpose(), r.status(),
                            AssistantActionExecutor.reservationStatusLabel(r.status()),
                            r.date() + " " + AssistantActionExecutor.formatMinutes(r.start())
                                    + "–" + AssistantActionExecutor.formatMinutes(r.start() + r.duration()),
                            r.date().toString(), "/p/M25?id=" + r.id()));
                }
            }
        }
        if (domain == null || "ACTIVITY".equals(domain)) {
            ActivityService svc = activities.getIfAvailable();
            if (svc != null) {
                PageResult<MyActivityView> res = svc.myActivities(top5, actor);
                for (MyActivityView m : res.items()) {
                    items.add(new ProgressCard("ACTIVITY", "校园活动", m.signup().id(),
                            m.activity().title(), m.signup().status(),
                            "CANCELLED".equalsIgnoreCase(m.signup().status()) ? "已取消" : "已报名",
                            m.activity().spaceId() == null ? "校内场地" : m.activity().spaceId(),
                            formatEpoch(m.activity().startsAt()), "/p/M28"));
                }
            }
        }
        if (domain == null || "SCHEDULE_IMPORT".equals(domain)) {
            TeacherScheduleImportService svc = scheduleImports.getIfAvailable();
            if (svc != null && (actor.permissions().contains("academic:teaching") || "teacher".equals(actor.role()))) {
                PageResult<ChangeRequestView> res = svc.myRequests(actor, top5);
                for (ChangeRequestView c : res.items()) {
                    items.add(new ProgressCard("SCHEDULE_IMPORT", "课表审核", c.id(),
                            (c.semesterName() == null ? "课表导入" : c.semesterName()) + " 变更申请",
                            c.status(), c.statusLabel(), c.summary(),
                            c.createdAt() == null ? "" : c.createdAt().format(DT_SHORT), "/p/M09"));
                }
            }
        }

        String answer = items.isEmpty()
                ? "暂未查到您近期的相关办事记录。"
                : "为您查到 " + items.size() + " 条最新办事进度：";
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, answer, null, List.of(),
                        "PROGRESS_QUERY", null, null, List.of(), List.of(), items));
    }

    private AssistantView handleRepairCreate(AssistantQuery input, Actor actor, LocalDateTime now,
                                             String safe, boolean privateQuestion,
                                             String context, ContextSnapshot snap) {
        if (!Set.of("student", "teacher").contains(actor.role())) {
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            System.currentTimeMillis(), null, "当前身份不支持提交师生报修，请切换为学生或教师账号。",
                            null, List.of(), "REPAIR_CREATE", null, null, List.of(), List.of(), List.of()));
        }
        Map<String, Object> merged = new LinkedHashMap<>(snap != null && "REPAIR_CREATE".equals(snap.activeIntent())
                ? snap.draftFields() : Map.of());
        PortalIntentRules.RepairExtract ext = PortalIntentRules.parseRepair(input.question());
        if (ext.buildingCode() != null) merged.put("buildingCode", ext.buildingCode());
        if (ext.roomKeyword() != null) merged.put("roomKeyword", ext.roomKeyword());
        if (ext.categoryCode() != null && (!"GENERAL".equals(ext.categoryCode()) || !merged.containsKey("categoryCode"))) {
            merged.put("categoryCode", ext.categoryCode());
        }
        if (ext.description() != null && !ext.description().isBlank()) {
            // 如果之前已有描述，而本次仅补充了房间号，不要覆盖故障描述
            String prevDesc = merged.get("description") == null ? "" : String.valueOf(merged.get("description"));
            boolean looksOnlyLocation = ext.description().matches("^(三教|四教|3教|4教|T[0-9]+)?[-\\s]*\\d{3,4}$");
            if (prevDesc.isBlank() || !looksOnlyLocation) {
                merged.put("description", ext.description());
            }
        }

        String building = merged.get("buildingCode") == null ? null : String.valueOf(merged.get("buildingCode"));
        String roomKw = merged.get("roomKeyword") == null ? null : String.valueOf(merged.get("roomKeyword"));
        String desc = merged.get("description") == null ? "" : String.valueOf(merged.get("description"));

        SpaceSummary resolvedSpace = null;
        List<SpaceSummary> candidates = List.of();
        SpaceReadService spaceSvc = spaces.getIfAvailable();
        if (spaceSvc != null && (building != null || roomKw != null)) {
            candidates = spaceSvc.search(building, roomKw, actor);
            if (candidates.size() == 1) {
                resolvedSpace = candidates.get(0);
            } else if (candidates.size() > 1 && roomKw != null) {
                resolvedSpace = candidates.stream()
                        .filter(s -> s.spaceCode().equalsIgnoreCase(roomKw)
                                || (building != null && s.spaceCode().equalsIgnoreCase(building + "-" + roomKw)))
                        .findFirst().orElse(null);
            }
        }

        if (resolvedSpace == null) {
            memory.savePendingDraft(context, "REPAIR_CREATE", merged);
            String follow = candidates.size() > 1
                    ? "查到多个相近地点（" + candidates.stream().limit(5).map(SpaceSummary::spaceCode).reduce((a, b) -> a + "、" + b).orElse("")
                    + "），请告诉我具体是哪一间？"
                    : "请问具体是哪栋楼哪间教室/房间需要报修？（例如：三教 302 或 T3-204）";
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), follow, List.of(), List.of(),
                            System.currentTimeMillis(), null, follow, null, List.of(),
                            "REPAIR_CREATE", null, null, List.of(), List.of(), List.of()));
        }

        if (desc.isBlank()) {
            merged.put("spaceId", resolvedSpace.id());
            memory.savePendingDraft(context, "REPAIR_CREATE", merged);
            String follow = "已定位地点「" + resolvedSpace.name() + "」，请简单描述一下具体故障现象。";
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), follow, List.of(), List.of(),
                            System.currentTimeMillis(), null, follow, null, List.of(),
                            "REPAIR_CREATE", null, null, List.of(), List.of(), List.of()));
        }

        memory.clearPendingDraft(context);
        String cat = merged.get("categoryCode") == null ? "GENERAL" : String.valueOf(merged.get("categoryCode"));
        String label = resolvedSpace.name() + "（" + resolvedSpace.spaceCode() + "）";
        ActionCard card = actionExecutor.buildRepairCard(actor, input.sessionId(),
                resolvedSpace.id(), label, cat, desc);
        String answer = "已为您填好报修单（" + label + " · " + AssistantActionExecutor.categoryLabel(cat)
                + "），请核对故障描述并确认提交。";
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, answer, null, List.of(),
                        "REPAIR_CREATE", card, null, List.of(), List.of(), List.of()));
    }

    private AssistantView handleLeaveCreate(AssistantQuery input, Actor actor, LocalDateTime now,
                                            String safe, String context, ContextSnapshot snap) {
        if (!"student".equals(actor.role())) {
            return logAndReturn(actor, input.sessionId(), safe, true,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            System.currentTimeMillis(), null, "当前在线请假流程仅面向学生开放，请切换学生身份或联系人事/教务部门办理。",
                            null, List.of(), "LEAVE_CREATE", null, null, List.of(), List.of(), List.of()));
        }
        Map<String, Object> merged = new LinkedHashMap<>(snap != null && "LEAVE_CREATE".equals(snap.activeIntent())
                ? snap.draftFields() : Map.of());
        PortalIntentRules.LeaveExtract ext = PortalIntentRules.parseLeave(input.question(), now);
        if (ext.startsAt() != null) merged.put("startsAt", ext.startsAt().toString());
        if (ext.endsAt() != null) merged.put("endsAt", ext.endsAt().toString());
        if (ext.reason() != null && !ext.reason().isBlank()) merged.put("reason", ext.reason());
        else if (snap != null && "LEAVE_CREATE".equals(snap.activeIntent())
                && merged.containsKey("startsAt") && !merged.containsKey("reason")) {
            merged.put("reason", input.question().trim());
        }
        if (ext.contactPhone() != null) merged.put("contactPhone", ext.contactPhone());

        if (!merged.containsKey("startsAt") || !merged.containsKey("endsAt")) {
            memory.savePendingDraft(context, "LEAVE_CREATE", merged);
            String follow = "请问您计划什么时候开始请假、请多久？（例如：明天请一天假 / 后天上午请半天）";
            return logAndReturn(actor, input.sessionId(), safe, true,
                    new AssistantView("NORMAL", SlotRules.empty(), follow, List.of(), List.of(),
                            System.currentTimeMillis(), null, follow, null, List.of("请假信息仅在本地处理，未发送至外部模型。"),
                            "LEAVE_CREATE", null, null, List.of(), List.of(), List.of()));
        }
        if (!merged.containsKey("reason") || String.valueOf(merged.get("reason")).isBlank()) {
            memory.savePendingDraft(context, "LEAVE_CREATE", merged);
            String follow = "请补充一下请假事由（例如：生病就医 / 家中有事）。";
            return logAndReturn(actor, input.sessionId(), safe, true,
                    new AssistantView("NORMAL", SlotRules.empty(), follow, List.of(), List.of(),
                            System.currentTimeMillis(), null, follow, null, List.of("请假信息仅在本地处理，未发送至外部模型。"),
                            "LEAVE_CREATE", null, null, List.of(), List.of(), List.of()));
        }

        memory.clearPendingDraft(context);
        LocalDateTime start = LocalDateTime.parse(String.valueOf(merged.get("startsAt")));
        LocalDateTime end = LocalDateTime.parse(String.valueOf(merged.get("endsAt")));
        String reason = String.valueOf(merged.get("reason"));
        String phone = merged.get("contactPhone") == null ? "" : String.valueOf(merged.get("contactPhone"));
        ActionCard card = actionExecutor.buildLeaveCard(actor, input.sessionId(), start, end, reason, phone);
        String answer = "已为您准备好请假申请草稿，可在卡片中核对起止时间、事由和联系电话后确认提交。";
        return logAndReturn(actor, input.sessionId(), safe, true,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, answer, null, List.of("请假信息仅在本地处理，未发送至外部模型。"),
                        "LEAVE_CREATE", card, null, List.of(), List.of(), List.of()));
    }

    private AssistantView handleActivityQuery(AssistantQuery input, Actor actor, LocalDateTime now,
                                              String safe, boolean privateQuestion, String context) {
        ActivityService svc = activities.getIfAvailable();
        if (svc == null) {
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("DEGRADED", SlotRules.empty(), null, List.of(), List.of(),
                            null, null, "校园活动服务暂不可用。", null, List.of("活动服务暂不可用"),
                            "ACTIVITY_LIST", null, null, List.of(), List.of(), List.of()));
        }
        PageResult<ActivityView> res = svc.mobileActivities(new PageQuery(1, 8), null, actor);
        List<ActivityCard> cards = new ArrayList<>();
        int idx = 1;
        for (ActivityView v : res.items()) {
            cards.add(AssistantActionExecutor.toActivityCard(idx++, v));
        }
        memory.saveActivities(context, cards);

        Integer ordinal = PortalIntentRules.parseOrdinalSelection(input.question());
        if (ordinal != null && ordinal >= 1 && ordinal <= cards.size()) {
            ActivityCard picked = cards.get(ordinal - 1);
            ActionCard actionCard = actionExecutor.buildActivitySignupCard(actor, input.sessionId(), picked);
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            System.currentTimeMillis(), null, "已选中活动「" + picked.title() + "」，请确认报名。",
                            null, List.of(), "ACTIVITY_SIGNUP", actionCard, null, List.of(), cards, List.of()));
        }

        String answer = cards.isEmpty()
                ? "当前暂无开放报名的校园活动。"
                : "为您找到 " + cards.size() + " 场校园活动，可直接点击报名或回复「报名第二个」：";
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, answer, null, List.of(),
                        "ACTIVITY_LIST", null, null, List.of(), cards, List.of()));
    }

    private AssistantView handleActivityOrdinalSelect(AssistantQuery input, Actor actor, LocalDateTime now,
                                                      String safe, boolean privateQuestion, ContextSnapshot snap) {
        Integer ordinal = PortalIntentRules.parseOrdinalSelection(input.question());
        if (ordinal == null || ordinal < 1 || ordinal > snap.lastActivities().size()) {
            String msg = "刚才只列出了 " + snap.lastActivities().size() + " 场活动，请确认序号后重试。";
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), msg, List.of(), List.of(),
                            System.currentTimeMillis(), null, msg, null, List.of(),
                            "ACTIVITY_LIST", null, null, List.of(), snap.lastActivities(), List.of()));
        }
        ActivityCard picked = snap.lastActivities().get(ordinal - 1);
        if (picked.signedUp()) {
            String msg = "您已报名活动「" + picked.title() + "」，无需重复提交。";
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                            System.currentTimeMillis(), null, msg, null, List.of(),
                            "ACTIVITY_SIGNUP", null, null, List.of(), snap.lastActivities(), List.of()));
        }
        ActionCard card = actionExecutor.buildActivitySignupCard(actor, input.sessionId(), picked);
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", SlotRules.empty(), null, List.of(), List.of(),
                        System.currentTimeMillis(), null, "已为您准备好活动「" + picked.title() + "」的报名确认卡，确认后立即提交。",
                        null, List.of(), "ACTIVITY_SIGNUP", card, null, List.of(), snap.lastActivities(), List.of()));
    }

    private AssistantView handleRoomSelectFromSnapshot(AssistantQuery input, Actor actor,
                                                       String safe, boolean privateQuestion,
                                                       ContextSnapshot snap, Integer ordinal, String roomRef) {
        if (ordinal != null && !snap.roomListShown()) {
            String message = "你想看哪栋楼的哪一层？选好楼层后，就能按教室序号选择。";
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    floorChoices("NORMAL", snap.slots(), List.of(), null, List.of(), "ROOM_SEARCH",
                            RoomBrowse.group(snap.lastRooms()), message));
        }
        AvailabilityView picked = null;
        if (ordinal != null) {
            if (ordinal < 1 || ordinal > snap.lastRooms().size()) {
                String msg = "刚才查出的可用教室共有 " + snap.lastRooms().size() + " 间，请指定 1 至 " + snap.lastRooms().size() + " 之间的序号。";
                return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                        new AssistantView("NORMAL", snap.slots(), msg, List.of(), snap.lastRooms(),
                                System.currentTimeMillis(), null, msg, null, List.of(),
                                "ROOM_SEARCH", null, null, List.of(), List.of(), List.of()));
            }
            picked = snap.lastRooms().get(ordinal - 1);
        } else if (roomRef != null) {
            String norm = roomRef.replace("三教", "T3").replace("3教", "T3")
                    .replace("四教", "T4").replace("4教", "T4").replace("-", "");
            var matches = snap.lastRooms().stream()
                    .filter(r -> r.room().id().replace("-", "").equalsIgnoreCase(norm)
                            || norm.equalsIgnoreCase(r.room().number()))
                    .toList();
            if (matches.size() != 1) {
                String msg = matches.isEmpty()
                        ? "刚才的结果里没有 " + roomRef + "。你想看哪栋楼的哪一层？"
                        : "有多栋楼使用这个房号。请加上教学楼，或先选楼层。";
                if (!snap.roomListShown()) {
                    return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                            floorChoices("NORMAL", snap.slots(), List.of(), null, List.of(), "ROOM_SEARCH",
                                    RoomBrowse.group(snap.lastRooms()), msg));
                }
                return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                        new AssistantView("NORMAL", snap.slots(), msg, List.of(), snap.lastRooms(),
                                System.currentTimeMillis(), null, msg, null, List.of(),
                                "ROOM_SEARCH", null, null, List.of(), List.of(), List.of()));
            }
            picked = matches.get(0);
        }

        Slots slots = snap.slots() == null ? SlotRules.empty() : snap.slots();
        LocalDate date = slots.date() != null ? slots.date() : picked.date();
        int duration = slots.duration() != null ? slots.duration() : 60;
        int people = slots.people() != null ? slots.people() : 1;
        boolean projector = Boolean.TRUE.equals(slots.projector());
        int start = slots.start() != null ? slots.start()
                : picked.segments().stream()
                .filter(s -> "free".equals(s.kind()) && (s.end() - s.start()) >= duration)
                .mapToInt(AvailabilityView.Segment::start).findFirst().orElse(540);
        BookingRequest draft = new BookingRequest(picked.room().id(), date, start, duration, people, projector, "学习讨论/会议");
        ActionCard card = actionExecutor.buildRoomBookingCard(actor, input.sessionId(), draft,
                picked.room().name(), picked.room().location());
        String answer = "已选中 " + picked.room().name() + "（" + picked.room().location() + "，"
                + date + " " + AssistantActionExecutor.formatMinutes(start) + "–" + AssistantActionExecutor.formatMinutes(start + duration)
                + "）。请确认或修改使用用途后提交预约。";
        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView("NORMAL", slots, null, List.of(), List.of(),
                        System.currentTimeMillis(), draft, answer, null, List.of(),
                        "ROOM_BOOKING", card, null, List.of(), List.of(), List.of()));
    }

    private AssistantView executeImmediateRoomSearch(AssistantQuery input, Actor actor, LocalDateTime now,
                                                     RoomAvailabilityService activeRooms,
                                                     String safe, boolean privateQuestion,
                                                     String context, Slots slots,
                                                     String intent, RoomBrowse.Selection selection) {
        List<GuideSection> citations = knowledge.retrieve("教室预约 " + input.question(), actor, now);
        try {
            AvailabilityQuery query = new AvailabilityQuery(
                    slots.date(), slots.start(), slots.duration(),
                    slots.people() == null ? 1 : slots.people(),
                    Boolean.TRUE.equals(slots.projector()), slots.building());
            RoomAvailabilityService roomSvc = activeRooms != null ? activeRooms : ActorAccess.dependency(rooms);
            var result = roomSvc.search(query, actor);
            if (result == null || result.rooms() == null) {
                throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
            }
            List<AvailabilityView> available = result.rooms();
            BookingRequest draft = null;
            ActionCard actionCard = null;
            if ("ROOM_BOOKING".equals(intent) && available.size() == 1) {
                AvailabilityView only = available.get(0);
                int t = slots.start(), end = t + slots.duration();
                if (only.segments().stream().anyMatch(s -> "free".equals(s.kind()) && s.start() <= t && s.end() >= end)) {
                    draft = new BookingRequest(only.room().id(), slots.date(), t, slots.duration(),
                            slots.people() == null ? 1 : slots.people(), Boolean.TRUE.equals(slots.projector()), "学习讨论/会议");
                    actionCard = actionExecutor.buildRoomBookingCard(actor, input.sessionId(), draft,
                            only.room().name(), only.room().location());
                }
            }
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    presentRoomResults(context, slots, available, result.queriedAt(), "NORMAL", intent,
                            citations, List.of(), draft, actionCard, selection));
        } catch (BizException e) {
            if (e.code() != ErrorCode.SYS_UNAVAILABLE_DEPENDENCY) throw e;
            return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                    new AssistantView("DEGRADED", slots, null, citations, List.of(), null, null,
                            "场地实时查询暂不可用，请稍后重试。", null, List.of("场地实时查询暂不可用，未生成预约草稿。"),
                            intent, null, null, List.of(), List.of(), List.of()));
        }
    }

    private AssistantView presentRoomResults(String context, Slots slots, List<AvailabilityView> available,
                                             Long queriedAt, String mode, String intent, List<GuideSection> citations,
                                             List<String> warnings, BookingRequest draft, ActionCard card,
                                             RoomBrowse.Selection selection) {
        String time = slots.date() + (slots.start() == null
                ? "（可连续使用 " + slots.duration() + " 分钟）"
                : " " + AssistantActionExecutor.formatMinutes(slots.start())
                + "–" + AssistantActionExecutor.formatMinutes(slots.start() + slots.duration()));
        if (available.isEmpty()) {
            memory.saveRooms(context, slots, List.of(), false);
            String location = selection == null ? "" : selection.label() + " ";
            return new AssistantView(mode, slots, null, citations, List.of(), queriedAt, null,
                    "没有满足当前条件的场地（" + location + time + "）。可以换楼栋、楼层或时段。",
                    null, warnings, intent, null, null, List.of(), List.of(), List.of());
        }
        if (card != null) {
            memory.saveRooms(context, slots, available, true);
            String answer = time + " 有 1 间符合条件的教室。请核对教室和用途后提交预约。";
            return new AssistantView(mode, slots, null, citations, available, queriedAt, draft, answer,
                    null, warnings, intent, card, null, List.of(), List.of(), List.of());
        }

        var floors = RoomBrowse.group(available);
        String introduction = time + " 有空教室的楼层";
        String question = "你想看哪栋楼的哪一层？";
        if (selection != null && selection.floorSpecified()) {
            var matching = new LinkedHashMap<>(floors);
            matching.keySet().removeIf(floor -> !selection.matches(floor));
            if (matching.size() == 1) {
                var result = matching.entrySet().iterator().next();
                var roomsOnFloor = result.getValue();
                memory.saveRooms(context, slots, roomsOnFloor, true);
                String answer = result.getKey().label() + "在 " + time + " 有 " + roomsOnFloor.size()
                        + " 间空教室。点选教室，或回复「就订第一间」进入预约确认。";
                return new AssistantView(mode, slots, null, citations, roomsOnFloor, queriedAt, null, answer,
                        null, warnings, intent, null, null, List.of(), List.of(), List.of());
            }
            if (matching.isEmpty()) {
                introduction = selection.label() + "在 " + time + " 没有满足条件的空教室。可查看这些楼层";
            } else {
                floors = matching;
                introduction = time + " 有多栋楼的" + selection.label() + "有空教室";
                question = "你想看哪栋楼？";
            }
        } else if (slots.building() != null) {
            question = "你想看哪一层？";
        }
        memory.saveRooms(context, slots, available, false);
        return floorChoices(mode, slots, citations, queriedAt, warnings, intent, floors,
                introduction + "：\n" + RoomBrowse.buildingSummary(floors) + "\n" + question);
    }

    private AssistantView floorChoices(String mode, Slots slots, List<GuideSection> citations, Long queriedAt,
                                       List<String> warnings, String intent,
                                       Map<RoomBrowse.Floor, List<AvailabilityView>> floors, String answer) {
        UiDirective directive = new UiDirective("CHOOSE_ROOM_FLOOR", "选择楼层", null, null, null,
                Map.of(), RoomBrowse.options(floors));
        return new AssistantView(mode, slots, null, citations, List.of(), queriedAt, null, answer,
                null, warnings, intent, null, directive, List.of(), List.of(), List.of());
    }

    private AssistantView handleLegacyBookingAndPolicy(AssistantQuery input, Actor actor, LocalDateTime now,
                                                       ModelGateway activeModel, RoomAvailabilityService activeRooms,
                                                       String q, String safe, boolean privateQuestion,
                                                       String context, Slots existing, Slots parsed, boolean roomNeed) {
        boolean purePolicy = input.overrides() == null && (PortalIntentRules.isPolicyQuestion(q)
                || !SlotRules.hasUpdates(parsed)
                && !q.matches("(?is).*(空教室|找教室|找个教室|找一间|找会议室|查场|找场地|帮我约|我要约|想约|想借|哪间教室|哪些教室).*")
                && q.matches("(?s).*(审批|核销|爽约|规定|政策|宽限期|取消|退订|纸质|申请|流程|怎么算|多久|是否|是不是|能否|可以吗|规则|通知|细则).*"));
        boolean isBooking = roomNeed || !purePolicy && (SlotRules.bookingIntent(q) || input.overrides() != null
                || (existing != null && (SlotRules.hasUpdates(parsed) || q.matches("(?s).*(改成|换成|下周|明天|今天|后天|多长|时长|投影|几个人).*"))
                && !q.matches("(?s).*(规定|政策|请假|报修|成绩|宿舍|失物|密码).*")));
        List<GuideSection> citations = knowledge.retrieve(isBooking ? "教室预约 " + q : q, actor, now);
        // Do not transmit private records, identity, prior turns, or retrieved institutional texts to the model.
        ModelGateway.Extraction extracted = privateQuestion
                ? new ModelGateway.Extraction(SlotRules.empty(), false)
                : isBooking && !roomNeed ? activeModel.extract(safe, now.toLocalDate()) : new ModelGateway.Extraction(SlotRules.empty(), true);
        String mode = extracted.available() ? "NORMAL" : "DEGRADED";
        List<String> warnings = new ArrayList<>();
        if (!extracted.available()) warnings.add("模型暂不可用或出于隐私保护，已切换本地规则和制度检索。");

        Slots slots = SlotRules.empty();
        String follow = null, answer;
        String policy = citations.isEmpty()
                ? "当前未找到适用于你的有效制度，请联系负责部门核实。"
                : citations.stream().limit(3).map(c -> "《" + c.title() + "》" + c.anchor() + "：" + c.text())
                        .reduce((a, b) -> a + "\n" + b).orElse("");

        if (isBooking) {
            Slots local = parsed;
            slots = SlotRules.merge(existing, local);
            if (input.overrides() != null) {
                Slots normalized = SlotRules.valid(input.overrides(), now.toLocalDate());
                if (!Objects.equals(normalized, input.overrides())) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "预约调整参数不符合日期或五分钟时段规则");
                }
                slots = SlotRules.merge(slots, normalized);
            }
            Slots llm = SlotRules.valid(extracted.slots(), now.toLocalDate());
            if (slots.building() == null && llm.building() != null && q.toUpperCase(Locale.ROOT).contains(llm.building().toUpperCase(Locale.ROOT))) {
                slots = SlotRules.merge(slots, new Slots(null, null, null, null, null, llm.building()));
            }
            if (slots.people() == null && llm.people() != null && q.matches("(?s).*" + llm.people() + "\\s*(?:名|位|个)?(?:学生|同学|参与者).*")) {
                slots = SlotRules.merge(slots, new Slots(null, null, null, llm.people(), null, null));
            }
            if (slots.projector() == null && Boolean.TRUE.equals(llm.projector()) && q.matches("(?s).*(需要|配备|带有).{0,5}(幻灯片|多媒体投影设备).*")) {
                slots = SlotRules.merge(slots, new Slots(null, null, null, null, true, null));
            }
            if (q.matches("(?s).*(下周|这周|周末|星期|周[一二三四五六日天]).*") && local.date() == null && (input.overrides() == null || input.overrides().date() == null)) {
                slots = new Slots(null, slots.start(), slots.duration(), slots.people(), slots.projector(), slots.building());
            }
            if (q.matches("(?s).*(几小时|多久|一两个小时|[0-9]+[~～至-][0-9]+小时).*") && local.duration() == null && (input.overrides() == null || input.overrides().duration() == null)) {
                slots = new Slots(slots.date(), slots.start(), null, slots.people(), slots.projector(), slots.building());
            }
            if (q.matches("(?s).*(几个人|多少人|[0-9]+[~～至-][0-9]+人).*") && local.people() == null && (input.overrides() == null || input.overrides().people() == null)) {
                slots = new Slots(slots.date(), slots.start(), slots.duration(), null, slots.projector(), slots.building());
            }
            memory.savePendingRoomSearch(context, slots);
            follow = SlotRules.missing(slots);
            if (follow != null) {
                answer = roomNeed ? follow : follow + "\n" + policy;
            } else {
                try {
                    var query = new AvailabilityQuery(slots.date(), slots.start(), slots.duration(),
                            slots.people(), Boolean.TRUE.equals(slots.projector()), slots.building());
                    RoomAvailabilityService roomService = activeRooms != null ? activeRooms : ActorAccess.dependency(rooms);
                    var result = roomService.search(query, actor);
                    if (result == null || result.rooms() == null) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
                    var available = result.rooms();
                    BookingRequest draft = null;
                    ActionCard actionCard = null;
                    if (available.size() == 1 && slots.start() != null) {
                        var room = available.get(0);
                        final int t = slots.start(), end = t + slots.duration();
                        if (room.segments().stream().anyMatch(s -> "free".equals(s.kind()) && s.start() <= t && s.end() >= end)) {
                            draft = new BookingRequest(room.room().id(), slots.date(), t, slots.duration(),
                                    slots.people(), Boolean.TRUE.equals(slots.projector()), "用户待确认用途");
                            actionCard = actionExecutor.buildRoomBookingCard(actor, input.sessionId(), draft,
                                    room.room().name(), room.room().location());
                        }
                    }
                    return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                            presentRoomResults(context, slots, available, result.queriedAt(), mode, "ROOM_BOOKING",
                                    citations, warnings, draft, actionCard, null));
                } catch (BizException e) {
                    if (e.code() != ErrorCode.SYS_UNAVAILABLE_DEPENDENCY) throw e;
                    mode = "DEGRADED";
                    warnings.add("场地实时查询暂不可用，未生成预约草稿。");
                    answer = "场地查询暂不可用，请稍后重试。\n" + policy;
                }
            }
        } else {
            memory.clear(context);
            answer = policy;
        }

        return logAndReturn(actor, input.sessionId(), safe, privateQuestion,
                new AssistantView(mode, slots, follow, citations, List.of(), null, null, answer, null,
                        List.copyOf(warnings), isBooking ? "ROOM_BOOKING" : "POLICY_QA", null,
                        null, List.of(), List.of(), List.of()));
    }

    private AssistantView logAndReturn(Actor actor, String sessionId, String safeQuestion,
                                       boolean privateQuestion, AssistantView view) {
        String qaId = Ids.next();
        String citationsJson;
        try {
            citationsJson = json.writeValueAsString(view.policyCitations().stream()
                    .map(c -> Map.of("versionId", c.versionId(), "anchor", c.anchor())).toList());
        } catch (Exception e) {
            throw new IllegalStateException("Citation serialization failed", e);
        }
        String safeAnswer = privateQuestion ? "[REDACTED_SENSITIVE_TEXT]" : PrivacyFilter.redact(view.answer() == null ? "" : view.answer());
        mapper.log(qaId, actor.accountId(), sessionId, safeQuestion, safeAnswer, citationsJson, view.mode(), MDC.get("traceId"));
        return new AssistantView(
                view.mode(), view.extractedSlots(), view.followUpQuestion(), view.policyCitations(),
                view.availableRooms(), view.queriedAt(), view.draftPayload(), view.answer(), qaId,
                view.warnings(), view.intent(), view.actionCard(), view.uiDirective(),
                view.timetable(), view.activities(), view.progressItems()
        );
    }

    private static int ceilTo5Minutes(LocalTime time) {
        int total = time.getHour() * 60 + time.getMinute();
        int rem = total % 5;
        return rem == 0 ? total : total + (5 - rem);
    }

    private static String formatEpoch(long millis) {
        return Instant.ofEpochMilli(millis).atZone(CampusConstants.CAMPUS_ZONE).toLocalDateTime().format(DT_SHORT);
    }
}
