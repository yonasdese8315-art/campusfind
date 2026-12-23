USE campusfind;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* ============================================================================
   1. Reconcile dbo.LOCATIONS for configurable campus context
      (Bahir Dar University - Polytechnic Campus)
   ============================================================================ */
IF COL_LENGTH('dbo.LOCATIONS', 'campus_name') IS NULL
    ALTER TABLE dbo.LOCATIONS
        ADD campus_name VARCHAR(120) NOT NULL
            CONSTRAINT DF_LOCATIONS_campuas_name DEFAULT ('Bahir Dar University - Polytechnic Campus');
GO

/* Normalize both the previously misspelled project constraint and SQL Server's
   generated default names. The data and default value remain unchanged. */
DECLARE @campusDefaultName SYSNAME;
SELECT @campusDefaultName = dc.name
FROM sys.default_constraints dc
JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
WHERE dc.parent_object_id = OBJECT_ID('dbo.LOCATIONS') AND c.name = 'campus_name';
IF @campusDefaultName IS NOT NULL AND @campusDefaultName <> 'DF_LOCATIONS_campus_name'
    EXEC(N'ALTER TABLE dbo.LOCATIONS DROP CONSTRAINT ' + QUOTENAME(@campusDefaultName));
IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints dc
    JOIN sys.columns c ON c.object_id = dc.parent_object_id AND c.column_id = dc.parent_column_id
    WHERE dc.parent_object_id = OBJECT_ID('dbo.LOCATIONS') AND c.name = 'campus_name'
)
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT DF_LOCATIONS_campus_name DEFAULT ('Bahir Dar University - Polytechnic Campus') FOR campus_name;
GO

IF COL_LENGTH('dbo.LOCATIONS', 'location_category') IS NULL
    ALTER TABLE dbo.LOCATIONS
        ADD location_category VARCHAR(60) NOT NULL
            CONSTRAINT DF_LOCATIONS_location_category DEFAULT ('OTHER');
GO

IF COL_LENGTH('dbo.LOCATIONS', 'is_active') IS NULL
    ALTER TABLE dbo.LOCATIONS
        ADD is_active BIT NOT NULL
            CONSTRAINT DF_LOCATIONS_is_active DEFAULT (1);
GO

UPDATE dbo.LOCATIONS
SET campus_name = 'Bahir Dar University - Polytechnic Campus',
    location_category = CASE
        WHEN building_name LIKE '%Library%' THEN 'LIBRARY'
        WHEN building_name LIKE '%Cafeteria%' THEN 'CAFETERIA'
        WHEN building_name LIKE '%Security%' OR building_name LIKE '%Admin%' THEN 'ADMINISTRATION'
        WHEN building_name LIKE '%Lab%' THEN 'LABORATORY'
        WHEN building_name LIKE '%Dorm%' THEN 'DORMITORY'
        WHEN building_name LIKE '%Sport%' OR building_name LIKE '%Recreation%' THEN 'SPORTS_RECREATION'
        WHEN building_name LIKE '%Student Service%' THEN 'STUDENT_SERVICE'
        WHEN building_name LIKE '%Science%' OR building_name LIKE '%Academic%' THEN 'ACADEMIC_BUILDING'
        ELSE 'OTHER'
    END
WHERE campus_name IS NULL OR campus_name = '' OR location_category IS NULL OR location_category = '' OR location_category = 'OTHER';
GO

-- No illustrative buildings are seeded here. Existing location rows remain
-- intact; administrators add verified locations through the catalog UI.
GO

/* ============================================================================
   2. Reconcile dbo.ITEM_REPORTS (public_id & optional location_detail)
   ============================================================================ */
IF COL_LENGTH('dbo.ITEM_REPORTS', 'public_id') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD public_id UNIQUEIDENTIFIER NULL;
GO

UPDATE dbo.ITEM_REPORTS
SET public_id = NEWID()
WHERE public_id IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints
    WHERE name = 'DF_ITEM_REPORTS_public_id'
      AND parent_object_id = OBJECT_ID('dbo.ITEM_REPORTS')
)
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT DF_ITEM_REPORTS_public_id DEFAULT (NEWID()) FOR public_id;
GO

ALTER TABLE dbo.ITEM_REPORTS ALTER COLUMN public_id UNIQUEIDENTIFIER NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_REPORTS_public_id' AND object_id = OBJECT_ID('dbo.ITEM_REPORTS'))
    CREATE UNIQUE INDEX UX_ITEM_REPORTS_public_id ON dbo.ITEM_REPORTS (public_id);
GO

IF COL_LENGTH('dbo.ITEM_REPORTS', 'location_detail') IS NULL
    ALTER TABLE dbo.ITEM_REPORTS ADD location_detail VARCHAR(150) NULL;
GO

/* ============================================================================
   3. Reconcile dbo.CLAIMS to canonical columns + public_id + CANCELLED status
   ============================================================================ */
IF COL_LENGTH('dbo.CLAIMS', 'public_id') IS NULL
    ALTER TABLE dbo.CLAIMS ADD public_id UNIQUEIDENTIFIER NULL;
GO

UPDATE dbo.CLAIMS
SET public_id = NEWID()
WHERE public_id IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints
    WHERE name = 'DF_CLAIMS_public_id'
      AND parent_object_id = OBJECT_ID('dbo.CLAIMS')
)
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT DF_CLAIMS_public_id DEFAULT (NEWID()) FOR public_id;
GO

ALTER TABLE dbo.CLAIMS ALTER COLUMN public_id UNIQUEIDENTIFIER NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_public_id' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE UNIQUE INDEX UX_CLAIMS_public_id ON dbo.CLAIMS (public_id);
GO

/* Ensure canonical columns exist before copying legacy values into them. */
IF COL_LENGTH('dbo.CLAIMS', 'claimant_user_id') IS NULL
BEGIN
    IF COL_LENGTH('dbo.CLAIMS', 'claimant_id') IS NULL
        THROW 51022, 'CLAIMS has neither claimant_user_id nor claimant_id; inspect the schema before migration.', 1;
    ALTER TABLE dbo.CLAIMS ADD claimant_user_id INT NULL;
END;

IF COL_LENGTH('dbo.CLAIMS', 'proof_description') IS NULL
BEGIN
    IF COL_LENGTH('dbo.CLAIMS', 'verification_answer') IS NULL
        THROW 51023, 'CLAIMS has neither proof_description nor verification_answer; inspect the schema before migration.', 1;
    ALTER TABLE dbo.CLAIMS ADD proof_description VARCHAR(1000) NULL;
END;

IF COL_LENGTH('dbo.CLAIMS', 'claim_status') IS NULL
    ALTER TABLE dbo.CLAIMS ADD claim_status VARCHAR(20) NULL;

IF COL_LENGTH('dbo.CLAIMS', 'verification_note') IS NULL
    ALTER TABLE dbo.CLAIMS ADD verification_note VARCHAR(500) NULL;
GO

IF COL_LENGTH('dbo.CLAIMS', 'claimant_id') IS NOT NULL
BEGIN
    EXEC sys.sp_executesql N'
        UPDATE dbo.CLAIMS
        SET claimant_user_id = claimant_id
        WHERE claimant_user_id IS NULL AND claimant_id IS NOT NULL;';
END;
GO

IF COL_LENGTH('dbo.CLAIMS', 'verification_answer') IS NOT NULL
BEGIN
    EXEC sys.sp_executesql N'
        UPDATE dbo.CLAIMS
        SET proof_description = verification_answer
        WHERE (proof_description IS NULL OR LTRIM(RTRIM(proof_description)) = '''')
          AND verification_answer IS NOT NULL;';
END;
GO

IF COL_LENGTH('dbo.CLAIMS', 'status') IS NOT NULL
BEGIN
    EXEC sys.sp_executesql N'
        IF EXISTS (
            SELECT 1 FROM dbo.CLAIMS
            WHERE status IS NOT NULL
              AND UPPER(LTRIM(RTRIM(status))) NOT IN (''PENDING'', ''APPROVED'', ''REJECTED'', ''CANCELLED'')
        )
        BEGIN
            THROW 51025, ''CLAIMS has legacy status values that need an explicit mapping before migration.'', 1;
        END;';
    EXEC sys.sp_executesql N'
        UPDATE dbo.CLAIMS
        SET claim_status = UPPER(LTRIM(RTRIM(status)))
        WHERE status IS NOT NULL AND UPPER(LTRIM(RTRIM(status))) IN (''PENDING'', ''APPROVED'', ''REJECTED'', ''CANCELLED'');';
END;
GO

IF COL_LENGTH('dbo.CLAIMS', 'review_note') IS NOT NULL
BEGIN
    EXEC sys.sp_executesql N'
        UPDATE dbo.CLAIMS
        SET verification_note = LEFT(review_note, 500)
        WHERE verification_note IS NULL AND review_note IS NOT NULL;';
END;
GO

IF EXISTS (
    SELECT 1 FROM dbo.CLAIMS
    WHERE claim_status IS NOT NULL
      AND claim_status NOT IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED')
)
    THROW 51033, 'CLAIMS contains unsupported canonical claim_status values.', 1;
GO

/* New writes use canonical columns. Keep legacy values but allow the application
   to omit them; data has already been copied to the canonical columns above. */
IF COL_LENGTH('dbo.CLAIMS', 'claimant_id') IS NOT NULL
   AND COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'claimant_id', 'AllowsNull') = 0
    ALTER TABLE dbo.CLAIMS ALTER COLUMN claimant_id INT NULL;
IF COL_LENGTH('dbo.CLAIMS', 'verification_answer') IS NOT NULL
   AND COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'verification_answer', 'AllowsNull') = 0
    ALTER TABLE dbo.CLAIMS ALTER COLUMN verification_answer VARCHAR(1000) NULL;
IF COL_LENGTH('dbo.CLAIMS', 'status') IS NOT NULL
   AND COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'status', 'AllowsNull') = 0
    ALTER TABLE dbo.CLAIMS ALTER COLUMN status VARCHAR(20) NULL;
IF COL_LENGTH('dbo.CLAIMS', 'review_note') IS NOT NULL
   AND COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'review_note', 'AllowsNull') = 0
    ALTER TABLE dbo.CLAIMS ALTER COLUMN review_note VARCHAR(500) NULL;

UPDATE dbo.CLAIMS SET claim_status = 'PENDING' WHERE claim_status IS NULL;
GO

IF EXISTS (SELECT 1 FROM dbo.CLAIMS WHERE claimant_user_id IS NULL OR proof_description IS NULL)
    THROW 51020, 'CLAIMS contains NULL claimant_user_id or proof_description after migration.', 1;
GO

IF EXISTS (
    SELECT 1 FROM dbo.CLAIMS c
    LEFT JOIN dbo.USERS u ON u.user_id = c.claimant_user_id
    WHERE u.user_id IS NULL
)
    THROW 51024, 'CLAIMS contains claimant_user_id values without a matching USERS row.', 1;
GO

IF COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'claim_status', 'AllowsNull') = 1
    ALTER TABLE dbo.CLAIMS ALTER COLUMN claim_status VARCHAR(20) NOT NULL;
GO

IF EXISTS (
    SELECT 1 FROM dbo.CLAIMS
    WHERE claim_status = 'PENDING'
    GROUP BY report_id, claimant_user_id
    HAVING COUNT(*) > 1
)
    THROW 51027, 'Duplicate pending claims exist for the same report and claimant; resolve them before adding the unique index.', 1;
GO

IF EXISTS (
    SELECT 1 FROM dbo.CLAIMS
    WHERE claim_status = 'APPROVED'
    GROUP BY report_id
    HAVING COUNT(*) > 1
)
    THROW 51028, 'More than one claim is approved for a report; resolve the workflow before adding the unique index.', 1;
GO

IF COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'claimant_user_id', 'AllowsNull') = 1
BEGIN
    IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_pending_per_claimant' AND object_id = OBJECT_ID('dbo.CLAIMS'))
        DROP INDEX UX_CLAIMS_one_pending_per_claimant ON dbo.CLAIMS;
    IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_claimant_status' AND object_id = OBJECT_ID('dbo.CLAIMS'))
        DROP INDEX IX_CLAIMS_claimant_status ON dbo.CLAIMS;

    ALTER TABLE dbo.CLAIMS ALTER COLUMN claimant_user_id INT NOT NULL;
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_pending_per_claimant' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE UNIQUE INDEX UX_CLAIMS_one_pending_per_claimant
        ON dbo.CLAIMS (report_id, claimant_user_id)
        WHERE claim_status = 'PENDING';
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_claimant_status' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE INDEX IX_CLAIMS_claimant_status
        ON dbo.CLAIMS (claimant_user_id, claim_status, created_at);
GO

IF COLUMNPROPERTY(OBJECT_ID('dbo.CLAIMS'), 'proof_description', 'AllowsNull') = 1
    ALTER TABLE dbo.CLAIMS ALTER COLUMN proof_description VARCHAR(1000) NOT NULL;
GO

IF OBJECT_ID('dbo.CK_CLAIMS_STATUS', 'C') IS NOT NULL
    ALTER TABLE dbo.CLAIMS DROP CONSTRAINT CK_CLAIMS_STATUS;
GO

ALTER TABLE dbo.CLAIMS
    ADD CONSTRAINT CK_CLAIMS_STATUS
    CHECK (claim_status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'));
GO

IF NOT EXISTS (
    SELECT 1
    FROM sys.foreign_key_columns fkc
    JOIN sys.columns parentColumn ON parentColumn.object_id = fkc.parent_object_id AND parentColumn.column_id = fkc.parent_column_id
    WHERE fkc.parent_object_id = OBJECT_ID('dbo.CLAIMS') AND parentColumn.name = 'claimant_user_id'
)
    ALTER TABLE dbo.CLAIMS
        ADD CONSTRAINT FK_CLAIMS_CLAIMANT_CANONICAL
        FOREIGN KEY (claimant_user_id) REFERENCES dbo.USERS (user_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_approved_per_report' AND object_id = OBJECT_ID('dbo.CLAIMS'))
    CREATE UNIQUE INDEX UX_CLAIMS_one_approved_per_report
        ON dbo.CLAIMS (report_id)
        WHERE claim_status = 'APPROVED';
GO

/* ============================================================================
   4. Ensure dbo.CLAIM_EVIDENCE exists
   ============================================================================ */
IF OBJECT_ID('dbo.CLAIM_EVIDENCE', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CLAIM_EVIDENCE (
        evidence_id INT IDENTITY(1,1) NOT NULL,
        claim_id INT NOT NULL,
        file_path VARCHAR(500) NOT NULL,
        file_type VARCHAR(100) NOT NULL,
        uploaded_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_CLAIM_EVIDENCE_uploaded_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CLAIM_EVIDENCE PRIMARY KEY (evidence_id),
        CONSTRAINT FK_CLAIM_EVIDENCE_CLAIMS FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id)
    );
END;
GO

IF OBJECT_ID('dbo.FK_CLAIM_EVIDENCE_CLAIMS', 'F') IS NULL
    ALTER TABLE dbo.CLAIM_EVIDENCE
        ADD CONSTRAINT FK_CLAIM_EVIDENCE_CLAIMS
        FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);
GO

/* ============================================================================
   5. Reconcile dbo.ITEM_HANDOVERS (public_id)
   ============================================================================ */
/* Preserve legacy handover rows while adding the canonical fields used by JPA. */
IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'report_id') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD report_id INT NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'officer_id') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD officer_id INT NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'handover_type') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD handover_type VARCHAR(10) NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'giver_name') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD giver_name VARCHAR(120) NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'recipient_name') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD recipient_name VARCHAR(120) NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'identity_verified') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD identity_verified BIT NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'notes') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD notes VARCHAR(1000) NULL;
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'officer_user_id') IS NOT NULL
    EXEC sys.sp_executesql N'UPDATE dbo.ITEM_HANDOVERS SET officer_id = officer_user_id WHERE officer_id IS NULL';
GO

IF EXISTS (
    SELECT 1
    FROM dbo.ITEM_HANDOVERS h
    JOIN dbo.CLAIMS c ON c.claim_id = h.claim_id
    WHERE h.report_id IS NOT NULL AND h.report_id <> c.report_id
)
    THROW 51034, 'ITEM_HANDOVERS report_id conflicts with the report referenced by its claim.', 1;
GO

UPDATE h
SET h.report_id = COALESCE(c.report_id, h.report_id),
    h.handover_type = COALESCE(h.handover_type, 'RELEASED'),
    h.giver_name = COALESCE(h.giver_name, 'Not recorded (legacy)'),
    h.recipient_name = COALESCE(h.recipient_name, u.full_name, 'Recorded recipient'),
    h.identity_verified = COALESCE(h.identity_verified, 0),
    h.notes = COALESCE(h.notes, h.handover_note)
FROM dbo.ITEM_HANDOVERS h
LEFT JOIN dbo.CLAIMS c ON c.claim_id = h.claim_id
LEFT JOIN dbo.USERS u ON u.user_id = c.claimant_user_id;
GO

UPDATE dbo.ITEM_HANDOVERS
SET handover_type = UPPER(LTRIM(RTRIM(handover_type)))
WHERE handover_type IS NOT NULL;
GO

IF EXISTS (SELECT 1 FROM dbo.ITEM_HANDOVERS WHERE report_id IS NULL OR officer_id IS NULL OR handover_type IS NULL OR giver_name IS NULL OR recipient_name IS NULL OR identity_verified IS NULL)
    THROW 51021, 'ITEM_HANDOVERS has rows that could not be reconciled. Review claim and officer references before retrying.', 1;
GO

IF EXISTS (
    SELECT 1 FROM dbo.ITEM_HANDOVERS h
    LEFT JOIN dbo.ITEM_REPORTS r ON r.report_id = h.report_id
    WHERE r.report_id IS NULL
)
    THROW 51029, 'ITEM_HANDOVERS contains report_id values without a matching item report.', 1;
GO

IF EXISTS (
    SELECT 1 FROM dbo.ITEM_HANDOVERS h
    LEFT JOIN dbo.USERS u ON u.user_id = h.officer_id
    WHERE u.user_id IS NULL
)
    THROW 51030, 'ITEM_HANDOVERS contains officer_id values without a matching user.', 1;
GO

IF EXISTS (
    SELECT 1 FROM dbo.ITEM_HANDOVERS h
    LEFT JOIN dbo.LOCATIONS l ON l.location_id = h.location_id
    WHERE h.location_id IS NOT NULL AND l.location_id IS NULL
)
    THROW 51035, 'ITEM_HANDOVERS contains location_id values without a matching location.', 1;
GO

IF EXISTS (
    SELECT 1 FROM dbo.ITEM_HANDOVERS h
    WHERE h.handover_type NOT IN ('RECEIVED', 'RELEASED')
)
    THROW 51031, 'ITEM_HANDOVERS contains unsupported handover_type values that need an explicit mapping.', 1;
GO

ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN report_id INT NOT NULL;
ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN officer_id INT NOT NULL;
ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN handover_type VARCHAR(10) NOT NULL;
ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN giver_name VARCHAR(120) NOT NULL;
ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN recipient_name VARCHAR(120) NOT NULL;
ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN identity_verified BIT NOT NULL;
/* Legacy schema keeps officer_user_id as a required column. New JPA writes officer_id. */
IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'officer_user_id') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.FK_ITEM_HANDOVERS_OFFICER', 'F') IS NOT NULL
        ALTER TABLE dbo.ITEM_HANDOVERS DROP CONSTRAINT FK_ITEM_HANDOVERS_OFFICER;

    ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN officer_user_id INT NULL;

    IF OBJECT_ID('dbo.FK_ITEM_HANDOVERS_OFFICER', 'F') IS NULL
        ALTER TABLE dbo.ITEM_HANDOVERS
            ADD CONSTRAINT FK_ITEM_HANDOVERS_OFFICER
            FOREIGN KEY (officer_user_id) REFERENCES dbo.USERS (user_id);
END;
IF COLUMNPROPERTY(OBJECT_ID('dbo.ITEM_HANDOVERS'), 'claim_id', 'AllowsNull') = 0
BEGIN
    IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_HANDOVERS_claim_id' AND object_id = OBJECT_ID('dbo.ITEM_HANDOVERS'))
        DROP INDEX UX_ITEM_HANDOVERS_claim_id ON dbo.ITEM_HANDOVERS;
    ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN claim_id INT NULL;
END;
GO

IF EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_HANDOVERS_claim_id' AND object_id = OBJECT_ID('dbo.ITEM_HANDOVERS'))
    DROP INDEX UX_ITEM_HANDOVERS_claim_id ON dbo.ITEM_HANDOVERS;
GO

IF EXISTS (
    SELECT 1 FROM dbo.ITEM_HANDOVERS
    WHERE claim_id IS NOT NULL
    GROUP BY claim_id
    HAVING COUNT(*) > 1
)
    THROW 51032, 'Multiple handovers already reference the same claim; inspect them before enforcing one release per claim.', 1;
GO

CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_claim_id
    ON dbo.ITEM_HANDOVERS (claim_id)
    WHERE claim_id IS NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_HANDOVERS_REPORTS' AND parent_object_id = OBJECT_ID('dbo.ITEM_HANDOVERS'))
    ALTER TABLE dbo.ITEM_HANDOVERS
        ADD CONSTRAINT FK_ITEM_HANDOVERS_REPORTS
        FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_HANDOVERS_OFFICERS' AND parent_object_id = OBJECT_ID('dbo.ITEM_HANDOVERS'))
    ALTER TABLE dbo.ITEM_HANDOVERS
        ADD CONSTRAINT FK_ITEM_HANDOVERS_OFFICERS
        FOREIGN KEY (officer_id) REFERENCES dbo.USERS (user_id);
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.foreign_key_columns fkc
    JOIN sys.columns parentColumn ON parentColumn.object_id = fkc.parent_object_id AND parentColumn.column_id = fkc.parent_column_id
    WHERE fkc.parent_object_id = OBJECT_ID('dbo.ITEM_HANDOVERS') AND parentColumn.name = 'claim_id'
)
    ALTER TABLE dbo.ITEM_HANDOVERS
        ADD CONSTRAINT FK_ITEM_HANDOVERS_CLAIMS_CANONICAL
        FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);
GO

IF COL_LENGTH('dbo.ITEM_HANDOVERS', 'public_id') IS NULL
    ALTER TABLE dbo.ITEM_HANDOVERS ADD public_id UNIQUEIDENTIFIER NULL;
GO

UPDATE dbo.ITEM_HANDOVERS
SET public_id = NEWID()
WHERE public_id IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints
    WHERE name = 'DF_ITEM_HANDOVERS_public_id'
      AND parent_object_id = OBJECT_ID('dbo.ITEM_HANDOVERS')
)
    ALTER TABLE dbo.ITEM_HANDOVERS ADD CONSTRAINT DF_ITEM_HANDOVERS_public_id DEFAULT (NEWID()) FOR public_id;
GO

ALTER TABLE dbo.ITEM_HANDOVERS ALTER COLUMN public_id UNIQUEIDENTIFIER NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_HANDOVERS_public_id' AND object_id = OBJECT_ID('dbo.ITEM_HANDOVERS'))
    CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_public_id ON dbo.ITEM_HANDOVERS (public_id);
GO

/* ============================================================================
   6. Ensure dbo.NOTIFICATIONS has report_id and claim_id columns & FKs
   ============================================================================ */
IF COL_LENGTH('dbo.NOTIFICATIONS', 'report_id') IS NULL
    ALTER TABLE dbo.NOTIFICATIONS ADD report_id INT NULL;
GO

IF COL_LENGTH('dbo.NOTIFICATIONS', 'claim_id') IS NULL
    ALTER TABLE dbo.NOTIFICATIONS ADD claim_id INT NULL;
GO

IF OBJECT_ID('dbo.FK_NOTIFICATIONS_ITEM_REPORTS', 'F') IS NULL
    ALTER TABLE dbo.NOTIFICATIONS
        ADD CONSTRAINT FK_NOTIFICATIONS_ITEM_REPORTS
        FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);
GO

IF OBJECT_ID('dbo.FK_NOTIFICATIONS_CLAIMS', 'F') IS NULL
    ALTER TABLE dbo.NOTIFICATIONS
        ADD CONSTRAINT FK_NOTIFICATIONS_CLAIMS
        FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);
GO
