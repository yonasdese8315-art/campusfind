package com.campusfind.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Entity to track failed login attempts for account lockout.
 */
@Entity
@Table(name = "LOGIN_ATTEMPTS", schema = "dbo")
public class LoginAttempt {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attempt_id")
    private Long attemptId;
    
    @Column(name = "email", nullable = false, length = 254)
    private String email;
    
    @Column(name = "attempt_time", nullable = false)
    private LocalDateTime attemptTime;
    
    @Column(name = "success", nullable = false)
    private boolean success;
    
    @Column(name = "ip_address", length = 45)
    private String ipAddress;
    
    @PrePersist
    void setAttemptTime() {
        if (attemptTime == null) {
            attemptTime = LocalDateTime.now(ZoneOffset.UTC);
        }
    }
    
    // Constructors
    public LoginAttempt() {
    }
    
    public LoginAttempt(String email, boolean success) {
        this.email = email;
        this.success = success;
    }
    
    public LoginAttempt(String email, boolean success, String ipAddress) {
        this.email = email;
        this.success = success;
        this.ipAddress = ipAddress;
    }
    
    // Getters and Setters
    public Long getAttemptId() {
        return attemptId;
    }
    
    public void setAttemptId(Long attemptId) {
        this.attemptId = attemptId;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public LocalDateTime getAttemptTime() {
        return attemptTime;
    }
    
    public void setAttemptTime(LocalDateTime attemptTime) {
        this.attemptTime = attemptTime;
    }
    
    public boolean isSuccess() {
        return success;
    }
    
    public void setSuccess(boolean success) {
        this.success = success;
    }
    
    public String getIpAddress() {
        return ipAddress;
    }
    
    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
}
