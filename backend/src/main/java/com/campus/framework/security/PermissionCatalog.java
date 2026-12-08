package com.campus.framework.security;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Static baseline permissions of the eight contracted roles; page codes are added from sys_role. */
public final class PermissionCatalog {
    private static final Map<String, Set<String>> BASE = Map.of(
            "student", Set.of("identity:self", "space:read", "system:dict:read", "file:own", "academic:self"),
            "teacher", Set.of("identity:self", "space:read", "system:dict:read", "file:own", "academic:teaching"),
            "counselor", Set.of("identity:self", "identity:read", "space:read", "system:dict:read", "file:read", "activity:manage", "analytics:read"),
            "academic", Set.of("identity:self", "identity:read", "identity:write", "space:read",
                    "system:read", "system:param:write", "system:dict:read", "system:dict:write",
                    "system:audit:read", "file:read", "academic:manage", "analytics:read"),
            "logistics", Set.of("identity:self", "space:read", "space:write", "system:dict:read", "file:read", "resource:manage", "reservation:manage", "reservation:checkin", "analytics:read"),
            "technician", Set.of("identity:self", "space:read", "system:dict:read", "file:read"),
            "operator", Set.of("identity:self", "space:read", "system:dict:read", "file:read", "resource:manage", "reservation:manage", "reservation:checkin", "reservation:checkin:backfill", "activity:manage", "analytics:read"),
            "admin", Set.of("identity:self", "identity:read", "identity:write", "space:read", "space:write",
                    "system:read", "system:param:write", "system:dict:read", "system:dict:write",
                    "system:audit:read", "file:upload", "file:read", "file:any", "identity:admin", "academic:manage", "analytics:read",
                    "resource:manage", "reservation:manage", "reservation:manage:all", "reservation:checkin",
                    "reservation:checkin:backfill", "activity:manage"));

    private PermissionCatalog() {}

    public static Set<String> forRole(String role) {
        Set<String> permissions = new LinkedHashSet<>(BASE.getOrDefault(role, Set.of("identity:self")));
        if ("admin".equals(role)) permissions.addAll(Arrays.asList("page:A01", "page:A03", "page:A04",
                "page:A05", "page:A06", "page:A37", "page:A38", "page:A39", "page:A40"));
        return Set.copyOf(permissions);
    }
}
