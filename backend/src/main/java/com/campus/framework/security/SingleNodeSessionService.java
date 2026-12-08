package com.campus.framework.security;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.util.*;

/** Explicit loopback development mode only. Real DB identities, opaque revocable server sessions. */
@Service
@Profile("dev & single-node")
public class SingleNodeSessionService implements SessionService {
    private static final int MAX_SESSIONS = 20_000;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, SessionData> sessions = new HashMap<>();
    private final long ttlMillis;

    public SingleNodeSessionService(@Value("${campus.session.ttl-seconds:28800}") long ttlSeconds) {
        if (ttlSeconds < 1 || ttlSeconds > 86400) throw new IllegalArgumentException("Invalid session TTL");
        this.ttlMillis = ttlSeconds * 1000L;
    }

    @Override
    public synchronized SessionData issue(String accountId, String role, List<AuthContext.Scope> scopes,
                                          Set<String> permissions, boolean mustChangePassword, long tokenVersion) {
        long now = System.currentTimeMillis();
        sessions.values().removeIf(s -> s.expiresAt() <= now);
        if (sessions.size() >= MAX_SESSIONS)
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "本机会话容量已满");
        byte[] bytes = new byte[32];
        String token;
        do { random.nextBytes(bytes); token = HexFormat.of().formatHex(bytes); } while (sessions.containsKey(token));
        SessionData result = new SessionData(token, accountId, role, List.copyOf(scopes), Set.copyOf(permissions),
                mustChangePassword, now + ttlMillis, tokenVersion);
        sessions.put(token, result);
        return result;
    }

    @Override
    public synchronized Optional<SessionData> find(String token) {
        if (token == null || token.length() != 64) return Optional.empty();
        SessionData session = sessions.get(token);
        if (session == null) return Optional.empty();
        if (session.expiresAt() <= System.currentTimeMillis()) {
            sessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    @Override
    public synchronized void delete(String token) { if (token != null) sessions.remove(token); }

    @Override
    public synchronized void deleteAll(String accountId) {
        sessions.values().removeIf(s -> Objects.equals(s.accountId(), accountId));
    }
}
