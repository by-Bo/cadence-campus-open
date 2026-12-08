package com.campus.framework.aop;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.*;

/** Atomic sliding windows. Redis outages intentionally fail closed instead of bypassing limits. */
@Aspect
@Component
@Order(10)
public class RateLimitAspect {
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>("""
        local t=redis.call('TIME'); local now=t[1]*1000+math.floor(t[2]/1000)
        local window=tonumber(ARGV[1]); local limit=tonumber(ARGV[2])
        for _,key in ipairs(KEYS) do
            redis.call('ZREMRANGEBYSCORE',key,'-inf',now-window)
            if redis.call('ZCARD',key)>=limit then return 0 end
        end
        for _,key in ipairs(KEYS) do
            redis.call('ZADD',key,now,ARGV[3]); redis.call('PEXPIRE',key,window)
        end
        return 1
        """, Long.class);
    private final ActorAccess actors;
    private final ObjectProvider<StringRedisTemplate> redis;
    private SingleNodeRateLimiter localLimiter;
    @Autowired(required = false)
    void setLocalLimiter(SingleNodeRateLimiter localLimiter) { this.localLimiter = localLimiter; }
    public RateLimitAspect(ActorAccess actors, ObjectProvider<StringRedisTemplate> redis) {
        this.actors = actors; this.redis = redis;
    }
    @Around("@annotation(rule)")
    public Object limit(ProceedingJoinPoint point, RateLimit rule) throws Throwable {
        if (rule.permits() < 1 || rule.seconds() < 1 || rule.value() == null || rule.value().isBlank()) {
            throw new IllegalStateException("Invalid rate-limit configuration");
        }
        Actor actor = rule.authenticated() ? actors.require() : null;
        var req = RequestContextHolder.getRequestAttributes();
        // Never trust caller-controlled X-Forwarded-For. A trusted reverse proxy can configure the
        // servlet container to expose its validated peer address.
        String ip = req instanceof ServletRequestAttributes attrs ? attrs.getRequest().getRemoteAddr() : "internal";
        List<String> keys = keys(rule.value(), ip, actor);
        Long allowed;
        try {
            allowed = localLimiter != null
                    ? (localLimiter.allow(keys, rule.seconds()*1000L, rule.permits()) ? 1L : 0L)
                    : ActorAccess.dependency(redis).execute(SCRIPT, keys, String.valueOf(rule.seconds()*1000L),
                    String.valueOf(rule.permits()), UUID.randomUUID().toString());
        } catch (RuntimeException e) {
            throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, "限流服务暂不可用");
        }
        if (allowed == null) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
        if (allowed == 0L) throw new BizException(ErrorCode.AUTH_RATE_LIMIT);
        if (allowed != 1L) throw new BizException(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY);
        return point.proceed();
    }
    static List<String> keys(String name, String ip, Actor actor) {
        // Single hash-tag per rule keeps both keys together for an atomic Redis Cluster script.
        // Hash identifiers to avoid exposing account and peer identifiers as plain Redis keys.
        String prefix = "campus:rate:{" + IdempotentAspect.hash(name) + "}:";
        List<String> keys = new ArrayList<>();
        keys.add(prefix + "ip:" + IdempotentAspect.hash(String.valueOf(ip)));
        if (actor != null) keys.add(prefix + "account:" + IdempotentAspect.hash(actor.accountId()));
        return List.copyOf(keys);
    }
}
