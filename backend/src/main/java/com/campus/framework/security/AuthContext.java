package com.campus.framework.security;

import java.util.List;
import java.util.Set;
import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;

/** Implemented by identity/security owner; derive only from validated server session. */
public interface AuthContext {
    Actor requireActor();

    record Scope(String type, String id) {}
    record Actor(String accountId, String role, String sessionId, List<Scope> scopes, Set<String> permissions) {
        public Actor {
            scopes = List.copyOf(scopes);
            permissions = Set.copyOf(permissions);
        }
        public void requirePermission(String permission) {
            if (!permissions.contains(permission)) throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }
}
