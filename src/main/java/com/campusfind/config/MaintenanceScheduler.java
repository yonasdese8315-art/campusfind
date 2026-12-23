package com.campusfind.config;

import com.campusfind.repository.PasswordResetTokenRepository;
import com.campusfind.security.LoginAttemptService;
import com.campusfind.security.RevokedTokenRepository;
import com.campusfind.service.PasswordResetOTPService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Periodic housekeeping for expired OTPs, reset tokens, revoked JWTs, and old login attempt records.
 */
@Component
public class MaintenanceScheduler {
    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);

    private final PasswordResetOTPService otpService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final LoginAttemptService loginAttemptService;
    private final RevokedTokenRepository revokedTokenRepository;

    public MaintenanceScheduler(
            PasswordResetOTPService otpService,
            PasswordResetTokenRepository passwordResetTokenRepository,
            LoginAttemptService loginAttemptService,
            RevokedTokenRepository revokedTokenRepository) {
        this.otpService = otpService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.loginAttemptService = loginAttemptService;
        this.revokedTokenRepository = revokedTokenRepository;
    }

    @Scheduled(fixedDelayString = "${app.maintenance.cleanup-interval-ms:3600000}", initialDelay = 60_000L)
    @Transactional
    public void runCleanup() {
        int otpsDeleted = otpService.cleanupExpiredOTPs();
        passwordResetTokenRepository.deleteByExpiryDateBefore(LocalDateTime.now(ZoneOffset.UTC));
        int attemptsDeleted = loginAttemptService.cleanupOldAttempts();
        long revokedDeleted = revokedTokenRepository.deleteByExpiresAtEpochSecondsLessThanEqual(
                Instant.now().getEpochSecond());

        if (otpsDeleted > 0 || attemptsDeleted > 0 || revokedDeleted > 0) {
            log.info("Maintenance cleanup completed: otps={}, loginAttempts={}, revokedTokens={}",
                    otpsDeleted, attemptsDeleted, revokedDeleted);
        }
    }
}
