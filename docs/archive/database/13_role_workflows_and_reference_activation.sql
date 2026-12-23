USE campusfind;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET XACT_ABORT ON;
GO

/*
  Safe, repeatable expansion for found-report review/custody, claim assignment/history,
  reference soft deactivation, and generic audit targets. This migration only adds
  columns/tables/indexes and backfills; it does not delete or recreate business data.
  Run after migrations 10, 11, and 12 on an existing CampusFind database.
*/

/* Categories were previously permanent references with no active flag. Existing
   categories remain available; admins may deactivate them after this migration. */
IF COL_LENGTH('dbo.CATEGORIES', 'is_active') IS NULL
    ALTER TABLE dbo.CATEGORIES ADD is_active BIT NULL;
GO

UPDATE dbo.CATEGORIES SET is_active = 1 WHERE is_active IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints dc
    JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
    WHERE dc.parent_object_id = OBJECT_ID('dbo.CATEGORIES') AND c.name = 'is_active'
)
    ALTER TABLE dbo.CATEGORIES ADD CONSTRAINT DF_CATEGORIES_is_active DEFAULT (1) FOR is_active;
GO

IF COLUMNPROPERTY(OBJECT_ID('dbo.CATEGORIES'), 'is_active', 'AllowsNull') = 1
    ALTER TABLE dbo.CATEGORIES ALTER COLUMN is_active BIT NOT NULL;
GO

/* Add separate report-review and physical-custody state. Old reports are treated
   as already approved because they were visible/claimable before this workflow. */
IF COL_LENGTH('dbo.ITEM_REPORTS', 'review_status') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD review_status VARCHAR(20) NULL;
IF COL_LENGTH('dbo.ITEM_REPORTS', 'custody_status') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD custody_status VARCHAR(30) NULL;
IF COL_LENGTH('dbo.ITEM_REPORTS', 'reviewed_by_user_id') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD reviewed_by_user_id INT NULL;
IF COL_LENGTH('dbo.ITEM_REPORTS', 'reviewed_at') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD reviewed_at DATETIME2(0) NULL;
IF COL_LENGTH('dbo.ITEM_REPORTS', 'review_note') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD review_note VARCHAR(500) NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints dc
    JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
    WHERE dc.parent_object_id = OBJECT_ID('dbo.ITEM_REPORTS') AND c.name = 'review_status'
)
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT DF_ITEM_REPORTS_review_status DEFAULT ('APPROVED') FOR review_status;
GO

UPDATE dbo.ITEM_REPORTS SET review_status = 'APPROVED' WHERE review_status IS NULL;
GO

/* Preserve old status history and handover records when deriving custody. A
   closed report with no historical evidence safely falls back to WITH_FINDER. */
UPDATE r
SET custody_status = CASE
    WHEN r.report_type = 'LOST' THEN NULL
    WHEN COALESCE(lastHandover.handover_type, '') = 'RELEASED' OR r.status = 'RETURNED'
        OR priorStatus.new_status = 'RETURNED' THEN 'RELEASED'
    WHEN COALESCE(lastHandover.handover_type, '') = 'RECEIVED'
        OR r.status IN ('IN_OFFICE', 'CLAIMED')
        OR priorStatus.new_status IN ('IN_OFFICE', 'CLAIMED') THEN 'RECEIVED_IN_OFFICE'
    ELSE 'WITH_FINDER'
END
FROM dbo.ITEM_REPORTS r
OUTER APPLY (
    SELECT TOP (1) h.handover_type
    FROM dbo.ITEM_HANDOVERS h
    WHERE h.report_id = r.report_id
    ORDER BY h.handover_date DESC, h.handover_id DESC
) lastHandover
OUTER APPLY (
    SELECT TOP (1) sh.new_status
    FROM dbo.ITEM_STATUS_HISTORY sh
    WHERE sh.report_id = r.report_id AND sh.new_status <> 'CLOSED'
    ORDER BY sh.changed_at DESC, sh.history_id DESC
) priorStatus
WHERE r.custody_status IS NULL;
GO

IF COLUMNPROPERTY(OBJECT_ID('dbo.ITEM_REPORTS'), 'review_status', 'AllowsNull') = 1
    ALTER TABLE dbo.ITEM_REPORTS ALTER COLUMN review_status VARCHAR(20) NOT NULL;
GO

IF OBJECT_ID('dbo.CK_ITEM_REPORTS_REVIEW_STATUS', 'C') IS NOT NULL
    ALTER TABLE dbo.ITEM_REPORTS DROP CONSTRAINT CK_ITEM_REPORTS_REVIEW_STATUS;
IF OBJECT_ID('dbo.CK_ITEM_REPORTS_CUSTODY_STATUS', 'C') IS NOT NULL
    ALTER TABLE dbo.ITEM_REPORTS DROP CONSTRAINT CK_ITEM_REPORTS_CUSTODY_STATUS;
GO

ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT CK_ITEM_REPORTS_REVIEW_STATUS
    CHECK (review_status IN ('PENDING_REVIEW', 'APPROVED', 'REJECTED'));
ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT CK_ITEM_REPORTS_CUSTODY_STATUS
    CHECK (custody_status IS NULL OR custody_status IN ('WITH_FINDER', 'RECEIVED_IN_OFFICE', 'RELEASED'));
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_REPORTS_REVIEWER')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT FK_ITEM_REPORTS_REVIEWER
        FOREIGN KEY (reviewed_by_user_id) REFERENCES dbo.USERS (user_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ITEM_REPORTS_review_custody' AND object_id = OBJECT_ID('dbo.ITEM_REPORTS'))
    CREATE INDEX IX_ITEM_REPORTS_review_custody
        ON dbo.ITEM_REPORTS (report_type, review_status, custody_status, created_at);
GO

/* Expand claim states and attach current assignment metadata. Existing claims
   remain in their prior status and are initially unassigned. */
IF OBJECT_ID('dbo.CK_CLAIMS_STATUS', 'C') IS NOT NULL
    ALTER TABLE dbo.CLAIMS DROP CONSTRAINT CK_CLAIMS_STATUS;
IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_pending_per_claimant' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    DROP INDEX UX_CLAIMS_one_pending_per_claimant ON dbo.CLAIMS;
IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_approved_per_report' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    DROP INDEX UX_CLAIMS_one_approved_per_report ON dbo.CLAIMS;
IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_claimant_status' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    DROP INDEX IX_CLAIMS_claimant_status ON dbo.CLAIMS;
IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_assignment_status' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    DROP INDEX IX_CLAIMS_assignment_status ON dbo.CLAIMS;
GO

IF COL_LENGTH('dbo.CLAIMS', 'assigned_officer_user_id') IS NULL
    ALTER TABLE dbo.CLAIMS ADD assigned_officer_user_id INT NULL;
IF COL_LENGTH('dbo.CLAIMS', 'assigned_at') IS NULL
    ALTER TABLE dbo.CLAIMS ADD assigned_at DATETIME2(0) NULL;
GO

IF EXISTS (SELECT 1 FROM dbo.CLAIMS WHERE claim_status NOT IN
    ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'ASSIGNED', 'UNDER_REVIEW', 'ADDITIONAL_INFORMATION_REQUIRED'))
    THROW 51060, 'CLAIMS contains an unrecognized status; resolve it before applying workflow constraints.', 1;
GO

ALTER TABLE dbo.CLAIMS ALTER COLUMN claim_status VARCHAR(40) NOT NULL;
ALTER TABLE dbo.CLAIMS ADD CONSTRAINT CK_CLAIMS_STATUS
    CHECK (claim_status IN ('PENDING', 'ASSIGNED', 'UNDER_REVIEW', 'ADDITIONAL_INFORMATION_REQUIRED', 'APPROVED', 'REJECTED', 'CANCELLED'));
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIMS_ASSIGNED_OFFICER')
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT FK_CLAIMS_ASSIGNED_OFFICER
        FOREIGN KEY (assigned_officer_user_id) REFERENCES dbo.USERS (user_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_assignment_status' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE INDEX IX_CLAIMS_assignment_status
        ON dbo.CLAIMS (assigned_officer_user_id, claim_status, created_at);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_claimant_status' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE INDEX IX_CLAIMS_claimant_status
        ON dbo.CLAIMS (claimant_user_id, claim_status, created_at);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_pending_per_claimant' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE UNIQUE INDEX UX_CLAIMS_one_pending_per_claimant
        ON dbo.CLAIMS (report_id, claimant_user_id) WHERE claim_status = 'PENDING';
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_approved_per_report' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE UNIQUE INDEX UX_CLAIMS_one_approved_per_report
        ON dbo.CLAIMS (report_id) WHERE claim_status = 'APPROVED';
GO

/* Append-only application workflow history. */
IF OBJECT_ID('dbo.CLAIM_HISTORY', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CLAIM_HISTORY (
        history_id INT IDENTITY(1,1) NOT NULL,
        claim_id INT NOT NULL,
        actor_user_id INT NOT NULL,
        assigned_officer_user_id INT NULL,
        action VARCHAR(40) NOT NULL,
        from_status VARCHAR(40) NULL,
        to_status VARCHAR(40) NULL,
        details VARCHAR(1000) NULL,
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_CLAIM_HISTORY_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CLAIM_HISTORY PRIMARY KEY (history_id)
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_HISTORY_CLAIM')
    ALTER TABLE dbo.CLAIM_HISTORY ADD CONSTRAINT FK_CLAIM_HISTORY_CLAIM
        FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_HISTORY_ACTOR')
    ALTER TABLE dbo.CLAIM_HISTORY ADD CONSTRAINT FK_CLAIM_HISTORY_ACTOR
        FOREIGN KEY (actor_user_id) REFERENCES dbo.USERS (user_id);
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_HISTORY_ASSIGNED_OFFICER')
    ALTER TABLE dbo.CLAIM_HISTORY ADD CONSTRAINT FK_CLAIM_HISTORY_ASSIGNED_OFFICER
        FOREIGN KEY (assigned_officer_user_id) REFERENCES dbo.USERS (user_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIM_HISTORY_claim_date' AND object_id = OBJECT_ID('dbo.CLAIM_HISTORY'))
    CREATE INDEX IX_CLAIM_HISTORY_claim_date ON dbo.CLAIM_HISTORY (claim_id, created_at);
GO

/* Generic audit target columns support categories, locations, claims, reports,
   handovers, and users while retaining legacy target/report foreign keys. */
IF COL_LENGTH('dbo.AUDIT_LOGS', 'target_type') IS NULL
    ALTER TABLE dbo.AUDIT_LOGS ADD target_type VARCHAR(30) NULL;
IF COL_LENGTH('dbo.AUDIT_LOGS', 'target_id') IS NULL
    ALTER TABLE dbo.AUDIT_LOGS ADD target_id VARCHAR(64) NULL;
GO

UPDATE a
SET target_type = COALESCE(a.target_type, CASE
        WHEN a.report_id IS NOT NULL THEN 'ITEM_REPORT'
        WHEN a.target_user_id IS NOT NULL THEN 'USER'
        ELSE 'SYSTEM'
    END),
    target_id = COALESCE(a.target_id,
        CASE WHEN r.public_id IS NOT NULL THEN CONVERT(VARCHAR(36), r.public_id) END,
        CASE WHEN u.public_id IS NOT NULL THEN CONVERT(VARCHAR(36), u.public_id) END,
        CASE WHEN a.report_id IS NOT NULL THEN CONVERT(VARCHAR(20), a.report_id) END,
        CASE WHEN a.target_user_id IS NOT NULL THEN CONVERT(VARCHAR(20), a.target_user_id) END,
        'LEGACY')
FROM dbo.AUDIT_LOGS a
LEFT JOIN dbo.ITEM_REPORTS r ON r.report_id = a.report_id
LEFT JOIN dbo.USERS u ON u.user_id = a.target_user_id
WHERE a.target_type IS NULL OR a.target_id IS NULL;
GO

PRINT 'Role workflows and reference activation are ready. No existing records were removed.';
GO
