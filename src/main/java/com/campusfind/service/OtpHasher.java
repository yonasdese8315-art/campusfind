package com.campusfind.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Computes domain-separated HMAC-SHA256 digests for short-lived numeric OTP codes
 * so plaintext OTP values are never persisted in the database.
 */
@Component
public class OtpHasher {
    private static final String ALGORITHM = "HmacSHA256";
    private final byte[] secretKey;

    public OtpHasher(@Value("${app.otp.hash-secret:${app.jwt.secret}}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("OTP hash secret (app.otp.hash-secret or app.jwt.secret) must be configured");
        }
        this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    public String hash(Integer userId, String purpose, String otpCode) {
        String payload = userId + ":" + purpose + ":" + (otpCode == null ? "" : otpCode.trim());
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secretKey, ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute OTP HMAC digest", ex);
        }
    }

    public boolean matches(String storedHash, Integer userId, String purpose, String candidateCode) {
        if (storedHash == null || storedHash.isBlank() || candidateCode == null) {
            return false;
        }
        String candidateHash = hash(userId, purpose, candidateCode);
        return MessageDigest.isEqual(
                storedHash.trim().getBytes(StandardCharsets.UTF_8),
                candidateHash.getBytes(StandardCharsets.UTF_8));
    }
}
