USE campusfind;
GO
SET XACT_ABORT ON;
GO

BEGIN TRY
BEGIN TRANSACTION;

IF OBJECT_ID('dbo.USERS', 'U') IS NULL
    THROW 51000, 'USERS must exist before applying migration 19.', 1;

IF COL_LENGTH('dbo.USERS', 'password_changed_at') IS NULL
    ALTER TABLE dbo.USERS ADD password_changed_at DATETIME2(3) NULL;

IF OBJECT_ID('dbo.PASSWORD_RESET_TOKENS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.PASSWORD_RESET_TOKENS (
        id BIGINT IDENTITY(1,1) NOT NULL,
        token_hash CHAR(64) NOT NULL,
        user_id INT NOT NULL,
        expiry_date DATETIME2(0) NOT NULL,
        used BIT NOT NULL CONSTRAINT DF_PASSWORD_RESET_TOKENS_USED DEFAULT (0),
        created_at DATETIME2(0) NOT NULL CONSTRAINT DF_PASSWORD_RESET_TOKENS_CREATED DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_PASSWORD_RESET_TOKENS PRIMARY KEY (id),
        CONSTRAINT FK_PASSWORD_RESET_TOKENS_USER FOREIGN KEY (user_id)
            REFERENCES dbo.USERS(user_id) ON DELETE CASCADE
    );
END
ELSE
BEGIN
    IF COL_LENGTH('dbo.PASSWORD_RESET_TOKENS', 'token_hash') IS NULL
        ALTER TABLE dbo.PASSWORD_RESET_TOKENS ADD token_hash CHAR(64) NULL;

    IF COL_LENGTH('dbo.PASSWORD_RESET_TOKENS', 'token') IS NOT NULL
    BEGIN
        -- Dynamic SQL is required because token_hash may have been added above;
        -- SQL Server binds static column names before executing ALTER TABLE.
        EXEC sys.sp_executesql N'
            UPDATE dbo.PASSWORD_RESET_TOKENS
            SET token_hash = CONVERT(VARCHAR(64), HASHBYTES(
                ''SHA2_256'',
                CONVERT(VARBINARY(8000), CONVERT(VARCHAR(8000), token))
            ), 2)
            WHERE token_hash IS NULL;';

        IF EXISTS (
            SELECT 1 FROM sys.indexes
            WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_TOKENS')
              AND name = 'IDX_PasswordResetToken_Token'
        )
            DROP INDEX IDX_PasswordResetToken_Token ON dbo.PASSWORD_RESET_TOKENS;

        DECLARE @constraintName sysname;
        DECLARE @dropConstraintSql nvarchar(max);
        DECLARE token_constraint_cursor CURSOR LOCAL FAST_FORWARD FOR
            SELECT DISTINCT key_constraint.name
            FROM sys.key_constraints AS key_constraint
            INNER JOIN sys.index_columns AS index_column
                ON index_column.object_id = key_constraint.parent_object_id
               AND index_column.index_id = key_constraint.unique_index_id
            INNER JOIN sys.columns AS table_column
                ON table_column.object_id = index_column.object_id
               AND table_column.column_id = index_column.column_id
            WHERE key_constraint.parent_object_id = OBJECT_ID('dbo.PASSWORD_RESET_TOKENS')
              AND table_column.name = 'token';

        OPEN token_constraint_cursor;
        FETCH NEXT FROM token_constraint_cursor INTO @constraintName;
        WHILE @@FETCH_STATUS = 0
        BEGIN
            SET @dropConstraintSql = N'ALTER TABLE dbo.PASSWORD_RESET_TOKENS DROP CONSTRAINT ' + QUOTENAME(@constraintName);
            EXEC sys.sp_executesql @dropConstraintSql;
            FETCH NEXT FROM token_constraint_cursor INTO @constraintName;
        END;
        CLOSE token_constraint_cursor;
        DEALLOCATE token_constraint_cursor;

        EXEC sys.sp_executesql N'ALTER TABLE dbo.PASSWORD_RESET_TOKENS DROP COLUMN token;';
    END;

    DECLARE @hasNullHash bit = 0;
    EXEC sys.sp_executesql
        N'SELECT @hasNullHash = CASE WHEN EXISTS (
              SELECT 1 FROM dbo.PASSWORD_RESET_TOKENS WHERE token_hash IS NULL
          ) THEN 1 ELSE 0 END;',
        N'@hasNullHash bit OUTPUT',
        @hasNullHash = @hasNullHash OUTPUT;

    IF @hasNullHash = 1
        THROW 51001, 'A reset token could not be migrated to its secure hash.', 1;

    IF EXISTS (SELECT 1 FROM sys.columns
               WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_TOKENS')
                 AND name = 'token_hash' AND is_nullable = 1)
        EXEC sys.sp_executesql
            N'ALTER TABLE dbo.PASSWORD_RESET_TOKENS ALTER COLUMN token_hash CHAR(64) NOT NULL;';
END;

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_TOKENS')
      AND name = 'UX_PASSWORD_RESET_TOKENS_HASH'
)
    EXEC sys.sp_executesql
        N'CREATE UNIQUE INDEX UX_PASSWORD_RESET_TOKENS_HASH
          ON dbo.PASSWORD_RESET_TOKENS(token_hash);';

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_TOKENS')
      AND name = 'IX_PASSWORD_RESET_TOKENS_USER'
)
    EXEC sys.sp_executesql
        N'CREATE INDEX IX_PASSWORD_RESET_TOKENS_USER
          ON dbo.PASSWORD_RESET_TOKENS(user_id);';

COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;

PRINT 'Migration 19 added secure, hashed, expiring password reset tokens.';
GO
