package com.campusfind.service;

import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.entity.PasswordResetOTP;
import com.campusfind.repository.PasswordResetOTPRepository;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Service for managing hashed password reset OTP (One-Time Password) codes.
 */
@Service
public class PasswordResetOTPService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetOTPService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_REQUESTS_PER_HOUR = 3;

    private final PasswordResetOTPRepository otpRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordResetService passwordResetService;
    private final PasswordResetRateLimiter rateLimiter;
    private final OtpHasher otpHasher;
    private final TransactionOperations transactionOperations;
    private final int otpExpirySeconds;

    public PasswordResetOTPService(
            PasswordResetOTPRepository otpRepository,
            UserRepository userRepository,
            EmailService emailService,
            PasswordResetService passwordResetService,
            PasswordResetRateLimiter rateLimiter,
            OtpHasher otpHasher,
            TransactionOperations transactionOperations,
            @Value("${app.password-reset.otp-expiry-seconds:300}") int otpExpirySeconds) {
        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordResetService = passwordResetService;
        this.rateLimiter = rateLimiter;
        this.otpHasher = otpHasher;
        this.transactionOperations = transactionOperations;
        this.otpExpirySeconds = Math.max(30, otpExpirySeconds);
    }

    /**
     * Generates a hashed OTP in a short DB transaction, sends the plaintext code OUTSIDE the DB transaction,
     * and applies IP+email rate limiting before querying the user table to prevent account enumeration.
     */
    public LocalDateTime generateAndSendOTP(String email, String remoteAddress) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);

        if (!rateLimiter.allow(normalizedEmail, remoteAddress, System.currentTimeMillis())) {
            log.warn("Rate limit exceeded for password reset OTP request");
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many verification code requests. Please wait before trying again.");
        }

        if (!emailService.isMailConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured yet. Set BREVO_API_KEY (recommended over HTTPS port 443), RESEND_API_KEY, or SMTP credentials (EMAIL_USERNAME + 16-character Gmail App Password EMAIL_PASSWORD) and restart the backend.");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime initialExpiresAt = now.plusSeconds(otpExpirySeconds);

        PendingOtp pending = transactionOperations.execute(status -> {
            Optional<User> userOpt = userRepository.findByEmailIgnoreCase(normalizedEmail)
                    .filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE);

            if (userOpt.isEmpty()) {
                log.info("OTP requested for non-existent or inactive email; returning generic accepted response");
                return null;
            }

            User user = userOpt.get();
            LocalDateTime oneHourAgo = now.minusHours(1);
            long recentRequests = otpRepository.countByUserAndPurposeAndCreatedAtAfter(
                    user, PasswordResetOTP.PURPOSE_PASSWORD_RESET, oneHourAgo);
            if (recentRequests >= MAX_REQUESTS_PER_HOUR) {
                // Return generic accepted response instead of leaking account existence via 429.
                log.warn("Per-user DB OTP limit reached; returning generic accepted response");
                return null;
            }

            otpRepository.invalidateActiveOtpsForUserAndPurpose(user, PasswordResetOTP.PURPOSE_PASSWORD_RESET);

            String otpCode = generateOTPCode();
            String otpHash = otpHasher.hash(user.getUserId(), PasswordResetOTP.PURPOSE_PASSWORD_RESET, otpCode);
            PasswordResetOTP otp = new PasswordResetOTP(
                    user, otpHash, initialExpiresAt, PasswordResetOTP.PURPOSE_PASSWORD_RESET);
            otp.setCreatedAt(now);
            PasswordResetOTP saved = otpRepository.saveAndFlush(otp);
            return new PendingOtp(saved.getOtpId(), user.getEmail(), otpCode);
        });

        if (pending == null) {
            return initialExpiresAt;
        }

        EmailService.DeliveryResult result = emailService.sendOTPEmailWithDeadline(
                pending.recipientEmail(), pending.otpCode(), otpExpirySeconds);

        if (!result.sent()) {
            transactionOperations.executeWithoutResult(status -> otpRepository.deleteById(pending.otpId()));
            HttpStatus statusCode = result.reason() == EmailService.FailureReason.TIMEOUT
                    ? HttpStatus.GATEWAY_TIMEOUT
                    : result.reason() == EmailService.FailureReason.NOT_CONFIGURED
                    ? HttpStatus.SERVICE_UNAVAILABLE
                    : HttpStatus.BAD_GATEWAY;
            throw new ResponseStatusException(statusCode, result.message());
        }

        LocalDateTime deliveredExpiresAt = LocalDateTime.now(ZoneOffset.UTC).plusSeconds(otpExpirySeconds);
        transactionOperations.executeWithoutResult(status ->
                otpRepository.findById(pending.otpId()).ifPresent(otp -> {
                    otp.setExpiresAt(deliveredExpiresAt);
                    otpRepository.save(otp);
                }));

        log.info("Password reset OTP sent in {}ms (expires in {}s)", result.elapsedMs(), otpExpirySeconds);
        return deliveredExpiresAt;
    }

    /**
     * Verify the latest active hashed OTP code for password reset and issue a single-use SHA-256 reset token.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public VerifyOTPResult verifyOTP(String email, String code) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        String normalizedCode = code == null ? "" : code.trim();

        if (!normalizedCode.matches("\\d{6}")) {
            throw new BadRequestException("Please enter a valid 6-digit verification code.");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification code. Please request a new one."));

        PasswordResetOTP otp = otpRepository
                .findFirstByUserAndPurposeAndUsedFalseOrderByCreatedAtDesc(user, PasswordResetOTP.PURPOSE_PASSWORD_RESET)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification code. Please request a new one."));

        if (otp.isExpired()) {
            otp.setUsed(true);
            otpRepository.save(otp);
            throw new BadRequestException("This verification code has expired. Please request a new one.");
        }

        if (otp.getAttemptCount() >= MAX_ATTEMPTS) {
            otp.setUsed(true);
            otpRepository.save(otp);
            throw new BadRequestException("Maximum verification attempts exceeded. Please request a new code.");
        }

        otp.incrementAttemptCount();

        boolean matches = otpHasher.matches(
                otp.getOtpCode(),
                user.getUserId(),
                PasswordResetOTP.PURPOSE_PASSWORD_RESET,
                normalizedCode);

        if (!matches) {
            int remaining = Math.max(0, MAX_ATTEMPTS - otp.getAttemptCount());
            if (remaining == 0) {
                otp.setUsed(true);
                otpRepository.save(otp);
                throw new BadRequestException("Maximum verification attempts exceeded. Please request a new code.");
            }
            otpRepository.save(otp);
            throw new BadRequestException("Incorrect code. " + remaining + " attempt" + (remaining == 1 ? "" : "s") + " remaining.");
        }

        otp.setVerifiedAt(LocalDateTime.now(ZoneOffset.UTC));
        otp.setUsed(true);
        otpRepository.save(otp);

        String resetToken = passwordResetService.createResetTokenForUser(user);
        log.info("Password reset OTP verified and single-use reset token issued");
        return new VerifyOTPResult(otp.getOtpId(), resetToken);
    }

    private String generateOTPCode() {
        int code = 100000 + RANDOM.nextInt(900000);
        return String.valueOf(code);
    }

    @Transactional
    public int cleanupExpiredOTPs() {
        LocalDateTime cutoff = LocalDateTime.now(ZoneOffset.UTC).minusHours(1);
        int deleted = otpRepository.deleteExpiredOTPs(cutoff);
        if (deleted > 0) {
            log.info("Cleaned up {} expired OTPs", deleted);
        }
        return deleted;
    }

    public int getOTPExpirySeconds() {
        return otpExpirySeconds;
    }

    private record PendingOtp(Long otpId, String recipientEmail, String otpCode) {}

    public record VerifyOTPResult(Long otpId, String resetToken) {}
}
