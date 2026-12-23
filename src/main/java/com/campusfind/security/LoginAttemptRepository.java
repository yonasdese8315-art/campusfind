package com.campusfind.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for managing login attempt records.
 */
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {
    
    /**
     * Find all failed login attempts for an email since a given time.
     */
    @Query("SELECT la FROM LoginAttempt la " +
           "WHERE la.email = :email " +
           "AND la.success = false " +
           "AND la.attemptTime >= :since " +
           "ORDER BY la.attemptTime DESC")
    List<LoginAttempt> findFailedAttemptsSince(
            @Param("email") String email, 
            @Param("since") LocalDateTime since);
    
    /**
     * Count failed login attempts for an email since a given time.
     */
    @Query("SELECT COUNT(la) FROM LoginAttempt la " +
           "WHERE la.email = :email " +
           "AND la.success = false " +
           "AND la.attemptTime >= :since")
    long countFailedAttemptsSince(
            @Param("email") String email, 
            @Param("since") LocalDateTime since);
    
    /**
     * Delete all login attempts for an email (used after successful login).
     */
    @Modifying
    @Query("DELETE FROM LoginAttempt la WHERE la.email = :email")
    void deleteByEmail(@Param("email") String email);
    
    /**
     * Delete old login attempts (cleanup).
     */
    @Modifying
    @Query("DELETE FROM LoginAttempt la WHERE la.attemptTime < :before")
    int deleteOldAttempts(@Param("before") LocalDateTime before);
}
