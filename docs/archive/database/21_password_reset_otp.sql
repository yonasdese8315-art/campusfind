-- Migration 21: Password Reset OTP
-- Creates table for storing one-time password codes for password reset
-- Codes expire in 50 seconds and have max 3 verification attempts

CREATE TABLE PASSWORD_RESET_OTP (
    otp_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id INT NOT NULL,
    otp_code CHAR(6) NOT NULL,
    created_at DATETIME2 NOT NULL DEFAULT GETUTCDATE(),
    expires_at DATETIME2 NOT NULL,
    used BIT NOT NULL DEFAULT 0,
    attempt_count INT NOT NULL DEFAULT 0,
    verified_at DATETIME2,
    CONSTRAINT FK_OTP_USER FOREIGN KEY (user_id) 
        REFERENCES USERS(user_id) ON DELETE CASCADE
);

-- Index for quick lookup by user
CREATE INDEX IDX_OTP_USER ON PASSWORD_RESET_OTP(user_id);

-- Index for OTP code lookup
CREATE INDEX IDX_OTP_CODE ON PASSWORD_RESET_OTP(otp_code);

-- Index for expiry cleanup
CREATE INDEX IDX_OTP_EXPIRES ON PASSWORD_RESET_OTP(expires_at);

-- Comments
EXEC sp_addextendedproperty 
    @name = N'MS_Description', 
    @value = N'One-time password codes for password reset with 50-second expiry', 
    @level0type = N'SCHEMA', @level0name = N'dbo',
    @level1type = N'TABLE',  @level1name = N'PASSWORD_RESET_OTP';

EXEC sp_addextendedproperty 
    @name = N'MS_Description', 
    @value = N'6-digit numeric code sent via email', 
    @level0type = N'SCHEMA', @level0name = N'dbo',
    @level1type = N'TABLE',  @level1name = N'PASSWORD_RESET_OTP',
    @level2type = N'COLUMN', @level2name = N'otp_code';

EXEC sp_addextendedproperty 
    @name = N'MS_Description', 
    @value = N'Number of verification attempts (max 3)', 
    @level0type = N'SCHEMA', @level0name = N'dbo',
    @level1type = N'TABLE',  @level1name = N'PASSWORD_RESET_OTP',
    @level2type = N'COLUMN', @level2name = N'attempt_count';
