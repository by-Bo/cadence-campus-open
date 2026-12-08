package com.campus.framework.security;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;

@Service
@Profile("!(dev & single-node)")
public class RedisSessionService implements SessionService {
    private static final String KEY = "campus:session:";
    private static final String INDEX = "campus:session:account:";

    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final long ttlSeconds;

    public RedisSessionService(StringRedisTemplate redis, ObjectMapper json,
                               @Value("${campus.session.ttl-seconds:28800}") long ttlSeconds) {
        this.redis = redis;
        this.json = json;
        this.ttlSeconds = ttlSeconds;
    }

    @Override
    public SessionData issue(String accountId, String role, List<AuthContext.Scope> scopes,
                             Set<String> permissions, boolean mustChangePassword, long tokenVersion) {
        String token = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        long expiresAt = System.currentTimeMillis() + ttlSeconds * 1000L;
        SessionData session = new SessionData(token, accountId, role, scopes, permissions,
                mustChangePassword, expiresAt, tokenVersion);
        try {
            redis.opsForValue().set(KEY + token, json.writeValueAsString(session), Duration.ofSeconds(ttlSeconds));
            redis.opsForSet().add(INDEX + accountId, token);
            redis.expire(INDEX + accountId, Duration.ofSeconds(ttlSeconds + 3600));
        } catch (JsonProcessingException | RuntimeException exception) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "会话服务暂不可用");
        }
        return session;
    }

    @Override
    public Optional<SessionData> find(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        try {
            String value = redis.opsForValue().get(KEY + token);
            if (value == null) return Optional.empty();
            SessionData session = json.readValue(value, SessionData.class);
            if (session.expiresAt() <= System.currentTimeMillis()) {
                delete(token);
                return Optional.empty();
            }
            return Optional.of(session);
        } catch (JsonProcessingException exception) {
            return Optional.empty();
        } catch (RuntimeException exception) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "会话服务暂不可用");
        }
    }

    @Override
    public void delete(String token) {
        try {
            String value = redis.opsForValue().get(KEY + token);
            redis.delete(KEY + token);
            if (value != null) {
                SessionData session = json.readValue(value, SessionData.class);
                redis.opsForSet().remove(INDEX + session.accountId(), token);
            }
        } catch (JsonProcessingException ignored) {
            redis.delete(KEY + token);
        } catch (RuntimeException exception) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "会话服务暂不可用");
        }
    }

    @Override
    public void deleteAll(String accountId) {
        try {
            String indexKey = INDEX + accountId;
            Set<String> tokens = redis.opsForSet().members(indexKey);
            if (tokens != null && !tokens.isEmpty()) {
                redis.delete(tokens.stream().map(token -> KEY + token).toList());
            }
            redis.delete(indexKey);
        } catch (RuntimeException exception) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "会话服务暂不可用");
        }
    }
}
