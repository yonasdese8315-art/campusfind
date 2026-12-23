package com.campusfind.service;

import com.campusfind.common.validation.InputNormalizer;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.Map;

/** In-process throttle for the public password-recovery endpoints. */
@Component
public class PasswordResetRateLimiter {
    private static final long WINDOW_MILLIS = Duration.ofHours(1).toMillis();
    private static final int MAX_PER_IP = 10;
    private static final int MAX_PER_EMAIL = 3;

    private final Map<String, Window> windows = new HashMap<>();
    private int requestsSinceCleanup;

    public synchronized boolean allow(String email, String remoteAddress, long nowMillis) {
        if (++requestsSinceCleanup >= 128 || windows.size() > 10_000) {
            windows.entrySet().removeIf(entry -> isExpired(entry.getValue(), nowMillis));
            requestsSinceCleanup = 0;
        }

        String ip = remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
        String emailKey = "email:" + sha256(InputNormalizer.normalizeEmail(email));
        return consume("ip:" + ip, MAX_PER_IP, nowMillis)
                && consume(emailKey, MAX_PER_EMAIL, nowMillis);
    }

    private boolean consume(String key, int limit, long nowMillis) {
        Window current = windows.get(key);
        if (current == null || isExpired(current, nowMillis)) {
            windows.put(key, new Window(nowMillis, 1));
            return true;
        }
        if (current.count() >= limit) return false;
        windows.put(key, new Window(current.startedAt(), current.count() + 1));
        return true;
    }

    private boolean isExpired(Window window, long nowMillis) {
        return nowMillis < window.startedAt() || nowMillis - window.startedAt() >= WINDOW_MILLIS;
    }

    private String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private record Window(long startedAt, int count) { }
}
