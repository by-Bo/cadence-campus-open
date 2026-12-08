package com.campus.framework.security;

/** Implemented by identity owner so permission changes take effect without re-login. */
public interface SessionStateProvider {
    SessionState state(String accountId, String activeRole);
}
