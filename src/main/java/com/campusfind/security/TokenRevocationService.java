package com.campusfind.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/** Stores JWT revocations durably until each token expires. */
@Service
public class TokenRevocationService {
    private final RevokedTokenRepository revokedTokenRepository;

    public TokenRevocationService(RevokedTokenRepository revokedTokenRepository) {
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Transactional
    public void revoke(String tokenKey, long expiresAtEpochSeconds) {
        if (tokenKey == null || tokenKey.isBlank()) {
            return;
        }
        long now = Instant.now().getEpochSecond();
        revokedTokenRepository.deleteByExpiresAtEpochSecondsLessThanEqual(now);
        if (expiresAtEpochSeconds > now) {
            revokedTokenRepository.save(new RevokedToken(tokenKey, expiresAtEpochSeconds));
        }
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String tokenKey) {
        if (tokenKey == null || tokenKey.isBlank()) {
            return false;
        }
        return revokedTokenRepository.existsByTokenKeyAndExpiresAtEpochSecondsGreaterThan(
                tokenKey,
                Instant.now().getEpochSecond()
        );
    }

    public static String fallbackKey(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
