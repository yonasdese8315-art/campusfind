package com.campusfind.service;

import com.campusfind.entity.PasswordResetOTP;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OtpHasherTest {
    private final OtpHasher hasher = new OtpHasher("unit-test-secret-key-for-hmac-sha256");

    @Test
    void hashesAreDeterministicDomainSeparatedAndNotPlaintext() {
        String resetHash = hasher.hash(42, PasswordResetOTP.PURPOSE_PASSWORD_RESET, "123456");
        String verifyHash = hasher.hash(42, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION, "123456");
        String otherUserHash = hasher.hash(43, PasswordResetOTP.PURPOSE_PASSWORD_RESET, "123456");

        assertEquals(64, resetHash.length());
        assertNotEquals("123456", resetHash);
        assertNotEquals(resetHash, verifyHash);
        assertNotEquals(resetHash, otherUserHash);

        assertTrue(hasher.matches(resetHash, 42, PasswordResetOTP.PURPOSE_PASSWORD_RESET, "123456"));
        assertFalse(hasher.matches(resetHash, 42, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION, "123456"));
        assertFalse(hasher.matches(resetHash, 43, PasswordResetOTP.PURPOSE_PASSWORD_RESET, "123456"));
        assertFalse(hasher.matches(resetHash, 42, PasswordResetOTP.PURPOSE_PASSWORD_RESET, "654321"));
    }
}
