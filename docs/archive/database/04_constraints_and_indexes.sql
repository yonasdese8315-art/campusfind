USE campusfind;
GO

ALTER TABLE dbo.USERS
    ADD CONSTRAINT CK_USERS_USER_TYPE
    CHECK (user_type IN ('STUDENT', 'STAFF', 'GUEST', 'EXTERNAL'));

ALTER TABLE dbo.USERS
    ADD CONSTRAINT CK_USERS_ACCOUNT_STATUS
    CHECK (account_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_TYPE
    CHECK (report_type IN ('LOST', 'FOUND'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_STATUS
    CHECK (status IN ('LOST', 'FOUND', 'IN_OFFICE', 'CLAIMED', 'RETURNED', 'CLOSED'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_REVIEW_STATUS
    CHECK (review_status IN ('PENDING_REVIEW', 'APPROVED', 'REJECTED'));

ALTER TABLE dbo.ITEM_REPORTS
    ADD CONSTRAINT CK_ITEM_REPORTS_CUSTODY_STATUS
    CHECK (custody_status IS NULL OR custody_status IN ('WITH_FINDER', 'RECEIVED_IN_OFFICE', 'RELEASED'));

ALTER TABLE dbo.CLAIMS
    ADD CONSTRAINT CK_CLAIMS_STATUS
    CHECK (claim_status IN ('PENDING', 'ASSIGNED', 'UNDER_REVIEW', 'ADDITIONAL_INFORMATION_REQUIRED', 'APPROVED', 'REJECTED', 'CANCELLED'));

ALTER TABLE dbo.ITEM_MATCHES
    ADD CONSTRAINT CK_ITEM_MATCHES_STATUS
    CHECK (match_status IN ('SUGGESTED', 'CONFIRMED', 'DISMISSED'));

ALTER TABLE dbo.ITEM_MATCHES
    ADD CONSTRAINT CK_ITEM_MATCHES_DISTINCT_REPORTS
    CHECK (lost_report_id <> found_report_id);

CREATE UNIQUE INDEX UX_ROLES_role_name
    ON dbo.ROLES (role_name);

CREATE UNIQUE INDEX UX_USERS_email
    ON dbo.USERS (email);

CREATE UNIQUE INDEX UX_USERS_public_id ON dbo.USERS (public_id);
CREATE UNIQUE INDEX UX_ITEM_REPORTS_public_id ON dbo.ITEM_REPORTS (public_id);
CREATE UNIQUE INDEX UX_CLAIMS_public_id ON dbo.CLAIMS (public_id);
CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_public_id ON dbo.ITEM_HANDOVERS (public_id);
CREATE UNIQUE INDEX UX_AUDIT_LOGS_public_id ON dbo.AUDIT_LOGS (public_id);

CREATE UNIQUE INDEX UX_CATEGORIES_category_name
    ON dbo.CATEGORIES (category_name);

CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_claim_id
    ON dbo.ITEM_HANDOVERS (claim_id)
    WHERE claim_id IS NOT NULL;

CREATE UNIQUE INDEX UX_CLAIMS_one_approved_per_report
    ON dbo.CLAIMS (report_id)
    WHERE claim_status = 'APPROVED';

CREATE UNIQUE INDEX UX_CLAIMS_one_pending_per_claimant
    ON dbo.CLAIMS (report_id, claimant_user_id)
    WHERE claim_status = 'PENDING';

CREATE UNIQUE INDEX UX_ITEM_MATCHES_pair
    ON dbo.ITEM_MATCHES (lost_report_id, found_report_id);

CREATE INDEX IX_ITEM_REPORTS_search
    ON dbo.ITEM_REPORTS (report_type, status, category_id, incident_date);

CREATE INDEX IX_CLAIMS_claimant_status
    ON dbo.CLAIMS (claimant_user_id, claim_status, created_at);

CREATE INDEX IX_CLAIMS_assignment_status
    ON dbo.CLAIMS (assigned_officer_user_id, claim_status, created_at);

CREATE INDEX IX_CLAIM_HISTORY_claim_date
    ON dbo.CLAIM_HISTORY (claim_id, created_at);

CREATE INDEX IX_NOTIFICATIONS_user_read
    ON dbo.NOTIFICATIONS (user_id, is_read, created_at);

CREATE INDEX IX_ITEM_STATUS_HISTORY_report_date
    ON dbo.ITEM_STATUS_HISTORY (report_id, changed_at);

CREATE INDEX IX_AUDIT_LOGS_actor_date
    ON dbo.AUDIT_LOGS (actor_user_id, created_at);
GO

CREATE OR ALTER TRIGGER dbo.TR_CLAIMS_REQUIRE_FOUND_REPORT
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
    )
    BEGIN
        THROW 51000, 'A claim must reference a FOUND item report.', 1;
    END;
END;
GO

CREATE OR ALTER TRIGGER dbo.TR_ITEM_HANDOVERS_REQUIRE_APPROVED_CLAIM
ON dbo.ITEM_HANDOVERS
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN dbo.CLAIMS AS c ON c.claim_id = i.claim_id
        WHERE c.claim_status <> 'APPROVED'
    )
    BEGIN
        THROW 51001, 'Only an approved claim can result in an item handover.', 1;
    END;
END;
GO

CREATE OR ALTER TRIGGER dbo.TR_CLAIMS_PRESERVE_HANDOVER_APPROVAL
ON dbo.CLAIMS
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF EXISTS (
        SELECT 1
        FROM inserted AS i
        INNER JOIN dbo.ITEM_HANDOVERS AS h ON h.claim_id = i.claim_id
        WHERE i.claim_status <> 'APPROVED'
    )
    BEGIN
        THROW 51002, 'A claim with a recorded handover must remain APPROVED.', 1;
    END;
END;
GO
