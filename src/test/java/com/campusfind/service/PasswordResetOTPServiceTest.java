package com.campusfind.service;

import com.campusfind.common.exception.BadRequestException;
import com.campusfind.entity.PasswordResetOTP;
import com.campusfind.repository.PasswordResetOTPRepository;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionOperations;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetOTPServiceTest {

    @Mock
    private PasswordResetOTPRepository otpRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private PasswordResetService passwordResetService;
    @Mock
    private PasswordResetRateLimiter rateLimiter;

    private OtpHasher otpHasher;
    private PasswordResetOTPService service;

    @BeforeEach
    void setUp() {
        otpHasher = new OtpHasher("test-otp-hmac-secret-value-at-least-32-chars");
        service = new PasswordResetOTPService(
                otpRepository,
                userRepository,
                emailService,
                passwordResetService,
                rateLimiter,
                otpHasher,
                TransactionOperations.withoutTransaction(),
                300);
    }

    @Test
    void generateAndSendOTPRejectsWhenRateLimited() {
        when(rateLimiter.allow(eq("student@gmail.com"), eq("127.0.0.1"), anyLong())).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.generateAndSendOTP("student@gmail.com", "127.0.0.1"));

        assertEquals(429, ex.getStatusCode().value());
        verify(userRepository, never()).findByEmailIgnoreCase(any());
        verify(emailService, never()).sendOTPEmailWithDeadline(any(), any(), anyInt());
    }

    @Test
    void generateAndSendOTPRejectsWhenMailIsNotConfigured() {
        when(rateLimiter.allow(eq("student@gmail.com"), eq("127.0.0.1"), anyLong())).thenReturn(true);
        when(emailService.isMailConfigured()).thenReturn(false);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.generateAndSendOTP("student@gmail.com", "127.0.0.1"));

        assertEquals(503, ex.getStatusCode().value());
        verify(userRepository, never()).findByEmailIgnoreCase(any());
        verify(otpRepository, never()).saveAndFlush(any());
    }

    @Test
    void generateAndSendOTPStoresHmacHashAndInvalidatesPreviousCodes() {
        User user = activeUser(7, "student@gmail.com");
        when(rateLimiter.allow(eq("student@gmail.com"), eq("127.0.0.1"), anyLong())).thenReturn(true);
        when(emailService.isMailConfigured()).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("student@gmail.com")).thenReturn(Optional.of(user));
        when(otpRepository.countByUserAndPurposeAndCreatedAtAfter(
                eq(user), eq(PasswordResetOTP.PURPOSE_PASSWORD_RESET), any(LocalDateTime.class))).thenReturn(1L);
        when(otpRepository.saveAndFlush(any(PasswordResetOTP.class))).thenAnswer(invocation -> {
            PasswordResetOTP otp = invocation.getArgument(0);
            otp.setOtpId(10L);
            return otp;
        });
        when(otpRepository.findById(10L)).thenAnswer(invocation -> {
            PasswordResetOTP otp = new PasswordResetOTP(
                    user, "dummy-hash", LocalDateTime.now(ZoneOffset.UTC).plusSeconds(300));
            otp.setOtpId(10L);
            return Optional.of(otp);
        });
        ArgumentCaptor<String> sentCodeCaptor = ArgumentCaptor.forClass(String.class);
        when(emailService.sendOTPEmailWithDeadline(eq("student@gmail.com"), sentCodeCaptor.capture(), eq(300)))
                .thenReturn(EmailService.DeliveryResult.success(1200L));

        LocalDateTime expiresAt = service.generateAndSendOTP(" Student@Gmail.com ", "127.0.0.1");

        assertNotNull(expiresAt);
        verify(otpRepository).invalidateActiveOtpsForUserAndPurpose(user, PasswordResetOTP.PURPOSE_PASSWORD_RESET);

        ArgumentCaptor<PasswordResetOTP> captor = ArgumentCaptor.forClass(PasswordResetOTP.class);
        verify(otpRepository).saveAndFlush(captor.capture());
        PasswordResetOTP saved = captor.getValue();
        String plaintextCode = sentCodeCaptor.getValue();

        assertTrue(plaintextCode.matches("\\d{6}"));
        assertNotEquals(plaintextCode, saved.getOtpCode());
        assertEquals(64, saved.getOtpCode().length());
        assertTrue(otpHasher.matches(saved.getOtpCode(), 7, PasswordResetOTP.PURPOSE_PASSWORD_RESET, plaintextCode));
        assertEquals(PasswordResetOTP.PURPOSE_PASSWORD_RESET, saved.getPurpose());
        assertFalse(saved.isExpired());
        assertFalse(saved.isUsed());
    }

    @Test
    void generateAndSendOTPReturnsGenericExpiryWhenPerUserLimitHit() {
        User user = activeUser(7, "student@gmail.com");
        when(rateLimiter.allow(eq("student@gmail.com"), eq("127.0.0.1"), anyLong())).thenReturn(true);
        when(emailService.isMailConfigured()).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("student@gmail.com")).thenReturn(Optional.of(user));
        when(otpRepository.countByUserAndPurposeAndCreatedAtAfter(
                eq(user), eq(PasswordResetOTP.PURPOSE_PASSWORD_RESET), any(LocalDateTime.class))).thenReturn(3L);

        LocalDateTime expiresAt = service.generateAndSendOTP("student@gmail.com", "127.0.0.1");

        assertNotNull(expiresAt);
        verify(otpRepository, never()).saveAndFlush(any());
        verify(emailService, never()).sendOTPEmailWithDeadline(any(), any(), anyInt());
    }

    @Test
    void generateAndSendOTPReturnsGenericExpiryForUnknownEmail() {
        when(rateLimiter.allow(eq("missing@gmail.com"), eq("127.0.0.1"), anyLong())).thenReturn(true);
        when(emailService.isMailConfigured()).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("missing@gmail.com")).thenReturn(Optional.empty());

        LocalDateTime expiresAt = service.generateAndSendOTP("missing@gmail.com", "127.0.0.1");

        assertNotNull(expiresAt);
        verify(otpRepository, never()).saveAndFlush(any());
        verify(emailService, never()).sendOTPEmailWithDeadline(any(), any(), anyInt());
    }

    @Test
    void generateAndSendOTPDeletesUnsentRowAndReturns504OnTimeout() {
        User user = activeUser(7, "student@gmail.com");
        when(rateLimiter.allow(eq("student@gmail.com"), eq("127.0.0.1"), anyLong())).thenReturn(true);
        when(emailService.isMailConfigured()).thenReturn(true);
        when(userRepository.findByEmailIgnoreCase("student@gmail.com")).thenReturn(Optional.of(user));
        when(otpRepository.countByUserAndPurposeAndCreatedAtAfter(
                eq(user), eq(PasswordResetOTP.PURPOSE_PASSWORD_RESET), any(LocalDateTime.class))).thenReturn(0L);
        when(otpRepository.saveAndFlush(any(PasswordResetOTP.class))).thenAnswer(invocation -> {
            PasswordResetOTP otp = invocation.getArgument(0);
            otp.setOtpId(22L);
            return otp;
        });
        when(emailService.sendOTPEmailWithDeadline(eq("student@gmail.com"), any(String.class), eq(300)))
                .thenReturn(EmailService.DeliveryResult.failure(
                        EmailService.FailureReason.TIMEOUT,
                        45_010L,
                        "Email delivery exceeded the 50-second limit. Please check your network and try again."));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.generateAndSendOTP("student@gmail.com", "127.0.0.1"));

        assertEquals(504, ex.getStatusCode().value());
        verify(otpRepository).deleteById(22L);
    }

    @Test
    void verifyOTPIncrementsAttemptsAndIssuesResetTokenOnMatch() {
        User user = activeUser(7, "student@gmail.com");
        String codeHash = otpHasher.hash(7, PasswordResetOTP.PURPOSE_PASSWORD_RESET, "654321");
        PasswordResetOTP otp = new PasswordResetOTP(
                user, codeHash, LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5),
                PasswordResetOTP.PURPOSE_PASSWORD_RESET);
        otp.setOtpId(99L);

        when(userRepository.findByEmailIgnoreCase("student@gmail.com")).thenReturn(Optional.of(user));
        when(otpRepository.findFirstByUserAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                user, PasswordResetOTP.PURPOSE_PASSWORD_RESET)).thenReturn(Optional.of(otp));

        BadRequestException mismatch = assertThrows(
                BadRequestException.class,
                () -> service.verifyOTP("student@gmail.com", "111111"));
        assertTrue(mismatch.getMessage().contains("2 attempts remaining"));
        assertEquals(1, otp.getAttemptCount());
        assertFalse(otp.isUsed());

        when(passwordResetService.createResetTokenForUser(user)).thenReturn("secure-token-xyz");
        PasswordResetOTPService.VerifyOTPResult result = service.verifyOTP("student@gmail.com", "654321");
        assertEquals(99L, result.otpId());
        assertEquals("secure-token-xyz", result.resetToken());
        assertTrue(otp.isUsed());
        assertNotNull(otp.getVerifiedAt());
    }

    private User activeUser(Integer id, String email) {
        User user = new User();
        user.setUserId(id);
        user.setEmail(email);
        user.setAccountStatus(AccountStatus.ACTIVE);
        return user;
    }
}
