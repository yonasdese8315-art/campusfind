ALTER TABLE dbo.USERS
    ADD CONSTRAINT CK_USERS_AFFILIATION
    CHECK (affiliation IS NULL OR affiliation IN ('STUDENT', 'STAFF', 'EXTERNAL'));

ALTER TABLE dbo.USERS
    ADD CONSTRAINT CK_USERS_ACCOUNT_STATUS
    CHECK (account_status IN ('ACTIVE', 'SUSPENDED', 'DISABLED'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_TYPE
    CHECK (report_type IN ('LOST', 'FOUND'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_REVIEW_STATUS
    CHECK (review_status IN ('PENDING_REVIEW', 'APPROVED', 'REJECTED'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_ITEM_STATUS
    CHECK (
        (report_type = 'LOST' AND item_status IS NULL)
        OR
        (report_type = 'FOUND' AND item_status IS NOT NULL AND item_status IN
            ('AWAITING_HANDOVER', 'IN_OFFICE', 'RETURNED', 'CLOSED'))
    );

ALTER TABLE dbo.CLAIMS
    ADD CONSTRAINT CK_CLAIMS_STATUS
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'));

ALTER TABLE dbo.ITEM_HANDOVERS
    ADD CONSTRAINT CK_ITEM_HANDOVERS_TYPE
    CHECK (handover_type IN ('RECEIVED', 'RELEASED'));

ALTER TABLE dbo.ITEM_HANDOVERS
    ADD CONSTRAINT CK_ITEM_HANDOVERS_CLAIM_RULE
    CHECK (
        (handover_type = 'RECEIVED' AND claim_id IS NULL)
        OR
        (handover_type = 'RELEASED' AND claim_id IS NOT NULL)
    );

ALTER TABLE dbo.ITEM_HANDOVERS
    ADD CONSTRAINT CK_ITEM_HANDOVERS_RELEASE_IDENTITY
    CHECK (handover_type <> 'RELEASED' OR identity_verified = 1);

CREATE UNIQUE INDEX UX_ROLES_role_name
    ON dbo.ROLES (role_name);

CREATE UNIQUE INDEX UX_USERS_email
    ON dbo.USERS (email);

CREATE UNIQUE INDEX UX_CATEGORIES_category_name
    ON dbo.CATEGORIES (category_name);

CREATE UNIQUE INDEX UX_ITEM_REPORTS_reference_code
    ON dbo.ITEM_REPORTS (reference_code)
    WHERE reference_code IS NOT NULL;

CREATE UNIQUE INDEX UX_CLAIMS_one_approved_per_report
    ON dbo.CLAIMS (report_id)
    WHERE status = 'APPROVED';

CREATE UNIQUE INDEX UX_CLAIMS_one_active_per_claimant
    ON dbo.CLAIMS (report_id, claimant_id)
    WHERE status IN ('PENDING', 'APPROVED');

CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_one_release_per_claim
    ON dbo.ITEM_HANDOVERS (claim_id)
    WHERE handover_type = 'RELEASED';

CREATE INDEX IX_ITEM_REPORTS_public_search
    ON dbo.ITEM_REPORTS (report_type, review_status, item_status, category_id, incident_date);

CREATE INDEX IX_CLAIMS_claimant_status
    ON dbo.CLAIMS (claimant_id, status, created_at);

CREATE INDEX IX_ITEM_HANDOVERS_report_date
    ON dbo.ITEM_HANDOVERS (report_id, handover_date);

CREATE INDEX IX_ADMIN_LOGS_actor_date
    ON dbo.ADMIN_LOGS (actor_user_id, created_at);

GO

CREATE OR ALTER TRIGGER dbo.TR_CLAIMS_REQUIRE_APPROVED_FOUND_REPORT
ON dbo.CLAIMS
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN dbo.ITEM_REPORTS AS r ON r.report_id = i.report_id
        WHERE r.report_type <> 'FOUND'
           OR r.review_status <> 'APPROVED'
    )
    BEGIN
        THROW 51000, 'A claim must reference an approved FOUND report.', 1;
    END;
END;
GO

CREATE OR ALTER TRIGGER dbo.TR_ITEM_REPORTS_PRESERVE_CLAIM_ELIGIBILITY
ON dbo.ITEM_REPORTS
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN dbo.CLAIMS AS c ON c.report_id = i.report_id
        WHERE (i.report_type <> 'FOUND' OR i.review_status <> 'APPROVED')
          AND c.status IN ('PENDING', 'APPROVED')
    )
    BEGIN
        THROW 51003, 'Cancel active claims before changing a report from approved FOUND status.', 1;
    END;
END;
GO

CREATE OR ALTER TRIGGER dbo.TR_ITEM_HANDOVERS_VALIDATE_RELEASE
ON dbo.ITEM_HANDOVERS
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        LEFT JOIN dbo.CLAIMS AS c ON c.claim_id = i.claim_id
        LEFT JOIN dbo.ITEM_REPORTS AS r ON r.report_id = i.report_id
        WHERE i.handover_type = 'RELEASED'
          AND (
              c.claim_id IS NULL
              OR c.status <> 'APPROVED'
              OR c.report_id <> i.report_id
              OR r.report_id IS NULL
              OR r.report_type <> 'FOUND'
              OR r.item_status <> 'IN_OFFICE'
          )
    )
    OR EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN dbo.ITEM_REPORTS AS r ON r.report_id = i.report_id
        WHERE i.handover_type = 'RECEIVED'
          AND r.report_type <> 'FOUND'
    )
    BEGIN
        THROW 51001, 'A handover must match a FOUND report; releases require an approved claim and an item in the office.', 1;
    END;
END;
GO

CREATE OR ALTER TRIGGER dbo.TR_CLAIMS_PRESERVE_RELEASE_APPROVAL
ON dbo.CLAIMS
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN dbo.ITEM_HANDOVERS AS h
            ON h.claim_id = i.claim_id
           AND h.handover_type = 'RELEASED'
        WHERE i.status <> 'APPROVED'
           OR i.report_id <> h.report_id
    )
    BEGIN
        THROW 51002, 'A released claim must remain approved and linked to the same report.', 1;
    END;
END;
GO