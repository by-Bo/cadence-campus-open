package com.campus.framework.security;

import java.util.List;
import java.util.Set;

/** Fresh account/authorization state resolved on every authenticated request. */
public record SessionState(boolean enabled, long tokenVersion, boolean mustChangePassword,
                           String role, List<String> roles, List<AuthContext.Scope> scopes,
                           Set<String> permissions) {}
