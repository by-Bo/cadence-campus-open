package com.campus.common.api;

public enum ErrorCode {
    OK(200, "操作成功"),
    PARAM_INVALID(400, "请求参数不正确"),
    PARAM_TIME_SLOT(400, "时段必须为有效的五分钟区间"),
    AUTH_UNAUTHORIZED(401, "请先登录或重新登录"),
    AUTH_FORBIDDEN(403, "没有操作权限"),
    AUTH_FORCE_PWD_CHANGE(403, "请先修改初始密码"),
    BIZ_NOT_FOUND(404, "记录不存在"),
    PARAM_METHOD_NOT_ALLOWED(405, "请求方式不正确"),
    BIZ_CONFLICT_STATE(409, "业务状态已变化，请刷新"),
    BIZ_CONFLICT_OCCUPANCY(409, "场地已被占用，请重新选择"),
    IDEMPOTENCY_PAYLOAD_MISMATCH(409, "同一请求标识不能用于不同内容"),
    AUTH_RATE_LIMIT(429, "操作过于频繁，请稍后重试"),
    SYS_INTERNAL(500, "系统暂时出现异常"),
    SYS_UNAVAILABLE_DEPENDENCY(503, "依赖服务暂不可用");

    private final int status;
    private final String message;
    ErrorCode(int status, String message) {
        this.status = status;
        this.message = message;
    }
    public int status() { return status; }
    public String message() { return message; }
}
