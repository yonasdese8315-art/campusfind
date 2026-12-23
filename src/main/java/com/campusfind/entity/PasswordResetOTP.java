package com.campusfind.entity;

import com.campusfind.user.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * One-Time Password (OTP) entity storing HMAC-SHA256 digests of short-lived 6-digit codes
 * for password reset and email verification flows.
 */
@Entity
@Table(name = "PASSWORD_RESET_OTP")
public class PasswordResetOTP {

    public static final String PURPOSE_PASSWORD_RESET = "PASSWORD_RESET";
    public static final String PURPOSE_EMAIL_VERIFICATION = "EMAIL_VERIFICATION";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "otp_id")
    private Long otpId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "otp_code", nullable = false, length = 64)
    private String otpCode;

    @Column(name = "purpose", nullable = false, length = 32)
    private String purpose = PURPOSE_PASSWORD_RESET;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used", nullable = false)
    private boolean used = false;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 0;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now(ZoneOffset.UTC);
        }
        if (purpose == null || purpose.isBlank()) {
            purpose = PURPOSE_PASSWORD_RESET;
        }
    }

    public PasswordResetOTP() {
    }

    public PasswordResetOTP(User user, String otpCodeHash, LocalDateTime expiresAt) {
        this(user, otpCodeHash, expiresAt, PURPOSE_PASSWORD_RESET);
    }

    public PasswordResetOTP(User user, String otpCodeHash, LocalDateTime expiresAt, String purpose) {
        this.user = user;
        this.otpCode = otpCodeHash;
        this.expiresAt = expiresAt;
        this.purpose = (purpose == null || purpose.isBlank()) ? PURPOSE_PASSWORD_RESET : purpose;
    }

    public Long getOtpId() {
        return otpId;
    }

    public void setOtpId(Long otpId) {
        this.otpId = otpId;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getOtpCode() {
        return otpCode;
    }

    public void setOtpCode(String otpCode) {
        this.otpCode = otpCode;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = (purpose == null || purpose.isBlank()) ? PURPOSE_PASSWORD_RESET : purpose;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public boolean isUsed() {
        return used;
    }

    public void setUsed(boolean used) {
        this.used = used;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public void setAttemptCount(int attemptCount) {
        this.attemptCount = attemptCount;
    }

    public LocalDateTime getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(LocalDateTime verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public boolean isExpired() {
        return LocalDateTime.now(ZoneOffset.UTC).isAfter(expiresAt);
    }

    public boolean isValid() {
        return !used && !isExpired() && attemptCount < 3;
    }

    public void incrementAttemptCount() {
        this.attemptCount++;
    }
}
