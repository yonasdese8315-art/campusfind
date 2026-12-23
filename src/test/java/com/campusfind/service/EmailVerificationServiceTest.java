package com.campusfind.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.entity.PasswordResetOTP;
import com.campusfind.repository.PasswordResetOTPRepository;
import com.campusfind.user.dto.UserResponse;
import com.campusfind.user.entity.AccountStatus;
import com.campusfind.user.entity.User;
import com.campusfind.user.entity.UserType;
import com.campusfind.user.repository.UserRepository;
import com.campusfind.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionOperations;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {
    @Mock private PasswordResetOTPRepository otpRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserService userService;
    @Mock private EmailService emailService;
    @Mock private AuditLogService auditLogService;

    private OtpHasher otpHasher;
    private EmailVerificationService service;

    @BeforeEach
    void setUp() {
        otpHasher = new OtpHasher("verify-email-secret-key-at-least-32-chars");
        service = new EmailVerificationService(
                otpRepository, userRepository, userService, emailService, otpHasher,
                auditLogService, TransactionOperations.withoutTransaction(), 300);
    }

    @Test
    void sendAndVerifyEmailOtpMarksUserVerifiedAndAudits() {
        User user = new User();
        user.setUserId(15);
        user.setEmail("student@bdu.edu.et");
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(false);

        when(emailService.isMailConfigured()).thenReturn(true);
        when(userRepository.findById(15)).thenReturn(Optional.of(user));
        when(otpRepository.countByUserAndPurposeAndCreatedAtAfter(
                eq(user), eq(PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION), any(LocalDateTime.class))).thenReturn(0L);
        when(otpRepository.saveAndFlush(any(PasswordResetOTP.class))).thenAnswer(inv -> {
            PasswordResetOTP otp = inv.getArgument(0);
            otp.setOtpId(50L);
            return otp;
        });
        when(otpRepository.findById(50L)).thenReturn(Optional.empty());
        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        when(emailService.sendEmailVerificationOTPWithDeadline(eq("student@bdu.edu.et"), codeCaptor.capture(), eq(300)))
                .thenReturn(EmailService.DeliveryResult.success(250L));

        service.sendVerificationOTP(15);

        ArgumentCaptor<PasswordResetOTP> savedCaptor = ArgumentCaptor.forClass(PasswordResetOTP.class);
        verify(otpRepository).saveAndFlush(savedCaptor.capture());
        PasswordResetOTP saved = savedCaptor.getValue();
        String code = codeCaptor.getValue();

        assertEquals(PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION, saved.getPurpose());
        assertNotEquals(code, saved.getOtpCode());
        assertTrue(otpHasher.matches(saved.getOtpCode(), 15, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION, code));

        when(otpRepository.findFirstByUserAndPurposeAndUsedFalseOrderByCreatedAtDesc(
                user, PasswordResetOTP.PURPOSE_EMAIL_VERIFICATION)).thenReturn(Optional.of(saved));
        UserResponse verifiedResponse = new UserResponse(
                15, UUID.randomUUID(), "Student", "student@bdu.edu.et", null,
                UserType.STUDENT, AccountStatus.ACTIVE, true, false, LocalDateTime.now(ZoneOffset.UTC), List.of("USER"));
        when(userService.getUser(15)).thenReturn(verifiedResponse);

        assertThrows(BadRequestException.class, () -> service.verifyEmailOTP(15, "000000"));
        assertEquals(1, saved.getAttemptCount());

        UserResponse result = service.verifyEmailOTP(15, code);
        assertTrue(result.emailVerified());
        assertTrue(user.isEmailVerified());
        assertTrue(saved.isUsed());
        verify(auditLogService).record(eq(user), eq("EMAIL_VERIFIED"), eq(user), eq(null), any());
    }
}
