USE campusfind;
GO
SET XACT_ABORT ON;
GO

IF OBJECT_ID('dbo.CONVERSATIONS', 'U') IS NULL
    THROW 51000, 'Run migration 15 before migration 16.', 1;
IF OBJECT_ID('dbo.CLAIMS', 'U') IS NULL OR OBJECT_ID('dbo.ITEM_REPORTS', 'U') IS NULL
    THROW 51001, 'Run the core CampusFind schema before migration 16.', 1;
GO

IF COL_LENGTH('dbo.CONVERSATIONS', 'claim_id') IS NULL
    ALTER TABLE dbo.CONVERSATIONS ADD claim_id INT NULL;
IF COL_LENGTH('dbo.CONVERSATIONS', 'item_report_id') IS NULL
    ALTER TABLE dbo.CONVERSATIONS ADD item_report_id INT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys
               WHERE name = 'FK_CONVERSATIONS_CLAIMS'
                 AND parent_object_id = OBJECT_ID('dbo.CONVERSATIONS'))
    ALTER TABLE dbo.CONVERSATIONS WITH CHECK
        ADD CONSTRAINT FK_CONVERSATIONS_CLAIMS
        FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS(claim_id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys
               WHERE name = 'FK_CONVERSATIONS_ITEM_REPORTS'
                 AND parent_object_id = OBJECT_ID('dbo.CONVERSATIONS'))
    ALTER TABLE dbo.CONVERSATIONS WITH CHECK
        ADD CONSTRAINT FK_CONVERSATIONS_ITEM_REPORTS
        FOREIGN KEY (item_report_id) REFERENCES dbo.ITEM_REPORTS(report_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints
               WHERE name = 'CK_CONVERSATIONS_EXACTLY_ONE_CASE'
                 AND parent_object_id = OBJECT_ID('dbo.CONVERSATIONS'))
BEGIN
    -- Preserve readability of pre-migration conversations; enforce the case link on new/updated rows.
    ALTER TABLE dbo.CONVERSATIONS WITH NOCHECK
        ADD CONSTRAINT CK_CONVERSATIONS_EXACTLY_ONE_CASE
        CHECK ((claim_id IS NULL AND item_report_id IS NOT NULL)
            OR (claim_id IS NOT NULL AND item_report_id IS NULL));
END;
GO

PRINT 'Migration 16 linked conversations to a claim or found-item report.';
GO
