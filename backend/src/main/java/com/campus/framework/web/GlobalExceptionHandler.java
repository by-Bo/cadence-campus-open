package com.campus.framework.web;

import com.campus.common.api.ErrorCode;
import com.campus.common.api.Result;
import com.campus.common.exception.BizException;
import jakarta.validation.ConstraintViolationException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<Result<Object>> business(BizException exception) {
        return error(exception.code(), exception.getMessage(), exception.detail());
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Object>> invalidBody(MethodArgumentNotValidException exception) {
        var fields = exception.getBindingResult().getFieldErrors().stream()
                .map(field -> Map.of("field", field.getField(), "message",
                        field.getDefaultMessage() == null ? "参数有误" : field.getDefaultMessage())).toList();
        return error(ErrorCode.PARAM_INVALID, null, fields);
    }
    @ExceptionHandler({ConstraintViolationException.class, HandlerMethodValidationException.class,
            HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MissingRequestHeaderException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Result<Object>> invalidRequest(Exception ignored) {
        return error(ErrorCode.PARAM_INVALID, null, null);
    }
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Result<Object>> denied(AccessDeniedException ignored) {
        return error(ErrorCode.AUTH_FORBIDDEN, null, null);
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Result<Object>> conflict(DataIntegrityViolationException ignored) {
        return error(ErrorCode.BIZ_CONFLICT_STATE, null, null);
    }
    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<Result<Object>> missing(Exception ignored) {
        return error(ErrorCode.BIZ_NOT_FOUND, null, null);
    }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<Object>> wrongMethod(HttpRequestMethodNotSupportedException ignored) {
        return error(ErrorCode.PARAM_METHOD_NOT_ALLOWED, null, null);
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Object>> unexpected(Exception exception) {
        LOG.error("Unhandled request failure: {}", exception.getClass().getName());
        return error(ErrorCode.SYS_INTERNAL, null, null);
    }
    private ResponseEntity<Result<Object>> error(ErrorCode code, String message, Object detail) {
        return ResponseEntity.status(code.status()).body(Result.failure(code, message, detail));
    }
}
