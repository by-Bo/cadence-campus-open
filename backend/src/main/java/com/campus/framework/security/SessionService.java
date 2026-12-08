package com.campus.framework.security;

import java.util.Optional;
import java.util.Set;

/** Redis-backed session lifecycle. No client-supplied identity is ever trusted. */
public interface SessionService {
    SessionData issue(String accountId, String role, java.util.List<AuthContext.Scope> scopes,
                      Set<String> permissions, boolean mustChangePassword, long tokenVersion);

    Optional<SessionData> find(String token);

    void delete(String token);

    /** Invalidate every session of an account (password change, disable, role revocation). */
    void deleteAll(String accountId);
}
