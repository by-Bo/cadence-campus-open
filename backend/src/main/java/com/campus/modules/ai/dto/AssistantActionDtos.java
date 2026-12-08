package com.campus.modules.ai.dto;

import com.campus.modules.reservation.dto.RoomView;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 节律 AI 全站办事入口的结构化卡片、确认票据与交互指令 DTO。
 */
public final class AssistantActionDtos {
    private AssistantActionDtos() {}

    public record OptionItem(String value, String label) {}

    public record ActionFieldSpec(
            String name,
            String label,
            String inputType,
            boolean required,
            List<OptionItem> options
    ) {
        public ActionFieldSpec(String name, String label, String inputType, boolean required) {
            this(name, label, inputType, required, List.of());
        }
    }

    /** 写操作确认卡：附带后端签发的一次性 ticket，用户可微调字段后确认提交。 */
    public record ActionCard(
            String ticket,
            String actionType,
            String title,
            String summary,
            long expiresAt,
            boolean editable,
            Map<String, Object> fields,
            List<ActionFieldSpec> fieldSpecs,
            String submitLabel
    ) {}

    /** 前端界面动作指令，例如在聊天内直接唤起课表 Excel 文件选择器。 */
    public record UiDirective(
            String type,
            String title,
            String hint,
            String endpoint,
            String templateUrl,
            Map<String, Object> meta,
            List<OptionItem> options
    ) {
        public UiDirective(String type, String title, String hint, String endpoint,
                           String templateUrl, Map<String, Object> meta) {
            this(type, title, hint, endpoint, templateUrl, meta, List.of());
        }
    }

    /** 课表展示卡。 */
    public record TimetableCard(
            String id,
            LocalDate bizDate,
            int week,
            int weekday,
            Integer periodNo,
            String periodName,
            String startTime,
            String endTime,
            String courseName,
            String classCode,
            String teacherName,
            String roomName
    ) {}

    /** 活动展示卡。 */
    public record ActivityCard(
            int index,
            String activityId,
            String title,
            String date,
            String timeRange,
            String location,
            int quota,
            int remainQuota,
            String status,
            boolean signedUp
    ) {}

    /** 跨模块办事进度卡（报修/请假/预约/活动/课表审核）。 */
    public record ProgressCard(
            String category,
            String categoryLabel,
            String bizId,
            String title,
            String status,
            String statusLabel,
            String detail,
            String time,
            String route
    ) {}

    /** 前端直接点击候选教室/活动卡片时，由后端校验并签发确认卡。 */
    public record PrepareActionRequest(
            String sessionId,
            String actionType,
            String targetId,
            Map<String, Object> params
    ) {}

    /** 用户在确认卡中修改字段后提交确认。 */
    public record ActionConfirmRequest(Map<String, Object> overrides) {}

    /** 确认执行结果回执。 */
    public record ActionConfirmResult(
            String actionType,
            String status,
            String statusLabel,
            String bizId,
            String title,
            String message,
            String route,
            Object detail,
            List<RoomView> conflictAlternatives
    ) {
        public ActionConfirmResult {
            conflictAlternatives = conflictAlternatives == null ? List.of() : List.copyOf(conflictAlternatives);
        }
    }
}
