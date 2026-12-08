package com.campus.modules.leave.model;

/** Audit codes written to leave_action. */
public enum LeaveActionCode {
    SUBMIT("提交申请"),
    APPROVE("批准"),
    REJECT("驳回"),
    WITHDRAW("撤回"),
    CLOSE_REQUEST("申请销假"),
    CLOSE_CONFIRM("确认销假"),
    REMIND("逾期催办"),
    EXPIRE("自动过期");

    private final String label;

    LeaveActionCode(String label) { this.label = label; }

    public String label() { return label; }
}
