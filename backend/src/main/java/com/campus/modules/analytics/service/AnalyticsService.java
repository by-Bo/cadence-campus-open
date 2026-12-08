package com.campus.modules.analytics.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.PageQuery;
import com.campus.common.api.PageResult;
import com.campus.common.constant.CampusConstants;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.modules.analytics.dto.AlertView;
import com.campus.modules.analytics.dto.DrilldownRow;
import com.campus.modules.analytics.dto.MetricCard;
import com.campus.modules.analytics.dto.OverviewView;
import com.campus.modules.analytics.mapper.AnalyticsMapper;
import com.campus.modules.analytics.model.AiAgg;
import com.campus.modules.analytics.model.AiFeedbackRow;
import com.campus.modules.analytics.model.FaultClusterRow;
import com.campus.modules.analytics.model.FeedbackAgg;
import com.campus.modules.analytics.model.FeedbackFactRow;
import com.campus.modules.analytics.model.OpenRuleRow;
import com.campus.modules.analytics.model.RepairAgg;
import com.campus.modules.analytics.model.RepairFactRow;
import com.campus.modules.analytics.model.ReservationAgg;
import com.campus.modules.analytics.model.ReservationFactRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Read-only business analytics. Every metric is computed from the owning domain's fact rows with
 * the same filters as its drill-down, so a reviewer can reproduce the number by hand. A zero
 * denominator yields NO_DATA instead of 0%.
 */
@Service
public class AnalyticsService implements AnalyticsReadService {

    public static final String BOOKABLE = "BOOKABLE_MINUTES";
    public static final String OCCUPANCY = "RESERVATION_OCCUPANCY_RATE";
    public static final String CHECKIN = "CHECKIN_USAGE_RATE";
    public static final String REPAIR_COMPLETION = "REPAIR_COMPLETION_RATE";
    public static final String REPAIR_DURATION = "REPAIR_AVG_HOURS";
    public static final String FEEDBACK_CLOSE = "FEEDBACK_CLOSE_RATE";
    public static final String AI_UNRESOLVED = "AI_UNRESOLVED_RATE";

    private static final int MAX_SPAN_DAYS = 366;
    private static final int FAULT_THRESHOLD = 3;

    private final AnalyticsMapper mapper;

    public AnalyticsService(AnalyticsMapper mapper) { this.mapper = mapper; }

    // ---------------------------------------------------------------- overview

    public OverviewView overview(Actor actor, LocalDate from, LocalDate through, String spaceId) {
        requireAnalyst(actor);
        Period period = period(from, through);
        String spaceKey = blankToNull(spaceId);
        LocalDate today = LocalDate.now(CampusConstants.CAMPUS_ZONE);
        LocalDate endedThrough = period.through().isBefore(today) ? period.through() : today.minusDays(1);
        LocalDate endedFrom = period.from();

        List<OpenRuleRow> rules = mapper.selectOpenRules(spaceKey);
        long bookable = bookableMinutes(rules, period.from(), period.through());

        ReservationAgg reservation = mapper.selectReservationAgg(period.from(), period.through(), spaceKey);
        ReservationAgg checked = endedThrough.isBefore(endedFrom)
                ? new ReservationAgg()
                : mapper.selectCheckedAgg(endedFrom, endedThrough, spaceKey);
        long endedBookable = endedThrough.isBefore(endedFrom) ? 0 : bookableMinutes(rules, endedFrom, endedThrough);

        RepairAgg repair = mapper.selectRepairAgg(period.from(), period.through(), spaceKey);
        FeedbackAgg feedback = mapper.selectFeedbackAgg(period.from(), period.through());
        AiAgg ai = mapper.selectAiAgg(period.from(), period.through());

        long occupied = reservation == null || reservation.occupiedMinutes == null ? 0 : reservation.occupiedMinutes;
        long checkedMinutes = checked == null || checked.checkedMinutes == null ? 0 : checked.checkedMinutes;
        long repairTotal = repair == null || repair.totalCount == null ? 0 : repair.totalCount;
        long repairDone = repair == null || repair.completedCount == null ? 0 : repair.completedCount;
        long feedbackTotal = feedback == null || feedback.totalCount == null ? 0 : feedback.totalCount;
        long feedbackClosed = feedback == null || feedback.closedCount == null ? 0 : feedback.closedCount;
        long aiTotal = ai == null || ai.totalCount == null ? 0 : ai.totalCount;
        long aiUnresolved = ai == null || ai.unresolvedCount == null ? 0 : ai.unresolvedCount;

        List<MetricCard> metrics = new ArrayList<>();
        metrics.add(MetricCard.absolute(BOOKABLE, "可预约时长（分钟）", BigDecimal.valueOf(bookable), "MINUTES",
                "统计期内每个开放日按 res_open_rule 有效窗口分钟累加"));
        metrics.add(MetricCard.ratio(OCCUPANCY, "预约占用率", occupied, bookable,
                "有效预约占用分钟 / 同口径可预约分钟，有效状态：pending、confirmed、in_use、completed、no_show"));
        metrics.add(MetricCard.ratio(CHECKIN, "核销使用率", checkedMinutes, endedBookable,
                "已结束已核销预约时段分钟 / 同期已结束可预约分钟（已结束 = 业务日期早于今天）"));
        metrics.add(MetricCard.ratio(REPAIR_COMPLETION, "工单完成率", repairDone, repairTotal,
                "统计期内完成工单数 / 同期工单总数（完成 = completed_at 非空）"));
        if (repair == null || repair.avgSeconds == null || repairDone == 0) {
            metrics.add(MetricCard.unavailable(REPAIR_DURATION, "工单平均处理时长（小时）",
                    "完成工单的 accepted_at 至 completed_at 平均小时数"));
        } else {
            BigDecimal hours = BigDecimal.valueOf(repair.avgSeconds)
                    .divide(BigDecimal.valueOf(3600), 2, RoundingMode.HALF_UP);
            metrics.add(MetricCard.absolute(REPAIR_DURATION, "工单平均处理时长（小时）", hours, "HOURS",
                    "完成工单的 accepted_at 至 completed_at 平均小时数"));
        }
        metrics.add(MetricCard.ratio(FEEDBACK_CLOSE, "意见反馈办结率", feedbackClosed, feedbackTotal,
                "统计期内已关闭反馈数 / 同期提交反馈总数"));
        metrics.add(MetricCard.ratio(AI_UNRESOLVED, "问答未解决率", aiUnresolved, aiTotal,
                "未解决评价数 / 同期问答评价总数（未解决口径按 AI 组约定 rating 枚举）"));

        return new OverviewView(period.from(), period.through(), spaceId, period.days(), metrics);
    }

    @Override
    public List<Metric> overview(LocalDate from, LocalDate through, Actor actor) {
        return overview(actor, from, through, null).metrics().stream()
                .map(card -> new Metric(card.code(), card.numerator(), card.denominator(), card.value()))
                .toList();
    }

    // ---------------------------------------------------------------- drilldown

    public PageResult<DrilldownRow> drilldown(Actor actor, LocalDate from, LocalDate through, String spaceId,
                                              String metricCode, PageQuery query) {
        requireAnalyst(actor);
        Period period = period(from, through);
        String spaceKey = blankToNull(spaceId);
        String metric = blankToNull(metricCode);
        if (metric == null) throw new BizException(ErrorCode.PARAM_INVALID, "metricCode 不能为空");
        LocalDate today = LocalDate.now(CampusConstants.CAMPUS_ZONE);
        LocalDate endedThrough = period.through().isBefore(today) ? period.through() : today.minusDays(1);
        return switch (metric) {
            case OCCUPANCY -> {
                long total = mapper.countEffectiveReservations(period.from(), period.through(), spaceKey);
                List<DrilldownRow> rows = mapper.selectEffectiveReservations(period.from(), period.through(),
                                spaceKey, query.offset(), query.size())
                        .stream().map(this::reservationRow).toList();
                yield PageResult.of(rows, total, query);
            }
            case CHECKIN -> {
                if (endedThrough.isBefore(period.from())) yield PageResult.of(List.of(), 0, query);
                long total = mapper.countCheckedReservations(period.from(), endedThrough, spaceKey);
                List<DrilldownRow> rows = mapper.selectCheckedReservations(period.from(), endedThrough, spaceKey,
                                query.offset(), query.size())
                        .stream().map(this::reservationRow).toList();
                yield PageResult.of(rows, total, query);
            }
            case BOOKABLE -> bookableDrilldown(spaceKey, period, query);
            case REPAIR_COMPLETION, REPAIR_DURATION -> {
                long total = mapper.countRepairFacts(period.from(), period.through(), spaceKey);
                List<DrilldownRow> rows = mapper.selectRepairFacts(period.from(), period.through(), spaceKey,
                                query.offset(), query.size())
                        .stream().map(this::repairRow).toList();
                yield PageResult.of(rows, total, query);
            }
            case AI_UNRESOLVED -> {
                long total = mapper.countAiFeedbacks(period.from(), period.through());
                List<DrilldownRow> rows = mapper.selectAiFeedbacks(period.from(), period.through(),
                                query.offset(), query.size())
                        .stream().map(this::aiRow).toList();
                yield PageResult.of(rows, total, query);
            }
            case FEEDBACK_CLOSE -> {
                long total = mapper.countFeedbackFacts(period.from(), period.through());
                List<DrilldownRow> rows = mapper.selectFeedbackFacts(period.from(), period.through(),
                                query.offset(), query.size())
                        .stream().map(this::feedbackRow).toList();
                yield PageResult.of(rows, total, query);
            }
            default -> throw new BizException(ErrorCode.PARAM_INVALID, "未知的指标编码：" + metric);
        };
    }

    // ---------------------------------------------------------------- alerts

    public AlertView alerts(Actor actor, LocalDate from, LocalDate through, String spaceId) {
        requireAnalyst(actor);
        Period period = period(from, through);
        List<AlertView.Alert> alerts = new ArrayList<>();
        List<FaultClusterRow> clusters = mapper.selectFaultClusters(period.from(), period.through(),
                FAULT_THRESHOLD, 20);
        for (FaultClusterRow cluster : clusters) {
            long count = cluster.orderCount == null ? 0 : cluster.orderCount;
            LocalDate first = cluster.firstAt == null ? period.from() : cluster.firstAt.toLocalDate();
            LocalDate last = cluster.lastAt == null ? period.through() : cluster.lastAt.toLocalDate();
            alerts.add(new AlertView.Alert("FAULT_CLUSTER", count >= 5 ? "HIGH" : "MEDIUM", cluster.spaceCode,
                    cluster.spaceName, cluster.categoryCode, count, first, last,
                    cluster.spaceName + "·" + cluster.categoryCode + " 在统计期内累计 " + count + " 起同类故障，建议集中排查"));
        }
        LocalDateTime staleBefore = LocalDateTime.now(CampusConstants.CAMPUS_ZONE).minusHours(48);
        long staleRepairs = mapper.countStaleRepairs(staleBefore);
        if (staleRepairs > 0) {
            alerts.add(new AlertView.Alert("REPAIR_BACKLOG", "MEDIUM", null, null, null, staleRepairs,
                    period.from(), period.through(), "有 " + staleRepairs + " 张维修工单提交超过 48 小时仍未完成"));
        }
        long staleLeaves = mapper.countStaleLeaves(staleBefore);
        if (staleLeaves > 0) {
            alerts.add(new AlertView.Alert("LEAVE_PENDING", "LOW", null, null, null, staleLeaves,
                    period.from(), period.through(), "有 " + staleLeaves + " 条请假申请超过 48 小时仍未审批"));
        }
        long staleFeedback = mapper.countStaleFeedback(staleBefore);
        if (staleFeedback > 0) {
            alerts.add(new AlertView.Alert("FEEDBACK_BACKLOG", "LOW", null, null, null, staleFeedback,
                    period.from(), period.through(), "有 " + staleFeedback + " 条意见反馈超过 48 小时仍未办结"));
        }
        return new AlertView(period.from(), period.through(), alerts);
    }

    // ---------------------------------------------------------------- helpers

    private PageResult<DrilldownRow> bookableDrilldown(String spaceKey, Period period, PageQuery query) {
        List<OpenRuleRow> rules = mapper.selectOpenRules(spaceKey);
        Map<String, long[]> bySpace = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        for (OpenRuleRow rule : rules) {
            names.put(rule.spaceId, rule.spaceName);
            long minutes = minutesForRule(rule, period.from(), period.through());
            bySpace.computeIfAbsent(rule.spaceId, key -> new long[]{0, 0});
            bySpace.get(rule.spaceId)[0] += minutes;
            bySpace.get(rule.spaceId)[1] += 1;
        }
        List<DrilldownRow> all = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : bySpace.entrySet()) {
            all.add(new DrilldownRow(entry.getKey(), entry.getKey(), names.get(entry.getKey()), null,
                    "可预约规则", "OPEN", entry.getValue()[0] > Integer.MAX_VALUE ? Integer.MAX_VALUE
                            : (int) entry.getValue()[0], null,
                    "开放规则 " + entry.getValue()[1] + " 条，按统计期开放日累加"));
        }
        int total = all.size();
        int fromIndex = (int) Math.min(query.offset(), (long) total);
        int toIndex = Math.min(fromIndex + query.size(), total);
        return PageResult.of(all.subList(fromIndex, toIndex), total, query);
    }

    private long bookableMinutes(List<OpenRuleRow> rules, LocalDate from, LocalDate through) {
        long total = 0;
        for (OpenRuleRow rule : rules) total += minutesForRule(rule, from, through);
        return total;
    }

    private long minutesForRule(OpenRuleRow rule, LocalDate from, LocalDate through) {
        if (rule.weekday == null || rule.startMinute == null || rule.endMinute == null) return 0;
        long windows = 0;
        for (LocalDate date = from; !date.isAfter(through); date = date.plusDays(1)) {
            if (date.getDayOfWeek().getValue() == rule.weekday) windows++;
        }
        long window = Math.max(0, rule.endMinute - rule.startMinute);
        return windows * window;
    }

    private DrilldownRow reservationRow(ReservationFactRow row) {
        int minutes = (row.endMinute == null || row.startMinute == null) ? 0 : row.endMinute - row.startMinute;
        String detail = String.format("%02d:%02d–%02d:%02d", row.startMinute / 60, row.startMinute % 60,
                row.endMinute / 60, row.endMinute % 60);
        return new DrilldownRow(row.id, row.spaceCode, row.spaceName,
                row.bizDate == null ? null : row.bizDate.toString(), "预约占用", row.status, minutes,
                epoch(row.createdAt), detail);
    }

    private DrilldownRow repairRow(RepairFactRow row) {
        String detail = "分类 " + row.categoryCode
                + (row.completedAt == null ? "，未完成" : "，已完成");
        return new DrilldownRow(row.id, row.spaceCode, row.spaceName,
                row.createdAt == null ? null : row.createdAt.toLocalDate().toString(), "维修工单",
                row.status, null, epoch(row.createdAt), detail);
    }

    private DrilldownRow aiRow(AiFeedbackRow row) {
        boolean unresolved = isUnresolved(row.rating);
        return new DrilldownRow(row.id, null, null, row.createdAt == null ? null : row.createdAt.toLocalDate().toString(),
                "问答评价", unresolved ? "UNRESOLVED" : "RESOLVED", null, epoch(row.createdAt),
                "评分 " + row.rating);
    }

    private DrilldownRow feedbackRow(FeedbackFactRow row) {
        return new DrilldownRow(row.id, null, null,
                row.createdAt == null ? null : row.createdAt.toLocalDate().toString(), "意见反馈",
                row.status, null, epoch(row.createdAt), "分类 " + row.categoryCode
                + (row.rating == null ? "" : "，评分 " + row.rating));
    }

    private static boolean isUnresolved(String rating) {
        if (rating == null) return false;
        return switch (rating.toLowerCase()) {
            case "unhelpful", "unresolved", "negative", "down", "bad", "1", "2" -> true;
            default -> false;
        };
    }

    private Period period(LocalDate from, LocalDate through) {
        LocalDate today = LocalDate.now(CampusConstants.CAMPUS_ZONE);
        LocalDate start = from == null ? today.minusDays(6) : from;
        LocalDate end = through == null ? today : through;
        if (start.isAfter(end)) throw new BizException(ErrorCode.PARAM_INVALID, "开始日期不能晚于结束日期");
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > MAX_SPAN_DAYS) throw new BizException(ErrorCode.PARAM_INVALID, "统计区间不能超过 366 天");
        return new Period(start, end, days);
    }

    private void requireAnalyst(Actor actor) {
        if (actor == null) throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        String role = String.valueOf(actor.role()).toLowerCase();
        boolean allowed = switch (role) {
            case "admin", "academic", "logistics", "operator", "counselor" -> true;
            default -> actor.permissions().contains("analytics:read");
        };
        if (!allowed) throw new BizException(ErrorCode.AUTH_FORBIDDEN, "当前身份没有业务统计权限");
    }

    private record Period(LocalDate from, LocalDate through, long days) {}

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static long epoch(LocalDateTime time) {
        return time == null ? 0L : time.atZone(CampusConstants.CAMPUS_ZONE).toInstant().toEpochMilli();
    }
}
