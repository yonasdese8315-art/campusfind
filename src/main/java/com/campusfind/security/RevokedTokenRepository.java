package com.campusfind.security;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RevokedTokenRepository extends JpaRepository<RevokedToken, String> {
    boolean existsByTokenKeyAndExpiresAtEpochSecondsGreaterThan(String tokenKey, long nowEpochSeconds);

    long deleteByExpiresAtEpochSecondsLessThanEqual(long nowEpochSeconds);
}
