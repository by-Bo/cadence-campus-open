package com.campus.framework.aop;

import com.campus.framework.security.AuthContext.Actor;
import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import java.util.Set;

/** Request-thread authorization context. Public audience filtering is a separate domain rule. */
public final class DataScopeContext {
    private static final ThreadLocal<Actor> CURRENT = new ThreadLocal<>();
    private static final Set<String> TYPES = Set.of("ALL", "COLLEGE", "CLASS", "BUILDING", "SPACE", "SELF");
    private DataScopeContext() {}
    public static Actor current() { return CURRENT.get(); }
    public static Actor require() {
        Actor actor = current();
        if (actor == null) throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        return actor;
    }
    static void set(Actor actor) { if (actor == null) CURRENT.remove(); else CURRENT.set(actor); }

    /** Fail closed for unknown scope types and wildcard targets; ALL requires a real ALL:* grant. */
    public static boolean allows(Actor actor, String type, String id) {
        if (actor == null || actor.accountId() == null || type == null || id == null || id.isBlank()
                || !TYPES.contains(type) || ("ALL".equals(type) != "*".equals(id))) return false;
        return actor.scopes().stream().anyMatch(scope ->
                ("ALL".equals(scope.type()) && "*".equals(scope.id()))
                        || (type.equals(scope.type()) && id.equals(scope.id())));
    }
    public static void requireScope(String type, String id) {
        if (!allows(require(), type, id)) throw new BizException(ErrorCode.AUTH_FORBIDDEN);
    }
}
