package com.campus.modules.leave.model;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.util.Arrays;

/** Leave request state machine. Only the transitions declared here are legal. */
public enum LeaveStatus {
    PENDING("待审批"),
    APPROVED("已通过"),
    REJECTED("已驳回"),
    WITHDRAWN("已撤回"),
    CLOSE_PENDING("待销假确认"),
    CLOSED("已销假"),
    EXPIRED("已过期");

    private final String label;

    LeaveStatus(String label) { this.label = label; }

    public String label() { return label; }

    /** Statuses that still hold the requested interval and block an overlapping request. */
    public boolean blocksInterval() { return this == PENDING || this == APPROVED || this == CLOSE_PENDING; }

    public static LeaveStatus parse(String code) {
        if (code == null || code.isBlank()) throw new BizException(ErrorCode.PARAM_INVALID, "请假状态不能为空");
        return Arrays.stream(values()).filter(value -> value.name().equalsIgnoreCase(code.trim()))
                .findFirst()
                .orElseThrow(() -> new BizException(ErrorCode.PARAM_INVALID, "未知的请假状态：" + code));
    }

    public static String labelOf(String code) {
        return Arrays.stream(values()).filter(value -> value.name().equals(code))
                .map(LeaveStatus::label).findFirst().orElse(code);
    }
}
