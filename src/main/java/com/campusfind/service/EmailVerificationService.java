package com.campusfind.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.entity.PasswordResetOTP;
import com.campusfind.repository.PasswordResetOTPRepository;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.service.UserService;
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

/**
 * Sends and verifies hashed 6-digit email verification OTP codes for authenticated users.
 */
@Service
public class EmailVerificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_REQUESTS_PER_HOUR = 3;

    private final PasswordResetOTPRepository otpRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final EmailService emailService;
    private final OtpHasher otpHasher;
    private final AuditLogService auditLogService;
    private final TransactionOperations transactionOperations;
    private final int otpExpirySeconds;

    public EmailVerificationService(
            PasswordResetOTPRepository otpRepository,
            UserRepository userRepository,
            UserService userService,
            EmailService emailService,
            OtpHasher otpHasher,
            AuditLogService auditLogService,
            TransactionOperations transactionOperations,
            @Value("${app.password-reset.otp-expiry-seconds:300}") int otpExpirySeconds) {
        this.otpRepository = otpRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.emailService = emailService;
        this.otpHasher = otpHasher;
        this.auditLogService = auditLogService;
        this.transactionOperations = transactionOperations;
        this.otpExpirySeconds = Math.max(30, otpExpirySeconds);
    }

    public LocalDateTime sendVerificationOTP(Integer userId) {
        if (!emailService.isMailConfigured()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured yet. Set BREVO_API_KEY (recommended over HTTPS port 443), RESEND_API_KEY, or SMTP credentials and restart the backend.");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        LocalDateTime initialExpiresAt = now.plusSeconds(otpExpirySeconds);

        PendingOtp pending = transactionOperations.execute(status -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            if (user.getAccountStatus() != AccountStatus.ACTIVE) {
                throw new BadRequestException("Only active accounts can verify their email.");
            }
            if (user.isEmailVerified()) {
                throw new BadRequestException("Your email address is already verified.");
            }

            long recent = otpRepository.countByUserAndPurposeAndCreatedAtAfter(
                    user, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION, now.minusHours(1));
            if (recent >= MAX_REQUESTS_PER_HOUR) {
                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many verification code requests. Please wait before trying again.");
            }

            otpRepository.invalidateActiveOtpsForUserAndPurpose(
                    user, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION);

            String otpCode = String.valueOf(100000 + RANDOM.nextInt(900000));
            String otpHash = otpHasher.hash(
                    user.getUserId(), PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION, otpCode);
            PasswordResetOTP otp = new PasswordResetOTP(
                    user, otpHash, initialExpiresAt, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION);
            otp.setCreatedAt(now);
            PasswordResetOTP saved = otpRepository.saveAndFlush(otp);
            return new PendingOtp(saved.getOtpId(), user.getEmail(), otpCode);
        });

        EmailService.DeliveryResult result = emailService.sendEmailVerificationOTPWithDeadline(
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

        log.info("Email verification OTP sent in {}ms (expires in {}s)", result.elapsedMs(), otpExpirySeconds);
        return deliveredExpiresAt;
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public UserResponse verifyEmailOTP(Integer userId, String code) {
        String normalizedCode = code == null ? "" : code.trim();
        if (!normalizedCode.matches("\\d{6}")) {
            throw new BadRequestException("Please enter a valid 6-digit verification code.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.isEmailVerified()) {
            return userService.getUser(userId);
        }

        PasswordResetOTP otp = otpRepository
                .findFirstByUserAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                        user, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION)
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
                PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION,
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

        user.setEmailVerified(true);
        userRepository.save(user);

        auditLogService.record(user, "EMAIL_VERIFIED", user, null, "Email address verified via OTP");
        return userService.getUser(userId);
    }

    public int getOtpExpirySeconds() {
        return otpExpirySeconds;
    }

    private record PendingOtp(Long otpId, String recipientEmail, String otpCode) {}
}
