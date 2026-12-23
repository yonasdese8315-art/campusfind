package com.campusfind.security;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight in-process sliding-window rate limiter keyed by scope and client IP.
 */
@Component
public class EndpointRateLimiter {
    private final Map<String, Window> windows = new HashMap<>();
    private int requestsSinceCleanup;

    public synchronized boolean allow(String scope, String remoteAddress, int maxRequests, long windowMillis) {
        return allow(scope, remoteAddress, maxRequests, windowMillis, System.currentTimeMillis());
    }

    synchronized boolean allow(String scope, String remoteAddress, int maxRequests, long windowMillis, long nowMillis) {
        if (++requestsSinceCleanup >= 256 || windows.size() > 10_000) {
            windows.entrySet().removeIf(entry -> isExpired(entry.getValue(), nowMillis));
            requestsSinceCleanup = 0;
        }
        String ip = (remoteAddress == null || remoteAddress.isBlank()) ? "unknown" : remoteAddress.trim();
        String key = scope + ":" + ip;
        Window current = windows.get(key);
        if (current == null || isExpired(current, nowMillis)) {
            windows.put(key, new Window(nowMillis, windowMillis, 1));
            return true;
        }
        if (current.count() >= maxRequests) {
            return false;
        }
        windows.put(key, new Window(current.startedAt(), windowMillis, current.count() + 1));
        return true;
    }

    private boolean isExpired(Window window, long nowMillis) {
        return nowMillis < window.startedAt() || nowMillis - window.startedAt() >= window.windowMillis();
    }

    private record Window(long startedAt, long windowMillis, int count) {}
}
