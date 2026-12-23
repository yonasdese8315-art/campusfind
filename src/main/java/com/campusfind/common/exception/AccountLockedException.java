package com.campusfind.common.exception;

/**
 * Exception thrown when an account is temporarily locked due to failed login attempts.
 */
public class AccountLockedException extends RuntimeException {
    
    public AccountLockedException(String message) {
        super(message);
    }
    
    public AccountLockedException(String message, Throwable cause) {
        super(message, cause);
    }
}
