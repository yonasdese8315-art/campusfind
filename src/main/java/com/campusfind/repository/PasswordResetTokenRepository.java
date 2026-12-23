package com.campusfind.repository;

import com.campusfind.entity.PasswordResetToken;
import com.campusfind.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from PasswordResetToken token " +
            "where token.tokenHash = :tokenHash and token.used = false and token.expiryDate > :now")
    Optional<PasswordResetToken> findValidForUpdate(
            @Param("tokenHash") String tokenHash,
            @Param("now") LocalDateTime now);
    
    void deleteByExpiryDateBefore(LocalDateTime now);
    
    void deleteByUser(User user);

    void deleteByUserAndIdNot(User user, Long id);
}
