package com.campus.modules.ai.engine;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.modules.ai.dto.AssistantQuery.Slots;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 节律 AI 全站办事意图识别与本地槽位解析（确定性规则，不依赖外部模型即可完整运行）。
 * 特别注意：对制度/规则/政策咨询类问题保持克制，确保与既有 30 题制度评测完全兼容。
 */
public final class PortalIntentRules {
    private PortalIntentRules() {}

    public enum Intent {
        SCHEDULE_IMPORT,
        TIMETABLE_QUERY,
        PROGRESS_QUERY,
        REPAIR_CREATE,
        LEAVE_CREATE,
        ACTIVITY_LIST,
        ACTIVITY_SIGNUP,
        ROOM_SELECT_ORDINAL,
        ROOM_FILTER_REFINE,
        QUICK_FREE_ROOM,
        BOOKING_FLOW,
        POLICY_QA
    }

    private static final String CN_NUM = "([0-9]{1,2}|[一二三四五六七八九十两]{1,2})";

    private static final Pattern TIMETABLE_WEEKDAY = Pattern.compile(
            "(?:(下|上|本|这)\\s*(?:个\\s*)?)?(?:星期|周)(?:\\s*(?:星期|周))?\\s*([一二三四五六日天])");
    private static final Pattern TIMETABLE_WEEK = Pattern.compile("(下|上|本|这)\\s*(?:个\\s*)?(?:星期|周)");
    private static final Pattern CALENDAR_DATE = Pattern.compile("(?<!\\d)(20\\d{2}-\\d{2}-\\d{2})(?!\\d)");

    /** 典型制度问答模式（不含实际执行动作指令时，保持制度检索优先）。 */
    public static boolean isPolicyQuestion(String q) {
        if (q == null) return false;
        return q.matches("(?s).*(需要谁审批|怎么审批|审批流程|怎么销假|办什么手续|能撤回吗|怎么报修|修不好|能返修|多久会自动确认|自动确认|什么规定|有什么规定|怎么找回|为啥|为什么|可见吗|还适用吗|怎么收费|纸质申请|怎么核销|算爽约|宽限期|规则|政策|制度|细则|通知现在).*");
    }

    public static boolean isAttendancePublishIntent(String q) {
        if (q == null || isPolicyQuestion(q) || isConversationCancel(q)) return false;
        return q.matches("(?s).*(发布|发起|创建|开启|发个|布置).{0,12}(考勤|签到|点名).*")
                || q.matches("(?s).*(考勤任务|签到任务).{0,8}(发布|发起|创建|开启).*");
    }

    public static boolean isScheduleImportIntent(String q) {
        if (q == null || isPolicyQuestion(q) || isProgressQueryIntent(q) || isConversationCancel(q)) return false;
        return q.matches("(?is).*(上传|导入|批量导入|提交|导入一下).{0,10}(课表|排课|课程表).*")
                || q.matches("(?is).*(课表|排课).{0,6}(上传|导入).*");
    }

    public static boolean isConversationCancel(String q) {
        return q != null && (q.strip().matches("(?:算了|取消|先不办了|先不弄了|不用了|停一下|重新开始)[。！!]?$")
                || q.matches("(?s).*(?:不用|先别|不想|不要|暂不)(?:再|继续|帮我|给我|再帮我)?[\\s]*(?:上传|导入|预约|订|报修|报名|提交|请假).*"));
    }

    public static boolean isTimetableQueryIntent(String q) {
        if (q == null || isPolicyQuestion(q) || isScheduleImportIntent(q)) return false;
        if (q.matches("(?is).*(查|看|问|我的|今天|明天|后天|本周|这周|下周|周[一二三四五六日天]|星期[一二三四五六日天]).{0,10}(课表|有什么课|上什么课|哪节课|有课吗|第一节|第二节|第三节|第四节|第五节|第[1-9一二三四五六七八九十]+节).*")) {
            return true;
        }
        return q.matches("(?is)^(我)?(今天|明天|后天|周[一二三四五六日天]|星期[一二三四五六日天])?.{0,6}(第[1-9一二三四五六七八九十]+节|早八|上午|下午).{0,4}(在哪|在哪个教室|在几教|上什么).*")
                || q.matches("(?is)^(我的)?课表[？?]?$");
    }

    public static boolean isProgressQueryIntent(String q) {
        if (q == null || isPolicyQuestion(q)) return false;
        if (q.matches("(?s).*(课表|排课).*")
                && !q.matches("(?s).*(进度|状态|结果|批了吗|通过了吗|审核怎么样|怎么样了|到哪一步).*")) {
            return false;
        }
        boolean mentionsBiz = q.matches("(?is).*(报修|工单|请假|预约|活动|课表|审核|申请|办事).*");
        boolean asksStatus = q.matches("(?is).*(进度|状态|结果|批了吗|通过了吗|派单了吗|审核怎么样|怎么样了|到哪一步|查一下我的|查看我的|看下我的|我的预约|我的报修|我的请假|我的活动|我的申请).*");
        return mentionsBiz && asksStatus && !q.matches("(?is).*(帮我报修|我要报修|帮我请假|我要请假|帮我订|我要约|帮我约).*");
    }

    public static boolean isRepairCreateIntent(String q) {
        if (q == null || isPolicyQuestion(q) || isProgressQueryIntent(q)) return false;
        if (q.matches("(?is).*(帮我|我要|申请|提交|发起|来个|报个).{0,6}(报修|维修).*")) return true;
        return q.matches("(?is).*(坏了|故障|不亮了|漏水|一直出水|关不上|打不开|失灵|没电|跳闸|断电|碎了|松了|滴水|不制冷|没声音).*")
                && q.matches("(?is).*(投影|空调|灯|插座|门|窗|锁|水龙头|洗手池|电脑|话筒|音响|白板|桌|椅|教室|宿舍|三教|四教|T[34]|报修).*");
    }

    public static boolean isLeaveCreateIntent(String q) {
        if (q == null || isPolicyQuestion(q) || isProgressQueryIntent(q)) return false;
        return q.matches("(?is).*(我要请假|帮我请假|申请请假|想请假|请一天假|请半天假|请[0-9一二三四五六七两]+天假|请病假|请事假|请个假|提交请假).*");
    }

    public static boolean isActivityIntent(String q) {
        if (q == null || isPolicyQuestion(q) || isProgressQueryIntent(q)) return false;
        return q.matches("(?is).*(校园活动|有什么活动|最近.{0,4}活动|查活动|找活动|报名.{0,12}活动|参加.{0,12}活动|活动报名|(?:运动会|校运会).{0,10}(?:志愿者|报名)).*");
    }

    /** 识别序号选择，例如「就订第二间」「订第2个」「选第一间」「报名第二个」。返回 1-based 序号，未命中返回 null。 */
    public static Integer parseOrdinalSelection(String q) {
        if (q == null) return null;
        Matcher m = Pattern.compile("(?:就|帮我|我要|想)?(?:订|预订|预约|选|选择|要|报名|参加|报).{0,4}第\\s*" + CN_NUM + "\\s*(?:间|个|场|条|项)?").matcher(q);
        if (m.find()) {
            int n = cnToInt(m.group(1));
            return n > 0 ? n : null;
        }
        Matcher m2 = Pattern.compile("^第\\s*" + CN_NUM + "\\s*(?:间|个|场)$").matcher(q.trim());
        if (m2.find()) {
            int n = cnToInt(m2.group(1));
            return n > 0 ? n : null;
        }
        return null;
    }

    /** 识别直接按房间号选择候选教室，例如「就订 T3-204」「订204」。 */
    public static String parseRoomRefSelection(String q) {
        if (q == null) return null;
        Matcher m = Pattern.compile("(?:就|帮我|我要)?(?:订|预订|预约|选)\\s*(T[0-9]+[- ]?\\d{3}|[三四34]教\\s*\\d{3}|\\d{3})").matcher(q.toUpperCase(Locale.ROOT));
        if (m.find()) return m.group(1).replaceAll("\\s+", "");
        return null;
    }

    /** 在已有空教室列表上下文中，识别轻量筛选条件（如「只看三教」「只要有投影的」）。 */
    public static boolean isRoomFilterRefine(String q) {
        if (q == null) return false;
        return q.matches("(?is).*(只看|只要|换成|换一间|改看|筛选|过滤).{0,16}(三教|四教|3教|4教|T3|T4|投影|大教室|小教室|多媒体|人|座).*");
    }

    /** 识别「帮我找找空教室」这类无具体时间/人数限制的即时查空教室请求。 */
    public static boolean isQuickFreeRoomQuery(String q, com.campus.modules.ai.dto.AssistantQuery.Slots parsed) {
        if (q == null || isPolicyQuestion(q)) return false;
        if (parsed.date() != null || parsed.start() != null || parsed.duration() != null || parsed.people() != null) {
            return false;
        }
        if (q.matches("(?s).*(下周|这周|周末|星期|周[一二三四五六日天]|几小时|多久|一两个小时|几个人|多少人|需要怎么预约|需要审批).*")) {
            return false;
        }
        return q.matches("(?is).*(找找空教室|找空教室|查空教室|查查空教室|有哪些空教室|有什么空教室|现在.{0,6}空教室|空教室有哪些|帮我找.{0,4}空教室|看看.{0,4}空教室|(?:没人(?:在)?上课|没排课|空着|还空着).{0,5}教室).*");
    }

    /** 识别直接表达场地需求的说法，例如「8人需要投影教室」。 */
    public static boolean isRoomNeed(String q) {
        if (q == null || isPolicyQuestion(q) || isProgressQueryIntent(q) || isConversationCancel(q)) return false;
        if (q.matches("(?s).*(?:是否需要|要不要|需要审批|需要审核|需要多久|开放时间|怎么预约|怎么申请|能不能预约|可以预约吗).*")) return false;
        return q.matches("(?s).*(?<!不)(?:需要|想要|想用|要用|想借|想订|想找).{0,18}(?:教室|会议室|研讨室).*");
    }

    /** 有日期、开始时间、人数的明确办事请求，允许省略时长。 */
    public static boolean isDirectBookWithDefaultDuration(String q, Slots parsed) {
        if (q == null || isPolicyQuestion(q)) return false;
        if (parsed.date() == null || parsed.start() == null || parsed.people() == null || parsed.duration() != null) {
            return false;
        }
        if (q.matches("(?s).*(几小时|多久|一两个小时|[0-9]+[~～至-][0-9]+小时|需要怎么预约|需要审批).*")) {
            return false;
        }
        return isRoomNeed(q) || q.matches("(?is).*(帮我订|我要订|订一间|订明天|订今天|订后天|预订|帮我预订).*");
    }

    /** 课表查询参数提取。 */
    public record TimetableFilter(LocalDate date, boolean wholeWeek, Integer periodNo) {}

    public static TimetableFilter parseTimetableFilter(String q, LocalDate today) {
        LocalDate date = today;
        boolean wholeWeek = false;
        Matcher explicit = CALENDAR_DATE.matcher(q);
        if (explicit.find()) {
            try {
                date = LocalDate.parse(explicit.group(1));
            } catch (DateTimeParseException invalid) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "日期无效，请输入实际存在的日期");
            }
        } else if (q.contains("后天")) {
            date = today.plusDays(2);
        } else if (q.contains("明天") || q.contains("明早") || q.contains("明晚")) {
            date = today.plusDays(1);
        } else if (q.contains("昨天")) {
            date = today.minusDays(1);
        } else if (!(q.contains("今天") || q.contains("今早") || q.contains("今晚"))) {
            Matcher weekday = TIMETABLE_WEEKDAY.matcher(q);
            if (weekday.find()) {
                LocalDate monday = today.with(DayOfWeek.MONDAY).plusWeeks(weekOffset(weekday.group(1)));
                date = monday.plusDays(cnWeekday(weekday.group(2)) - 1L);
            } else {
                Matcher week = TIMETABLE_WEEK.matcher(q);
                if (week.find()) {
                    wholeWeek = true;
                    date = today.plusWeeks(weekOffset(week.group(1)));
                }
            }
        }

        Integer periodNo = null;
        Matcher pm = Pattern.compile("第\\s*" + CN_NUM + "\\s*节").matcher(q);
        if (pm.find()) {
            int p = cnToInt(pm.group(1));
            if (p > 0 && p <= 16) periodNo = p;
        } else if (q.contains("早八")) {
            periodNo = 1;
        }
        return new TimetableFilter(date, wholeWeek, periodNo);
    }

    private static int weekOffset(String prefix) {
        if ("下".equals(prefix)) return 1;
        if ("上".equals(prefix)) return -1;
        return 0;
    }

    /** 报修地点与故障提取。 */
    public record RepairExtract(String buildingCode, String roomKeyword, String categoryCode, String description) {}

    public static RepairExtract parseRepair(String q) {
        String building = null;
        if (q.matches("(?is).*(三教|3教|第三教学楼|T3).*")) building = "T3";
        else if (q.matches("(?is).*(四教|4教|第四教学楼|T4).*")) building = "T4";

        String roomKw = null;
        Matcher mCode = Pattern.compile("(?i)(T[0-9]+[- ]?\\d{3})").matcher(q);
        if (mCode.find()) {
            roomKw = mCode.group(1).toUpperCase(Locale.ROOT).replace(" ", "-");
            if (building == null && roomKw.startsWith("T")) building = roomKw.substring(0, 2);
        } else {
            Matcher mRoom = Pattern.compile("(?:三教|四教|3教|4教|教学楼|教室|宿舍)?\\s*(\\d{3,4})").matcher(q);
            if (mRoom.find()) {
                roomKw = mRoom.group(1);
            }
        }

        String category = inferRepairCategory(q);
        String desc = q.trim()
                .replaceAll("^(请|麻烦|帮我|我要|想)?(提交|发起)?(一个)?(报修|维修)[，,：:\\s]*", "")
                .replaceAll("[，,。\\s]*(帮我|请)?(提交)?(报修|修一下|维修)[吧吗呀！!。.]*$", "")
                .trim();
        if (desc.length() < 3) desc = "";
        return new RepairExtract(building, roomKw, category, desc);
    }

    public static String inferRepairCategory(String q) {
        if (q == null) return "GENERAL";
        if (q.matches("(?is).*(投影|幕布|音响|话筒|电脑|多媒体|白板|功放|讲台).*")) return "MULTIMEDIA";
        if (q.matches("(?is).*(空调|风扇|暖气|制冷|制热).*")) return "HVAC";
        if (q.matches("(?is).*(灯|插座|开关|电路|跳闸|断电|没电|照明).*")) return "ELECTRICAL";
        if (q.matches("(?is).*(水|漏水|水龙头|卫生间|下水|马桶|水管).*")) return "PLUMBING";
        if (q.matches("(?is).*(门|窗|锁|桌|椅|黑板|玻璃).*")) return "FURNITURE";
        return "GENERAL";
    }

    /** 请假本地规则解析（严禁外发敏感病假信息至外部 LLM）。 */
    public record LeaveExtract(LocalDateTime startsAt, LocalDateTime endsAt, String reason, String contactPhone) {}

    public static LeaveExtract parseLeave(String q, LocalDateTime now) {
        LocalDate baseDate = now.toLocalDate();
        boolean hasDate = false;
        if (q.contains("后天")) { baseDate = now.toLocalDate().plusDays(2); hasDate = true; }
        else if (q.contains("明天")) { baseDate = now.toLocalDate().plusDays(1); hasDate = true; }
        else if (q.contains("今天")) { baseDate = now.toLocalDate(); hasDate = true; }
        else {
            Matcher iso = Pattern.compile("(20\\d{2}-\\d{2}-\\d{2})").matcher(q);
            if (iso.find()) {
                try { baseDate = LocalDate.parse(iso.group(1)); hasDate = true; } catch (RuntimeException ignored) {}
            }
        }

        LocalDateTime startsAt = null;
        LocalDateTime endsAt = null;
        Matcher daysMatcher = Pattern.compile("请\\s*" + CN_NUM + "\\s*天(?:假|病假|事假)?").matcher(q);
        if (daysMatcher.find()) {
            int days = Math.max(1, Math.min(30, cnToInt(daysMatcher.group(1))));
            startsAt = baseDate.atTime(LocalTime.of(8, 0));
            endsAt = baseDate.plusDays(days - 1L).atTime(LocalTime.of(18, 0));
        } else if (q.contains("半天") || q.contains("上午") || q.contains("下午")) {
            if (hasDate || q.contains("半天")) {
                if (q.contains("下午")) {
                    startsAt = baseDate.atTime(LocalTime.of(14, 0));
                    endsAt = baseDate.atTime(LocalTime.of(18, 0));
                } else {
                    startsAt = baseDate.atTime(LocalTime.of(8, 0));
                    endsAt = baseDate.atTime(LocalTime.of(12, 0));
                }
            }
        } else if (hasDate) {
            startsAt = baseDate.atTime(LocalTime.of(8, 0));
            endsAt = baseDate.atTime(LocalTime.of(18, 0));
        }

        String phone = null;
        Matcher pm = Pattern.compile("(?<!\\d)(1[3-9]\\d{9})(?!\\d)").matcher(q);
        if (pm.find()) phone = pm.group(1);

        String reason = null;
        Matcher rm = Pattern.compile("(?:因为|事由[：:]?|原因[：:]?|由于)([^，,。；;]{2,120})").matcher(q);
        if (rm.find()) {
            reason = rm.group(1).trim();
        } else if (q.contains("病假") || q.contains("生病") || q.contains("发烧") || q.contains("感冒") || q.contains("医院") || q.contains("看病")) {
            reason = q.contains("医院") ? "身体不适前往医院就诊（病假）" : "身体不适申请病假";
        } else if (q.contains("家里") || q.contains("家中有事") || q.contains("事假")) {
            reason = "个人事务申请事假";
        }
        return new LeaveExtract(startsAt, endsAt, reason, phone);
    }

    /** 提取进度查询的业务域过滤（null 表示聚合全部）。 */
    public static String parseProgressDomain(String q) {
        if (q == null) return null;
        if (q.contains("报修") || q.contains("工单")) return "REPAIR";
        if (q.contains("请假")) return "LEAVE";
        if (q.contains("预约") || q.contains("教室")) return "RESERVATION";
        if (q.contains("活动")) return "ACTIVITY";
        if (q.contains("课表") || q.contains("排课")) return "SCHEDULE_IMPORT";
        return null;
    }

    public static int cnToInt(String s) {
        if (s == null || s.isBlank()) return 0;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ignored) {}
        String digits = "零一二三四五六七八九";
        String t = s.trim();
        if ("两".equals(t)) return 2;
        if ("十".equals(t)) return 10;
        if (t.contains("十")) {
            String[] parts = t.split("十", -1);
            int tens = parts[0].isEmpty() ? 1 : cnToInt(parts[0]);
            int ones = parts.length > 1 && !parts[1].isEmpty() ? cnToInt(parts[1]) : 0;
            return tens * 10 + ones;
        }
        int idx = digits.indexOf(t);
        return Math.max(0, idx);
    }

    private static int cnWeekday(String c) {
        return switch (c) {
            case "一" -> 1;
            case "二" -> 2;
            case "三" -> 3;
            case "四" -> 4;
            case "五" -> 5;
            case "六" -> 6;
            default -> 7;
        };
    }
}
