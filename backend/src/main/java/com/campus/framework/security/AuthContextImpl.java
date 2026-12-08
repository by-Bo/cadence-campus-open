package com.campus.framework.security;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Resolves the actor from the authenticated server-side session only. */
@Component
public class AuthContextImpl implements AuthContext {
    @Override
    public Actor requireActor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Actor actor)) {
            throw new BizException(ErrorCode.AUTH_UNAUTHORIZED);
        }
        return actor;
    }
}
