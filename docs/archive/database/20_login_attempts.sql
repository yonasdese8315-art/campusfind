USE campusfind;
GO
SET XACT_ABORT ON;
GO

BEGIN TRY
BEGIN TRANSACTION;

-- Create LOGIN_ATTEMPTS table if it doesn't exist
IF OBJECT_ID('dbo.LOGIN_ATTEMPTS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.LOGIN_ATTEMPTS (
        attempt_id BIGINT IDENTITY(1,1) NOT NULL,
        email VARCHAR(254) NOT NULL,
        attempt_time DATETIME2(0) NOT NULL CONSTRAINT DF_LOGIN_ATTEMPTS_attempt_time DEFAULT (SYSUTCDATETIME()),
        success BIT NOT NULL CONSTRAINT DF_LOGIN_ATTEMPTS_success DEFAULT (0),
        ip_address VARCHAR(45) NULL,
        CONSTRAINT PK_LOGIN_ATTEMPTS PRIMARY KEY (attempt_id)
    );
    
    -- Create index on email and attempt_time for efficient queries
    CREATE INDEX IX_LOGIN_ATTEMPTS_email_time 
        ON dbo.LOGIN_ATTEMPTS(email, attempt_time DESC);
    
    -- Create index on attempt_time for cleanup operations
    CREATE INDEX IX_LOGIN_ATTEMPTS_time 
        ON dbo.LOGIN_ATTEMPTS(attempt_time);
    
    PRINT 'Created LOGIN_ATTEMPTS table with indexes.';
END
ELSE
BEGIN
    PRINT 'LOGIN_ATTEMPTS table already exists.';
END;

COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;

PRINT 'Migration 20: Login attempt tracking enabled for account lockout feature.';
GO
