package com.campus.framework.security;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SingleNodeSessionServiceTest {
    @Test void opaqueSessionsAndRevocation() {
        var service = new SingleNodeSessionService(60);
        var a = service.issue("a","student",List.of(),Set.of("read"),false,2);
        var b = service.issue("a","student",List.of(),Set.of(),false,2);
        var c = service.issue("b","teacher",List.of(),Set.of(),false,3);
        assertEquals(64,a.token().length());
        assertNotEquals(a.token(),b.token());
        assertEquals("a",service.find(a.token()).orElseThrow().accountId());
        assertTrue(service.find("fake-token").isEmpty());
        service.deleteAll("a");
        assertTrue(service.find(a.token()).isEmpty());
        assertTrue(service.find(b.token()).isEmpty());
        assertTrue(service.find(c.token()).isPresent());
        service.delete(c.token());
        assertTrue(service.find(c.token()).isEmpty());
    }
}
