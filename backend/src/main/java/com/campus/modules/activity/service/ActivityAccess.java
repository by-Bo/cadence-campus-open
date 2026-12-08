package com.campus.modules.activity.service;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ActivityAccess {
    private static final Set<String> MANAGERS = Set.of("admin", "operator", "counselor");

    public void requireManage(Actor actor) {
        String role = actor.role() == null ? "" : actor.role().toLowerCase(Locale.ROOT);
        if (!MANAGERS.contains(role) && !actor.permissions().contains("activity:manage")) {
            throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        }
    }
}
