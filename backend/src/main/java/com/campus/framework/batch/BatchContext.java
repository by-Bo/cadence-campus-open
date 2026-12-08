package com.campus.framework.batch;

import com.campus.framework.security.AuthContext.Actor;
import java.util.Map;

/**
 * 批次业务上下文：业务类型、当前操作人（真实 AuthContext 取得的 Actor），
 * 以及该业务的必填上下文（如教学班 ID）。
 *
 * <p>Actor 只在内存中传递，落库只保存 {@link #operatorId()}；
 * 确认阶段会用当次请求的 Actor 重新构造上下文。</p>
 */
public record BatchContext(String bizType, Actor actor, Map<String, String> attributes) {

    public BatchContext {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    public String operatorId() {
        return actor == null ? null : actor.accountId();
    }

    public String require(String key) {
        String value = attributes.get(key);
        if (value == null || value.isBlank()) {
            throw new com.campus.common.exception.BizException(
                    com.campus.common.api.ErrorCode.PARAM_INVALID, "批次缺少业务上下文：" + key);
        }
        return value;
    }

    public String get(String key) {
        return attributes.get(key);
    }
}
