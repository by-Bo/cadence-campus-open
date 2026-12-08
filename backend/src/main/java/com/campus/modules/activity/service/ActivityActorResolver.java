package com.campus.modules.activity.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import com.campus.framework.security.AuthContext.Actor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class ActivityActorResolver {
    private final ObjectProvider<AuthContext> contexts;

    public ActivityActorResolver(ObjectProvider<AuthContext> contexts) {
        this.contexts = contexts;
    }

    public Actor requireActor() {
        AuthContext context = contexts.getIfAvailable();
        if (context == null) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY,
                    "身份认证链尚未接入，无法执行活动业务");
        }
        return context.requireActor();
    }
}
