package com.campusfind.service;

import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.entity.PasswordResetToken;
import com.campusfind.repository.PasswordResetTokenRepository;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String INVALID_LINK_MESSAGE = "This password reset link is invalid or expired. Request a new one.";

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final PasswordResetRateLimiter rateLimiter;
    private final String frontendBaseUrl;

    public PasswordResetService(PasswordResetTokenRepository tokenRepository,
                                UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                EmailService emailService,
                                PasswordResetRateLimiter rateLimiter,
                                @Value("${app.frontend.base-url:http://localhost:5173}") String frontendBaseUrl) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.rateLimiter = rateLimiter;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    @Transactional
    public String requestPasswordReset(String email, String remoteAddress, boolean includeLocalDevLink) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        if (!rateLimiter.allow(normalizedEmail, remoteAddress, System.currentTimeMillis())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many password reset requests. Please try again later.");
        }

        if (!includeLocalDevLink && !emailService.isMailConfigured()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email delivery is not configured yet. Set BREVO_API_KEY (recommended over HTTPS port 443), RESEND_API_KEY, or SMTP credentials (EMAIL_USERNAME + 16-character Gmail App Password EMAIL_PASSWORD) and restart the backend.");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .filter(candidate -> candidate.getAccountStatus() == AccountStatus.ACTIVE)
                .orElse(null);
        if (user == null) return null;

        String rawToken = createResetTokenForUser(user);

        String resetLink = UriComponentsBuilder.fromUriString(frontendBaseUrl)
                .path("/forgot-password")
                .queryParam("token", rawToken)
                .build()
                .toUriString();

        if (includeLocalDevLink) {
            return resetLink;
        }

        if (!emailService.sendPasswordResetEmail(user.getEmail(), resetLink)) {
            tokenRepository.deleteByUser(user);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not send the password reset email right now. Please verify the mail settings and try again.");
        }
        return null;
    }

    /**
     * Issues a single-use SHA-256-hashed reset token for an already verified user (e.g. after OTP check).
     */
    @Transactional
    public String createResetTokenForUser(User user) {
        String rawToken = createRawToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setTokenHash(hashToken(rawToken));
        resetToken.setUser(user);
        resetToken.setExpiryDate(LocalDateTime.now(ZoneOffset.UTC).plusMinutes(15));
        resetToken.setUsed(false);
        resetToken = tokenRepository.saveAndFlush(resetToken);
        tokenRepository.deleteByUserAndIdNot(user, resetToken.getId());
        return rawToken;
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new BadRequestException(INVALID_LINK_MESSAGE);
        }

        PasswordResetToken resetToken = tokenRepository
                .findValidForUpdate(hashToken(token), LocalDateTime.now(ZoneOffset.UTC))
                .orElseThrow(() -> new BadRequestException(INVALID_LINK_MESSAGE));

        User user = resetToken.getUser();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(now);
        userRepository.save(user);

        resetToken.setUsed(true);
        tokenRepository.save(resetToken);
        tokenRepository.deleteByUserAndIdNot(user, resetToken.getId());
        log.info("A CampusFind password reset was completed");
    }

    private String createRawToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
