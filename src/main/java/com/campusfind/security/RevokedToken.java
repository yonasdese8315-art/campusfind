package com.campusfind.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "REVOKED_TOKENS", schema = "dbo")
public class RevokedToken {
    @Id
    @Column(name = "token_key", nullable = false, length = 64)
    private String tokenKey;

    @Column(name = "expires_at_epoch_seconds", nullable = false)
    private long expiresAtEpochSeconds;

    protected RevokedToken() {
    }

    public RevokedToken(String tokenKey, long expiresAtEpochSeconds) {
        this.tokenKey = tokenKey;
        this.expiresAtEpochSeconds = expiresAtEpochSeconds;
    }

    public String getTokenKey() {
        return tokenKey;
    }

    public long getExpiresAtEpochSeconds() {
        return expiresAtEpochSeconds;
    }
}
