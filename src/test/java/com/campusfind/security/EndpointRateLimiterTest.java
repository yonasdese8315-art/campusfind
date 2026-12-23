package com.campusfind.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EndpointRateLimiterTest {
    @Test
    void throttlesPerScopeAndIpAndResetsAfterWindow() {
        EndpointRateLimiter limiter = new EndpointRateLimiter();
        long start = 1_000_000L;

        assertTrue(limiter.allow("login", "10.0.0.1", 2, 60_000L, start));
        assertTrue(limiter.allow("login", "10.0.0.1", 2, 60_000L, start + 1_000L));
        assertFalse(limiter.allow("login", "10.0.0.1", 2, 60_000L, start + 2_000L));
        // Different IP or scope is independent
        assertTrue(limiter.allow("login", "10.0.0.2", 2, 60_000L, start + 2_000L));
        assertTrue(limiter.allow("register", "10.0.0.1", 2, 60_000L, start + 2_000L));
        // Resets once the window elapses
        assertTrue(limiter.allow("login", "10.0.0.1", 2, 60_000L, start + 61_000L));
    }
}
