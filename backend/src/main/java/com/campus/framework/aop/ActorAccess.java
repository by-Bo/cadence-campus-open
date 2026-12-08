package com.campus.framework.aop;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Resolves the actor only through the verified security owner contract. */
@Component
public class ActorAccess {
    private final ObjectProvider<AuthContext> contexts;
    public ActorAccess(ObjectProvider<AuthContext> contexts) { this.contexts = contexts; }

    public AuthContext.Actor require() {
        AuthContext.Actor actor = dependency(contexts).requireActor();
        if (actor == null || blank(actor.accountId()) || blank(actor.role()) || blank(actor.sessionId())) {
            throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        }
        return actor;
    }
    /** Only for security audit of anonymous or unavailable-identity requests; never authorizes a domain operation. */
    public AuthContext.Actor optional() {
        try { return require(); }
        catch (BizException e) {
            if (e.code() == ErrorCode.AUTH_UNAUTHORIZED || e.code() == ErrorCode.SYS_UNAVAILABLE_DEPENDENCY) return null;
            throw e;
        }
    }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    public static <T> T dependency(ObjectProvider<T> provider) {
        T instance = provider.getIfAvailable();
        if (instance == null) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
        return instance;
    }
}
