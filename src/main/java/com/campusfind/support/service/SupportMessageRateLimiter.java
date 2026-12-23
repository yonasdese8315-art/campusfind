package com.campusfind.support.service;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/** Basic per-remote-address throttle for the unauthenticated contact form. */
@Component
public class SupportMessageRateLimiter {
    private static final int MAX_SUBMISSIONS = 5;
    private static final long WINDOW_MILLIS = Duration.ofMinutes(15).toMillis();
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public boolean allow(String remoteAddress, long nowMillis) {
        String key = remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
        AtomicBoolean allowed = new AtomicBoolean();
        windows.compute(key, (ignored, current) -> {
            if (current == null || nowMillis - current.startedAt() >= WINDOW_MILLIS || nowMillis < current.startedAt()) {
                allowed.set(true);
                return new Window(nowMillis, 1);
            }
            if (current.count() >= MAX_SUBMISSIONS) {
                allowed.set(false);
                return current;
            }
            allowed.set(true);
            return new Window(current.startedAt(), current.count() + 1);
        });
        return allowed.get();
    }

    private record Window(long startedAt, int count) { }
}
