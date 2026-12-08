package com.campus.common.exception;

import com.campus.common.api.ErrorCode;
import java.util.Objects;

public class BizException extends RuntimeException {
    private final ErrorCode code;
    private final Object detail;
    public BizException(ErrorCode code) { this(code, code.message(), null); }
    public BizException(ErrorCode code, String message) { this(code, message, null); }
    public BizException(ErrorCode code, String message, Object detail) {
        super(message);
        this.code = Objects.requireNonNull(code);
        if (code == ErrorCode.OK) throw new IllegalArgumentException("Success is not an error");
        this.detail = detail;
    }
    public ErrorCode code() { return code; }
    public Object detail() { return detail; }
}
