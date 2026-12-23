-- Migration 22: Harden OTP storage (SHA-256/HMAC hash) and support Email Verification OTP
-- Idempotent upgrade for SQL Server databases. Back up before running.

IF OBJECT_ID('dbo.PASSWORD_RESET_OTP', 'U') IS NOT NULL
BEGIN
    -- Drop index on otp_code before altering column width (if it exists)
    IF EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IDX_OTP_CODE' AND object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP')
    )
    BEGIN
        DROP INDEX IDX_OTP_CODE ON dbo.PASSWORD_RESET_OTP;
    END

    -- Widen otp_code from CHAR(6) to VARCHAR(64) to store HMAC-SHA256 hex digests
    IF EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'dbo'
          AND TABLE_NAME = 'PASSWORD_RESET_OTP'
          AND COLUMN_NAME = 'otp_code'
          AND CHARACTER_MAXIMUM_LENGTH < 64
    )
    BEGIN
        -- Mark any legacy plaintext 6-digit codes as used so they cannot be verified against hashed lookups
        UPDATE dbo.PASSWORD_RESET_OTP SET used = 1 WHERE used = 0;

        ALTER TABLE dbo.PASSWORD_RESET_OTP
            ALTER COLUMN otp_code VARCHAR(64) NOT NULL;
    END

    -- Add purpose column to reuse table cleanly for PASSWORD_RESET and EMAIL_VERIFICATION OTPs
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = 'dbo'
          AND TABLE_NAME = 'PASSWORD_RESET_OTP'
          AND COLUMN_NAME = 'purpose'
    )
    BEGIN
        ALTER TABLE dbo.PASSWORD_RESET_OTP
            ADD purpose VARCHAR(32) NOT NULL CONSTRAINT DF_OTP_PURPOSE DEFAULT 'PASSWORD_RESET';
    END

    -- Recreate composite index for fast user + purpose lookups
    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE name = 'IDX_OTP_USER_PURPOSE' AND object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP')
    )
    BEGIN
        CREATE INDEX IDX_OTP_USER_PURPOSE ON dbo.PASSWORD_RESET_OTP(user_id, purpose, used, created_at);
    END
END
