package com.campusfind.security;

import com.campusfind.common.exception.AccountLockedException;
import com.campusfind.common.validation.InputNormalizer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Service for managing login attempts and account lockout.
 */
@Service
public class LoginAttemptService {
    
    private static final int MAX_FAILED_ATTEMPTS = 4;
    private static final int LOCKOUT_DURATION_MINUTES = 60;
    
    private final LoginAttemptRepository loginAttemptRepository;
    
    public LoginAttemptService(LoginAttemptRepository loginAttemptRepository) {
        this.loginAttemptRepository = loginAttemptRepository;
    }
    
    /**
     * Check if an account is locked due to too many failed attempts.
     * 
     * @param email the user's email
     * @throws AccountLockedException if the account is locked
     */
    @Transactional(readOnly = true)
    public void checkAccountLock(String email) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        LocalDateTime lockoutThreshold = LocalDateTime.now(ZoneOffset.UTC)
                .minusMinutes(LOCKOUT_DURATION_MINUTES);
        
        long failedAttempts = loginAttemptRepository.countFailedAttemptsSince(
                normalizedEmail, 
                lockoutThreshold);
        
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            throw new AccountLockedException(
                    "Account is temporarily locked due to too many failed login attempts. " +
                    "Please try again after " + LOCKOUT_DURATION_MINUTES + " minutes.");
        }
    }
    
    /**
     * Record a failed login attempt.
     * 
     * @param email the user's email
     */
    @Transactional
    public void recordFailedAttempt(String email) {
        recordFailedAttempt(email, null);
    }
    
    /**
     * Record a failed login attempt with IP address.
     * 
     * @param email the user's email
     * @param ipAddress the IP address (optional)
     */
    @Transactional
    public void recordFailedAttempt(String email, String ipAddress) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        LoginAttempt attempt = new LoginAttempt(normalizedEmail, false, ipAddress);
        loginAttemptRepository.save(attempt);
    }
    
    /**
     * Record a successful login attempt and clear failed attempts.
     * 
     * @param email the user's email
     */
    @Transactional
    public void recordSuccessfulLogin(String email) {
        recordSuccessfulLogin(email, null);
    }
    
    /**
     * Record a successful login attempt and clear failed attempts.
     * 
     * @param email the user's email
     * @param ipAddress the IP address (optional)
     */
    @Transactional
    public void recordSuccessfulLogin(String email, String ipAddress) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        
        // Record the successful attempt
        LoginAttempt attempt = new LoginAttempt(normalizedEmail, true, ipAddress);
        loginAttemptRepository.save(attempt);
        
        // Clear all previous failed attempts for this email
        loginAttemptRepository.deleteByEmail(normalizedEmail);
    }
    
    /**
     * Get the number of failed attempts since the lockout threshold.
     * 
     * @param email the user's email
     * @return number of failed attempts
     */
    @Transactional(readOnly = true)
    public long getFailedAttemptCount(String email) {
        String normalizedEmail = InputNormalizer.normalizeEmail(email);
        LocalDateTime lockoutThreshold = LocalDateTime.now(ZoneOffset.UTC)
                .minusMinutes(LOCKOUT_DURATION_MINUTES);
        
        return loginAttemptRepository.countFailedAttemptsSince(
                normalizedEmail, 
                lockoutThreshold);
    }
    
    /**
     * Clean up old login attempts (older than 24 hours).
     * Should be called periodically by a scheduled task.
     * 
     * @return number of deleted records
     */
    @Transactional
    public int cleanupOldAttempts() {
        LocalDateTime cutoff = LocalDateTime.now(ZoneOffset.UTC).minusHours(24);
        return loginAttemptRepository.deleteOldAttempts(cutoff);
    }
    
    public int getMaxFailedAttempts() {
        return MAX_FAILED_ATTEMPTS;
    }
    
    public int getLockoutDurationMinutes() {
        return LOCKOUT_DURATION_MINUTES;
    }
}
