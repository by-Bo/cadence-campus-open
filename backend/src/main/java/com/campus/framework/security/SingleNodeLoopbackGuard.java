package com.campus.framework.security;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Refuse to activate local-only session storage on a non-loopback server address. */
@Component
@Profile("dev & single-node")
public class SingleNodeLoopbackGuard {
    private final String address;
    public SingleNodeLoopbackGuard(@Value("${server.address:}") String address) { this.address = address; }
    @PostConstruct
    void verify() {
        if (!"127.0.0.1".equals(address) && !"::1".equals(address))
            throw new IllegalStateException("single-node development must bind to loopback only");
    }
}
