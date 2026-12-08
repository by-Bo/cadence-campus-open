package com.campus.framework.security;

import java.util.List;
import java.util.Set;

/** Server-side session snapshot; the token is an opaque random value stored in Redis. */
public record SessionData(String token, String accountId, String role,
                          List<AuthContext.Scope> scopes, Set<String> permissions,
                          boolean mustChangePassword, long expiresAt, long tokenVersion) {}
