package com.campus.common.api;

import java.time.Instant;
import org.slf4j.MDC;

public record Result<T>(String code, String message, T data, String traceId, long timestamp) {
    public static <T> Result<T> ok(T data) {
        return of(ErrorCode.OK.name(), ErrorCode.OK.message(), data);
    }
    public static <T> Result<T> failure(ErrorCode error, String message, T detail) {
        return of(error.name(), message == null ? error.message() : message, detail);
    }
    private static <T> Result<T> of(String code, String message, T data) {
        return new Result<>(code, message, data, MDC.get("traceId"), Instant.now().toEpochMilli());
    }
}
