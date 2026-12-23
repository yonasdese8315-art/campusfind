package com.campusfind.repository;

import com.campusfind.entity.PasswordResetOTP;
import com.campusfind.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository for managing hashed OTP codes (password reset and email verification).
 */
public interface PasswordResetOTPRepository extends JpaRepository<PasswordResetOTP, Long> {

    /**
     * Count OTPs created by user for a specific purpose since a given time (rate limiting).
     */
    long countByUserAndPurposeAndCreatedAtAfter(User user, String purpose, LocalDateTime since);

    /**
     * Find the most recent unused OTP for a user and purpose.
     */
    Optional<PasswordResetOTP> findFirstByUserAndPurposeAndUsedFalseOrderByCreatedAtDesc(User user, String purpose);

    /**
     * Mark all active (unused) OTPs for a user and purpose as used while retaining rows for hourly rate limiting.
     */
    @Modifying
    @Query("UPDATE PasswordResetOTP otp SET otp.used = true WHERE otp.user = :user AND otp.purpose = :purpose AND otp.used = false")
    int invalidateActiveOtpsForUserAndPurpose(@Param("user") User user, @Param("purpose") String purpose);

    /**
     * Delete all OTPs for a user.
     */
    @Modifying
    @Query("DELETE FROM PasswordResetOTP otp WHERE otp.user = :user")
    void deleteByUser(@Param("user") User user);

    /**
     * Delete expired OTPs (scheduled cleanup).
     */
    @Modifying
    @Query("DELETE FROM PasswordResetOTP otp WHERE otp.expiresAt < :cutoff")
    int deleteExpiredOTPs(@Param("cutoff") LocalDateTime cutoff);
}
