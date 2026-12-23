USE campusfind;
GO

/* Keep logged-out JWT revocations across application restarts. */
IF OBJECT_ID('dbo.REVOKED_TOKENS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.REVOKED_TOKENS (
        token_key VARCHAR(64) NOT NULL,
        expires_at_epoch_seconds BIGINT NOT NULL,
        CONSTRAINT PK_REVOKED_TOKENS PRIMARY KEY (token_key)
    );
END;
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.indexes
    WHERE name = 'IX_REVOKED_TOKENS_expires'
      AND object_id = OBJECT_ID('dbo.REVOKED_TOKENS')
)
    CREATE INDEX IX_REVOKED_TOKENS_expires
        ON dbo.REVOKED_TOKENS (expires_at_epoch_seconds);
GO
