USE campusfind;
GO
SET XACT_ABORT ON;
GO

IF OBJECT_ID('dbo.ITEM_REPORTS', 'U') IS NULL
    THROW 51000, 'ITEM_REPORTS must exist before applying migration 17.', 1;
GO

IF COL_LENGTH('dbo.ITEM_REPORTS', 'verification_details') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD verification_details VARCHAR(1000) NULL;
GO

PRINT 'Migration 17 added optional private item verification details.';
GO
