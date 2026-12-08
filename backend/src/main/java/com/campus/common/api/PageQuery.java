package com.campus.common.api;

import com.campus.common.exception.BizException;

public record PageQuery(int page, int size) {
    public PageQuery {
        if (page < 1 || size < 1 || size > 100) {
            throw new BizException(ErrorCode.PARAM_INVALID, "page 从 1 开始，size 为 1–100");
        }
    }
    public static PageQuery defaults() { return new PageQuery(1, 20); }
    public long offset() { return (long) (page - 1) * size; }
}
