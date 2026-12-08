package com.campus.modules.feedback.model;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.util.Arrays;

/** Feedback ticket lifecycle: 提交 → 分派 → 处理/补充 → 回复 → 评价 → 关闭. */
public enum FeedbackStatus {
    SUBMITTED("待处理"),
    ASSIGNED("已分派"),
    PROCESSING("处理中"),
    REPLIED("已回复"),
    RATED("已评价"),
    CLOSED("已关闭");

    private final String label;

    FeedbackStatus(String label) { this.label = label; }

    public String label() { return label; }

    public static FeedbackStatus parse(String code) {
        if (code == null || code.isBlank()) throw new BizException(ErrorCode.PARAM_INVALID, "反馈状态不能为空");
        return Arrays.stream(values()).filter(value -> value.name().equalsIgnoreCase(code.trim()))
                .findFirst().orElseThrow(() -> new BizException(ErrorCode.PARAM_INVALID, "未知的反馈状态：" + code));
    }

    public static String labelOf(String code) {
        return Arrays.stream(values()).filter(value -> value.name().equals(code))
                .map(FeedbackStatus::label).findFirst().orElse(code);
    }
}
