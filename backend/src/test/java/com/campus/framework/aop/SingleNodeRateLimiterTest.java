package com.campus.framework.aop;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SingleNodeRateLimiterTest {
    @Test void allLimitsAreCheckedAtomicallyBeforeConsuming() {
        var limit = new SingleNodeRateLimiter();
        assertTrue(limit.allow(List.of("ipA","account"),60000,1));
        assertFalse(limit.allow(List.of("ipB","account"),60000,1));
        assertTrue(limit.allow(List.of("ipB"),60000,1));
        assertFalse(limit.allow(List.of("ipA"),60000,1));
    }
}
