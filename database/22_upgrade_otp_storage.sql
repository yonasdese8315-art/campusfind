-- Upgrade an existing CampusFind database for purpose-specific hashed OTPs.
-- Back up first. Run this file in SSMS against the intended SQL Server instance.
USE campusfind;
GO

SET XACT_ABORT ON;
GO

BEGIN TRY
    BEGIN TRANSACTION;

    IF OBJECT_ID('dbo.PASSWORD_RESET_OTP', 'U') IS NULL
        THROW 51000, 'PASSWORD_RESET_OTP is missing. Review the database setup first.', 1;

    IF COL_LENGTH('dbo.PASSWORD_RESET_OTP', 'purpose') IS NULL
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.PASSWORD_RESET_OTP
            ADD purpose VARCHAR(32) NOT NULL
                CONSTRAINT DF_PASSWORD_RESET_OTP_PURPOSE DEFAULT (''PASSWORD_RESET'') WITH VALUES;';

    -- Preserve any existing purpose values. Legacy rows without a purpose are reset codes.
    EXEC sys.sp_executesql N'
        UPDATE dbo.PASSWORD_RESET_OTP SET purpose = ''PASSWORD_RESET'' WHERE purpose IS NULL;';

    IF EXISTS (
        SELECT 1 FROM sys.columns
        WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP')
          AND name = 'purpose' AND is_nullable = 1
    )
        EXEC sys.sp_executesql N'ALTER TABLE dbo.PASSWORD_RESET_OTP ALTER COLUMN purpose VARCHAR(32) NOT NULL;';

    IF NOT EXISTS (
        SELECT 1 FROM sys.default_constraints AS dc
        INNER JOIN sys.columns AS c
            ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
        WHERE dc.parent_object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP') AND c.name = 'purpose'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.PASSWORD_RESET_OTP ADD CONSTRAINT DF_PASSWORD_RESET_OTP_PURPOSE
            DEFAULT (''PASSWORD_RESET'') FOR purpose;';

    DECLARE @codeType SYSNAME, @codeLength SMALLINT, @restoreCodeIndex BIT = 0;
    SELECT @codeType = TYPE_NAME(system_type_id), @codeLength = max_length
    FROM sys.columns
    WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP') AND name = 'otp_code';

    IF @codeType IS NULL OR @codeType NOT IN ('char', 'varchar')
        THROW 51001, 'Unexpected otp_code type. Review the schema before upgrading.', 1;

    IF @codeLength <> -1 AND @codeLength < 64
    BEGIN
        -- Rebuild only the standard legacy index. Custom indexes need manual review.
        IF EXISTS (
            SELECT 1 FROM sys.indexes AS i
            INNER JOIN sys.index_columns AS ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
            INNER JOIN sys.columns AS c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
            WHERE i.object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP') AND c.name = 'otp_code'
              AND i.name <> 'IDX_OTP_CODE'
        )
            THROW 51002, 'A custom otp_code index exists. Review it before upgrading.', 1;

        IF EXISTS (
            SELECT 1 FROM sys.indexes
            WHERE object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP') AND name = 'IDX_OTP_CODE'
        )
        BEGIN
            IF NOT EXISTS (
                SELECT 1 FROM sys.indexes AS i
                INNER JOIN sys.index_columns AS ic ON ic.object_id = i.object_id AND ic.index_id = i.index_id
                INNER JOIN sys.columns AS c ON c.object_id = ic.object_id AND c.column_id = ic.column_id
                WHERE i.object_id = OBJECT_ID('dbo.PASSWORD_RESET_OTP') AND i.name = 'IDX_OTP_CODE'
                  AND i.type = 2 AND i.is_unique = 0 AND i.has_filter = 0
                  AND c.name = 'otp_code' AND ic.key_ordinal = 1
                  AND (SELECT COUNT(*) FROM sys.index_columns AS all_ic
                       WHERE all_ic.object_id = i.object_id AND all_ic.index_id = i.index_id) = 1
            )
                THROW 51003, 'IDX_OTP_CODE has a custom definition. Review it before upgrading.', 1;

            EXEC sys.sp_executesql N'DROP INDEX IDX_OTP_CODE ON dbo.PASSWORD_RESET_OTP;';
            SET @restoreCodeIndex = 1;
        END;

        EXEC sys.sp_executesql N'ALTER TABLE dbo.PASSWORD_RESET_OTP ALTER COLUMN otp_code VARCHAR(64) NOT NULL;';
        IF @restoreCodeIndex = 1
            EXEC sys.sp_executesql N'CREATE INDEX IDX_OTP_CODE ON dbo.PASSWORD_RESET_OTP(otp_code);';
    END;

    COMMIT TRANSACTION;
    PRINT 'OTP storage upgrade completed.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
