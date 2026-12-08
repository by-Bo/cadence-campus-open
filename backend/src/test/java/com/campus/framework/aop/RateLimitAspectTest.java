package com.campus.framework.aop;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.framework.security.AuthContext.Actor;
import java.util.List;
import java.util.Set;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RateLimitAspectTest {
    @Test void peerAndVerifiedAccountHaveIndependentHashedLimits() {
        var actor = new Actor("account-one", "student", "session", List.of(), Set.of());
        var keys = RateLimitAspect.keys("assistant", "192.0.2.1", actor);
        var nextPeerKeys = RateLimitAspect.keys("assistant", "192.0.2.2", actor);
        assertEquals(2, keys.size());
        assertNotEquals(keys.get(0), nextPeerKeys.get(0));
        assertEquals(keys.get(1), nextPeerKeys.get(1));
        assertFalse(keys.toString().contains(actor.accountId()));
        assertFalse(keys.toString().contains("192.0.2.1"));
        assertEquals(1, RateLimitAspect.keys("login", "192.0.2.1", null).size());
    }
    @SuppressWarnings("unchecked")
    @Test void missingRedisRejectsBeforeBusinessLogic() throws Throwable {
        var access = mock(ActorAccess.class);
        ObjectProvider<StringRedisTemplate> redis = mock(ObjectProvider.class);
        var point = mock(ProceedingJoinPoint.class);
        var limiter = new RateLimitAspect(access, redis);
        var rule = Fixture.class.getDeclaredMethod("login").getAnnotation(RateLimit.class);
        assertEquals(ErrorCode.SYS_UNAVAILABLE_DEPENDENCY, assertThrows(BizException.class, () -> limiter.limit(point, rule)).code());
        verify(point, never()).proceed();
    }
    static class Fixture { @RateLimit(value="login", authenticated=false) public void login() {} }
}
