package com.campusfind.security;

import com.campusfind.common.exception.AccountLockedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginAttemptServiceTest {

    @Mock
    private LoginAttemptRepository loginAttemptRepository;

    @InjectMocks
    private LoginAttemptService loginAttemptService;

    private static final String TEST_EMAIL = "test@example.com";
    private static final String TEST_IP = "192.168.1.1";

    @BeforeEach
    void setUp() {
        // Reset mocks before each test
    }

    @Test
    void checkAccountLock_shouldNotThrowForFewerThan4Attempts() {
        // 3 failed attempts - should not lock
        when(loginAttemptRepository.countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class)))
                .thenReturn(3L);

        // Should not throw
        loginAttemptService.checkAccountLock(TEST_EMAIL);
        
        verify(loginAttemptRepository).countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class));
    }

    @Test
    void checkAccountLock_shouldThrowForExactly4Attempts() {
        when(loginAttemptRepository.countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class)))
                .thenReturn(4L);

        assertThatThrownBy(() -> loginAttemptService.checkAccountLock(TEST_EMAIL))
                .isInstanceOf(AccountLockedException.class)
                .hasMessageContaining("temporarily locked")
                .hasMessageContaining("60 minutes");
    }

    @Test
    void checkAccountLock_shouldThrowForMoreThan4Attempts() {
        when(loginAttemptRepository.countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class)))
                .thenReturn(10L);

        assertThatThrownBy(() -> loginAttemptService.checkAccountLock(TEST_EMAIL))
                .isInstanceOf(AccountLockedException.class);
    }

    @Test
    void checkAccountLock_shouldNormalizeEmail() {
        String mixedCaseEmail = "Test@EXAMPLE.com";
        when(loginAttemptRepository.countFailedAttemptsSince(eq("test@example.com"), any(LocalDateTime.class)))
                .thenReturn(3L);

        loginAttemptService.checkAccountLock(mixedCaseEmail);
        
        // Verify email was normalized to lowercase
        verify(loginAttemptRepository).countFailedAttemptsSince(eq("test@example.com"), any(LocalDateTime.class));
    }

    @Test
    void recordFailedAttempt_shouldSaveAttemptWithEmail() {
        when(loginAttemptRepository.save(any(LoginAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        loginAttemptService.recordFailedAttempt(TEST_EMAIL);

        verify(loginAttemptRepository).save(any(LoginAttempt.class));
    }

    @Test
    void recordFailedAttempt_shouldSaveAttemptWithIpAddress() {
        when(loginAttemptRepository.save(any(LoginAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        loginAttemptService.recordFailedAttempt(TEST_EMAIL, TEST_IP);

        verify(loginAttemptRepository).save(any(LoginAttempt.class));
    }

    @Test
    void recordSuccessfulLogin_shouldSaveSuccessAttemptAndClearFailed() {
        when(loginAttemptRepository.save(any(LoginAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        loginAttemptService.recordSuccessfulLogin(TEST_EMAIL);

        verify(loginAttemptRepository).save(any(LoginAttempt.class));
        verify(loginAttemptRepository).deleteByEmail(TEST_EMAIL);
    }

    @Test
    void recordSuccessfulLogin_shouldNormalizeEmail() {
        String mixedCaseEmail = "Test@EXAMPLE.com";
        when(loginAttemptRepository.save(any(LoginAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        loginAttemptService.recordSuccessfulLogin(mixedCaseEmail);

        verify(loginAttemptRepository).deleteByEmail("test@example.com");
    }

    @Test
    void getFailedAttemptCount_shouldReturnCount() {
        when(loginAttemptRepository.countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class)))
                .thenReturn(3L);

        long count = loginAttemptService.getFailedAttemptCount(TEST_EMAIL);

        assertThat(count).isEqualTo(3L);
    }

    @Test
    void getFailedAttemptCount_shouldReturnZeroForNoAttempts() {
        when(loginAttemptRepository.countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class)))
                .thenReturn(0L);

        long count = loginAttemptService.getFailedAttemptCount(TEST_EMAIL);

        assertThat(count).isZero();
    }

    @Test
    void cleanupOldAttempts_shouldDeleteOldRecords() {
        when(loginAttemptRepository.deleteOldAttempts(any(LocalDateTime.class)))
                .thenReturn(50);

        int deleted = loginAttemptService.cleanupOldAttempts();

        assertThat(deleted).isEqualTo(50);
        verify(loginAttemptRepository).deleteOldAttempts(any(LocalDateTime.class));
    }

    @Test
    void getMaxFailedAttempts_shouldReturn4() {
        assertThat(loginAttemptService.getMaxFailedAttempts()).isEqualTo(4);
    }

    @Test
    void getLockoutDurationMinutes_shouldReturn60() {
        assertThat(loginAttemptService.getLockoutDurationMinutes()).isEqualTo(60);
    }

    @Test
    void multipleFailedAttempts_shouldEventuallyLockAccount() {
        // Simulate 4 failed attempts
        when(loginAttemptRepository.save(any(LoginAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        
        for (int i = 1; i <= 4; i++) {
            when(loginAttemptRepository.countFailedAttemptsSince(eq(TEST_EMAIL), any(LocalDateTime.class)))
                    .thenReturn((long) i);
            
            if (i < 4) {
                // Should not throw for attempts 1-3
                loginAttemptService.checkAccountLock(TEST_EMAIL);
                loginAttemptService.recordFailedAttempt(TEST_EMAIL);
            } else {
                // Should throw on 4th attempt
                assertThatThrownBy(() -> loginAttemptService.checkAccountLock(TEST_EMAIL))
                        .isInstanceOf(AccountLockedException.class);
            }
        }

        verify(loginAttemptRepository, times(3)).save(any(LoginAttempt.class));
    }

    @Test
    void successfulLogin_afterFailedAttempts_shouldResetCount() {
        // Record some failed attempts
        when(loginAttemptRepository.save(any(LoginAttempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        
        loginAttemptService.recordFailedAttempt(TEST_EMAIL);
        loginAttemptService.recordFailedAttempt(TEST_EMAIL);
        
        // Now successful login
        loginAttemptService.recordSuccessfulLogin(TEST_EMAIL);
        
        // Verify deleteByEmail was called to clear failed attempts
        verify(loginAttemptRepository).deleteByEmail(TEST_EMAIL);
    }
}
