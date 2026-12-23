-- TEST ONLY: targets the isolated campusfind_test database. Do not point at production or campusfind.
-- This is the current fresh schema only; it is not a legacy migration or repair script.

-- =====================================================
-- CampusFind Database Complete Setup Script
-- =====================================================
-- This script will:
-- 1. Create the campusfind_test database (if not exists)
-- 2. Create all tables
-- 3. Add foreign keys
-- 4. Add constraints and indexes
-- 5. Insert default roles and categories
-- =====================================================

-- Step 1: Create Database
IF DB_ID('campusfind_test') IS NULL
BEGIN
    CREATE DATABASE campusfind_test;
    PRINT 'Database "campusfind_test" created successfully.';
END
ELSE
BEGIN
    PRINT 'Database "campusfind_test" already exists.';
END;
GO

USE campusfind_test;
GO

PRINT 'Using database: campusfind_test';
GO

-- Step 2: Create Tables
PRINT 'Creating tables...';
GO

-- ROLES Table
IF OBJECT_ID('dbo.ROLES', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ROLES (
        role_id INT IDENTITY(1,1) NOT NULL,
        role_name VARCHAR(50) NOT NULL,
        description VARCHAR(255) NULL,
        CONSTRAINT PK_ROLES PRIMARY KEY (role_id)
    );
    PRINT 'Table ROLES created.';
END;

-- USERS Table
IF OBJECT_ID('dbo.USERS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.USERS (
        user_id INT IDENTITY(1,1) NOT NULL,
        public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_USERS_public_id DEFAULT (NEWID()),
        full_name VARCHAR(100) NOT NULL,
        email VARCHAR(254) NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        phone VARCHAR(20) NULL,
        user_type VARCHAR(20) NOT NULL,
        account_status VARCHAR(20) NOT NULL
            CONSTRAINT DF_USERS_account_status DEFAULT ('ACTIVE'),
        email_verified BIT NOT NULL
            CONSTRAINT DF_USERS_email_verified DEFAULT (0),
        phone_verified BIT NOT NULL
            CONSTRAINT DF_USERS_phone_verified DEFAULT (0),
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_USERS_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_USERS PRIMARY KEY (user_id)
    );
    PRINT 'Table USERS created.';
END;

-- USER_ROLES Table
IF OBJECT_ID('dbo.USER_ROLES', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.USER_ROLES (
        user_id INT NOT NULL,
        role_id INT NOT NULL,
        assigned_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_USER_ROLES_assigned_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_USER_ROLES PRIMARY KEY (user_id, role_id)
    );
    PRINT 'Table USER_ROLES created.';
END;

-- CATEGORIES Table
IF OBJECT_ID('dbo.CATEGORIES', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CATEGORIES (
        category_id INT IDENTITY(1,1) NOT NULL,
        category_name VARCHAR(50) NOT NULL,
        description VARCHAR(255) NULL,
        is_active BIT NOT NULL CONSTRAINT DF_CATEGORIES_is_active DEFAULT (1),
        CONSTRAINT PK_CATEGORIES PRIMARY KEY (category_id)
    );
    PRINT 'Table CATEGORIES created.';
END;

-- LOCATIONS Table
IF OBJECT_ID('dbo.LOCATIONS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.LOCATIONS (
        location_id INT IDENTITY(1,1) NOT NULL,
        campus_name VARCHAR(120) NOT NULL
            CONSTRAINT DF_LOCATIONS_campus_name DEFAULT ('Bahir Dar University - Polytechnic Campus'),
        location_category VARCHAR(60) NOT NULL
            CONSTRAINT DF_LOCATIONS_location_category DEFAULT ('OTHER'),
        building_name VARCHAR(100) NOT NULL,
        room_number VARCHAR(50) NULL,
        description VARCHAR(255) NULL,
        is_active BIT NOT NULL
            CONSTRAINT DF_LOCATIONS_is_active DEFAULT (1),
        latitude DECIMAL(9,6) NULL,
        longitude DECIMAL(9,6) NULL,
        coordinates_verified BIT NOT NULL CONSTRAINT DF_LOCATIONS_coordinates_verified DEFAULT (0),
        coordinate_source NVARCHAR(250) NULL,
        coordinates_verified_at DATETIME2(0) NULL,
        coordinates_verified_by_user_id INT NULL,
        is_draft BIT NOT NULL CONSTRAINT DF_LOCATIONS_is_draft DEFAULT (0),
        CONSTRAINT CK_LOCATIONS_coordinates_pair CHECK ((latitude IS NULL AND longitude IS NULL) OR (latitude IS NOT NULL AND longitude IS NOT NULL)),
        CONSTRAINT CK_LOCATIONS_latitude_range CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
        CONSTRAINT CK_LOCATIONS_longitude_range CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180),
        CONSTRAINT CK_LOCATIONS_verified_metadata CHECK (coordinates_verified = 0 OR (latitude IS NOT NULL AND longitude IS NOT NULL AND coordinate_source IS NOT NULL AND LEN(LTRIM(RTRIM(coordinate_source))) > 0 AND coordinates_verified_at IS NOT NULL AND coordinates_verified_by_user_id IS NOT NULL AND is_draft = 0)),
        CONSTRAINT CK_LOCATIONS_draft_not_active CHECK (is_draft = 0 OR is_active = 0),
        CONSTRAINT PK_LOCATIONS PRIMARY KEY (location_id)
    );
    PRINT 'Table LOCATIONS created.';
END;

-- ITEM_REPORTS Table
IF OBJECT_ID('dbo.ITEM_REPORTS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ITEM_REPORTS (
        report_id INT IDENTITY(1,1) NOT NULL,
        public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_ITEM_REPORTS_public_id DEFAULT (NEWID()),
        user_id INT NOT NULL,
        category_id INT NOT NULL,
        location_id INT NULL,
        location_detail VARCHAR(150) NULL,
        item_name VARCHAR(120) NOT NULL,
        description VARCHAR(1000) NOT NULL,
        report_type VARCHAR(10) NOT NULL,
        status VARCHAR(20) NOT NULL,
        review_status VARCHAR(20) NOT NULL CONSTRAINT DF_ITEM_REPORTS_review_status DEFAULT ('APPROVED'),
        custody_status VARCHAR(30) NULL,
        reviewed_by_user_id INT NULL,
        reviewed_at DATETIME2(0) NULL,
        review_note VARCHAR(500) NULL,
        incident_date DATE NOT NULL,
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_ITEM_REPORTS_created_at DEFAULT (SYSUTCDATETIME()),
        updated_at DATETIME2(0) NULL,
        CONSTRAINT PK_ITEM_REPORTS PRIMARY KEY (report_id)
    );
    PRINT 'Table ITEM_REPORTS created.';
END;

-- ITEM_IMAGES Table
IF OBJECT_ID('dbo.ITEM_IMAGES', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ITEM_IMAGES (
        image_id INT IDENTITY(1,1) NOT NULL,
        report_id INT NOT NULL,
        image_path VARCHAR(255) NOT NULL,
        uploaded_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_ITEM_IMAGES_uploaded_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_ITEM_IMAGES PRIMARY KEY (image_id)
    );
    PRINT 'Table ITEM_IMAGES created.';
END;

-- CLAIMS Table
IF OBJECT_ID('dbo.CLAIMS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CLAIMS (
        claim_id INT IDENTITY(1,1) NOT NULL,
        public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_CLAIMS_public_id DEFAULT (NEWID()),
        report_id INT NOT NULL,
        claimant_user_id INT NOT NULL,
        reviewed_by_user_id INT NULL,
        proof_description VARCHAR(1000) NOT NULL,
        proof_file_path VARCHAR(255) NULL,
        claim_status VARCHAR(40) NOT NULL
            CONSTRAINT DF_CLAIMS_claim_status DEFAULT ('PENDING'),
        assigned_officer_user_id INT NULL,
        assigned_at DATETIME2(0) NULL,
        verification_note VARCHAR(500) NULL,
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_CLAIMS_created_at DEFAULT (SYSUTCDATETIME()),
        reviewed_at DATETIME2(0) NULL,
        CONSTRAINT PK_CLAIMS PRIMARY KEY (claim_id)
    );
    PRINT 'Table CLAIMS created.';
END;

-- CLAIM_HISTORY Table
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
        created_at DATETIME2(0) NOT NULL CONSTRAINT DF_CLAIM_HISTORY_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CLAIM_HISTORY PRIMARY KEY (history_id)
    );
    PRINT 'Table CLAIM_HISTORY created.';
END;

-- CLAIM_EVIDENCE Table
IF OBJECT_ID('dbo.CLAIM_EVIDENCE', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CLAIM_EVIDENCE (
        evidence_id INT IDENTITY(1,1) NOT NULL,
        claim_id INT NOT NULL,
        file_path VARCHAR(500) NOT NULL,
        file_type VARCHAR(100) NOT NULL,
        uploaded_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_CLAIM_EVIDENCE_uploaded_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CLAIM_EVIDENCE PRIMARY KEY (evidence_id)
    );
    PRINT 'Table CLAIM_EVIDENCE created.';
END;

-- NOTIFICATIONS Table
IF OBJECT_ID('dbo.NOTIFICATIONS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.NOTIFICATIONS (
        notification_id INT IDENTITY(1,1) NOT NULL,
        user_id INT NOT NULL,
        report_id INT NULL,
        claim_id INT NULL,
        title VARCHAR(150) NOT NULL,
        message VARCHAR(500) NOT NULL,
        notification_type VARCHAR(50) NOT NULL,
        is_read BIT NOT NULL
            CONSTRAINT DF_NOTIFICATIONS_is_read DEFAULT (0),
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_NOTIFICATIONS_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_NOTIFICATIONS PRIMARY KEY (notification_id)
    );
    PRINT 'Table NOTIFICATIONS created.';
END;

-- ITEM_HANDOVERS Table
IF OBJECT_ID('dbo.ITEM_HANDOVERS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ITEM_HANDOVERS (
        handover_id INT IDENTITY(1,1) NOT NULL,
        public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_ITEM_HANDOVERS_public_id DEFAULT (NEWID()),
        report_id INT NOT NULL,
        claim_id INT NULL,
        officer_id INT NOT NULL,
        location_id INT NULL,
        handover_type VARCHAR(10) NOT NULL,
        giver_name VARCHAR(120) NOT NULL,
        recipient_name VARCHAR(120) NOT NULL,
        identity_verified BIT NOT NULL CONSTRAINT DF_ITEM_HANDOVERS_identity_verified DEFAULT (0),
        handover_date DATETIME2(0) NOT NULL
            CONSTRAINT DF_ITEM_HANDOVERS_handover_date DEFAULT (SYSUTCDATETIME()),
        notes VARCHAR(1000) NULL,
        CONSTRAINT PK_ITEM_HANDOVERS PRIMARY KEY (handover_id)
    );
    PRINT 'Table ITEM_HANDOVERS created.';
END;

-- ITEM_STATUS_HISTORY Table
IF OBJECT_ID('dbo.ITEM_STATUS_HISTORY', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ITEM_STATUS_HISTORY (
        history_id INT IDENTITY(1,1) NOT NULL,
        report_id INT NOT NULL,
        changed_by_user_id INT NOT NULL,
        old_status VARCHAR(20) NULL,
        new_status VARCHAR(20) NOT NULL,
        change_reason VARCHAR(500) NULL,
        changed_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_ITEM_STATUS_HISTORY_changed_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_ITEM_STATUS_HISTORY PRIMARY KEY (history_id)
    );
    PRINT 'Table ITEM_STATUS_HISTORY created.';
END;

-- ITEM_MATCHES Table
IF OBJECT_ID('dbo.ITEM_MATCHES', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ITEM_MATCHES (
        match_id INT IDENTITY(1,1) NOT NULL,
        lost_report_id INT NOT NULL,
        found_report_id INT NOT NULL,
        match_status VARCHAR(20) NOT NULL
            CONSTRAINT DF_ITEM_MATCHES_match_status DEFAULT ('SUGGESTED'),
        match_score DECIMAL(5,2) NULL,
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_ITEM_MATCHES_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_ITEM_MATCHES PRIMARY KEY (match_id)
    );
    PRINT 'Table ITEM_MATCHES created.';
END;

-- AUDIT_LOGS Table
IF OBJECT_ID('dbo.AUDIT_LOGS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.AUDIT_LOGS (
        log_id INT IDENTITY(1,1) NOT NULL,
        public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_AUDIT_LOGS_public_id DEFAULT (NEWID()),
        actor_user_id INT NOT NULL,
        action VARCHAR(50) NOT NULL,
        target_user_id INT NULL,
        report_id INT NULL,
        target_type VARCHAR(30) NULL,
        target_id VARCHAR(64) NULL,
        details VARCHAR(500) NULL,
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_AUDIT_LOGS_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_AUDIT_LOGS PRIMARY KEY (log_id)
    );
    PRINT 'Table AUDIT_LOGS created.';
END;

-- REVOKED_TOKENS Table (keeps logout revocations across app restarts)
IF OBJECT_ID('dbo.REVOKED_TOKENS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.REVOKED_TOKENS (
        token_key VARCHAR(64) NOT NULL,
        expires_at_epoch_seconds BIGINT NOT NULL,
        CONSTRAINT PK_REVOKED_TOKENS PRIMARY KEY (token_key)
    );
    PRINT 'Table REVOKED_TOKENS created.';
END;
GO

-- Step 3: Add Foreign Keys
PRINT 'Adding foreign keys...';
GO

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_USER_ROLES_USERS')
    ALTER TABLE dbo.USER_ROLES ADD CONSTRAINT FK_USER_ROLES_USERS FOREIGN KEY (user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_USER_ROLES_ROLES')
    ALTER TABLE dbo.USER_ROLES ADD CONSTRAINT FK_USER_ROLES_ROLES FOREIGN KEY (role_id) REFERENCES dbo.ROLES (role_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_REPORTS_USERS')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT FK_ITEM_REPORTS_USERS FOREIGN KEY (user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_REPORTS_CATEGORIES')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT FK_ITEM_REPORTS_CATEGORIES FOREIGN KEY (category_id) REFERENCES dbo.CATEGORIES (category_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_REPORTS_LOCATIONS')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT FK_ITEM_REPORTS_LOCATIONS FOREIGN KEY (location_id) REFERENCES dbo.LOCATIONS (location_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_LOCATIONS_COORDINATES_VERIFIED_BY_USERS')
    ALTER TABLE dbo.LOCATIONS ADD CONSTRAINT FK_LOCATIONS_COORDINATES_VERIFIED_BY_USERS FOREIGN KEY (coordinates_verified_by_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_REPORTS_REVIEWER')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT FK_ITEM_REPORTS_REVIEWER FOREIGN KEY (reviewed_by_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_IMAGES_REPORTS')
    ALTER TABLE dbo.ITEM_IMAGES ADD CONSTRAINT FK_ITEM_IMAGES_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIMS_REPORTS')
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT FK_CLAIMS_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIMS_CLAIMANT')
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT FK_CLAIMS_CLAIMANT FOREIGN KEY (claimant_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIMS_REVIEWER')
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT FK_CLAIMS_REVIEWER FOREIGN KEY (reviewed_by_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIMS_ASSIGNED_OFFICER')
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT FK_CLAIMS_ASSIGNED_OFFICER FOREIGN KEY (assigned_officer_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_HISTORY_CLAIM')
    ALTER TABLE dbo.CLAIM_HISTORY ADD CONSTRAINT FK_CLAIM_HISTORY_CLAIM FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_HISTORY_ACTOR')
    ALTER TABLE dbo.CLAIM_HISTORY ADD CONSTRAINT FK_CLAIM_HISTORY_ACTOR FOREIGN KEY (actor_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_HISTORY_ASSIGNED_OFFICER')
    ALTER TABLE dbo.CLAIM_HISTORY ADD CONSTRAINT FK_CLAIM_HISTORY_ASSIGNED_OFFICER FOREIGN KEY (assigned_officer_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_CLAIM_EVIDENCE_CLAIMS')
    ALTER TABLE dbo.CLAIM_EVIDENCE ADD CONSTRAINT FK_CLAIM_EVIDENCE_CLAIMS FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_NOTIFICATIONS_USERS')
    ALTER TABLE dbo.NOTIFICATIONS ADD CONSTRAINT FK_NOTIFICATIONS_USERS FOREIGN KEY (user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_NOTIFICATIONS_ITEM_REPORTS')
    ALTER TABLE dbo.NOTIFICATIONS ADD CONSTRAINT FK_NOTIFICATIONS_ITEM_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_NOTIFICATIONS_CLAIMS')
    ALTER TABLE dbo.NOTIFICATIONS ADD CONSTRAINT FK_NOTIFICATIONS_CLAIMS FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_HANDOVERS_REPORTS')
    ALTER TABLE dbo.ITEM_HANDOVERS ADD CONSTRAINT FK_ITEM_HANDOVERS_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_HANDOVERS_CLAIMS')
    ALTER TABLE dbo.ITEM_HANDOVERS ADD CONSTRAINT FK_ITEM_HANDOVERS_CLAIMS FOREIGN KEY (claim_id) REFERENCES dbo.CLAIMS (claim_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_HANDOVERS_OFFICERS')
    ALTER TABLE dbo.ITEM_HANDOVERS ADD CONSTRAINT FK_ITEM_HANDOVERS_OFFICERS FOREIGN KEY (officer_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_HANDOVERS_LOCATIONS')
    ALTER TABLE dbo.ITEM_HANDOVERS ADD CONSTRAINT FK_ITEM_HANDOVERS_LOCATIONS FOREIGN KEY (location_id) REFERENCES dbo.LOCATIONS (location_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_STATUS_HISTORY_REPORTS')
    ALTER TABLE dbo.ITEM_STATUS_HISTORY ADD CONSTRAINT FK_ITEM_STATUS_HISTORY_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_STATUS_HISTORY_USERS')
    ALTER TABLE dbo.ITEM_STATUS_HISTORY ADD CONSTRAINT FK_ITEM_STATUS_HISTORY_USERS FOREIGN KEY (changed_by_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_MATCHES_LOST_REPORT')
    ALTER TABLE dbo.ITEM_MATCHES ADD CONSTRAINT FK_ITEM_MATCHES_LOST_REPORT FOREIGN KEY (lost_report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ITEM_MATCHES_FOUND_REPORT')
    ALTER TABLE dbo.ITEM_MATCHES ADD CONSTRAINT FK_ITEM_MATCHES_FOUND_REPORT FOREIGN KEY (found_report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_AUDIT_LOGS_ACTOR')
    ALTER TABLE dbo.AUDIT_LOGS ADD CONSTRAINT FK_AUDIT_LOGS_ACTOR FOREIGN KEY (actor_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_AUDIT_LOGS_TARGET')
    ALTER TABLE dbo.AUDIT_LOGS ADD CONSTRAINT FK_AUDIT_LOGS_TARGET FOREIGN KEY (target_user_id) REFERENCES dbo.USERS (user_id);

IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_AUDIT_LOGS_REPORTS')
    ALTER TABLE dbo.AUDIT_LOGS ADD CONSTRAINT FK_AUDIT_LOGS_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id);

PRINT 'Foreign keys added.';
GO

-- Step 4: Add Constraints and Indexes
PRINT 'Adding constraints and indexes...';
GO

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_USERS_USER_TYPE')
    ALTER TABLE dbo.USERS ADD CONSTRAINT CK_USERS_USER_TYPE CHECK (user_type IN ('STUDENT', 'STAFF', 'GUEST', 'EXTERNAL'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_USERS_ACCOUNT_STATUS')
    ALTER TABLE dbo.USERS ADD CONSTRAINT CK_USERS_ACCOUNT_STATUS CHECK (account_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ITEM_REPORTS_TYPE')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT CK_ITEM_REPORTS_TYPE CHECK (report_type IN ('LOST', 'FOUND'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ITEM_REPORTS_STATUS')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT CK_ITEM_REPORTS_STATUS CHECK (status IN ('LOST', 'FOUND', 'IN_OFFICE', 'CLAIMED', 'RETURNED', 'CLOSED'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ITEM_REPORTS_REVIEW_STATUS')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT CK_ITEM_REPORTS_REVIEW_STATUS CHECK (review_status IN ('PENDING_REVIEW', 'APPROVED', 'REJECTED'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ITEM_REPORTS_CUSTODY_STATUS')
    ALTER TABLE dbo.ITEM_REPORTS ADD CONSTRAINT CK_ITEM_REPORTS_CUSTODY_STATUS CHECK (custody_status IS NULL OR custody_status IN ('WITH_FINDER', 'RECEIVED_IN_OFFICE', 'RELEASED'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_CLAIMS_STATUS')
    ALTER TABLE dbo.CLAIMS ADD CONSTRAINT CK_CLAIMS_STATUS CHECK (claim_status IN ('PENDING', 'ASSIGNED', 'UNDER_REVIEW', 'ADDITIONAL_INFORMATION_REQUIRED', 'APPROVED', 'REJECTED', 'CANCELLED'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ITEM_MATCHES_STATUS')
    ALTER TABLE dbo.ITEM_MATCHES ADD CONSTRAINT CK_ITEM_MATCHES_STATUS CHECK (match_status IN ('SUGGESTED', 'CONFIRMED', 'DISMISSED'));

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ITEM_MATCHES_DISTINCT_REPORTS')
    ALTER TABLE dbo.ITEM_MATCHES ADD CONSTRAINT CK_ITEM_MATCHES_DISTINCT_REPORTS CHECK (lost_report_id <> found_report_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ROLES_role_name')
    CREATE UNIQUE INDEX UX_ROLES_role_name ON dbo.ROLES (role_name);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_USERS_email')
    CREATE UNIQUE INDEX UX_USERS_email ON dbo.USERS (email);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_USERS_public_id')
    CREATE UNIQUE INDEX UX_USERS_public_id ON dbo.USERS (public_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_REPORTS_public_id')
    CREATE UNIQUE INDEX UX_ITEM_REPORTS_public_id ON dbo.ITEM_REPORTS (public_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_public_id')
    CREATE UNIQUE INDEX UX_CLAIMS_public_id ON dbo.CLAIMS (public_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_HANDOVERS_public_id')
    CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_public_id ON dbo.ITEM_HANDOVERS (public_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_AUDIT_LOGS_public_id')
    CREATE UNIQUE INDEX UX_AUDIT_LOGS_public_id ON dbo.AUDIT_LOGS (public_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CATEGORIES_category_name')
    CREATE UNIQUE INDEX UX_CATEGORIES_category_name ON dbo.CATEGORIES (category_name);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_HANDOVERS_claim_id')
    CREATE UNIQUE INDEX UX_ITEM_HANDOVERS_claim_id ON dbo.ITEM_HANDOVERS (claim_id) WHERE claim_id IS NOT NULL;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_approved_per_report')
    CREATE UNIQUE INDEX UX_CLAIMS_one_approved_per_report ON dbo.CLAIMS (report_id) WHERE claim_status = 'APPROVED';

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_CLAIMS_one_pending_per_claimant')
    CREATE UNIQUE INDEX UX_CLAIMS_one_pending_per_claimant ON dbo.CLAIMS (report_id, claimant_user_id) WHERE claim_status = 'PENDING';

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_MATCHES_pair')
    CREATE UNIQUE INDEX UX_ITEM_MATCHES_pair ON dbo.ITEM_MATCHES (lost_report_id, found_report_id);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ITEM_REPORTS_search')
    CREATE INDEX IX_ITEM_REPORTS_search ON dbo.ITEM_REPORTS (report_type, status, category_id, incident_date);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_claimant_status')
    CREATE INDEX IX_CLAIMS_claimant_status ON dbo.CLAIMS (claimant_user_id, claim_status, created_at);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIMS_assignment_status')
    CREATE INDEX IX_CLAIMS_assignment_status ON dbo.CLAIMS (assigned_officer_user_id, claim_status, created_at);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CLAIM_HISTORY_claim_date')
    CREATE INDEX IX_CLAIM_HISTORY_claim_date ON dbo.CLAIM_HISTORY (claim_id, created_at);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_NOTIFICATIONS_user_read')
    CREATE INDEX IX_NOTIFICATIONS_user_read ON dbo.NOTIFICATIONS (user_id, is_read, created_at);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_ITEM_STATUS_HISTORY_report_date')
    CREATE INDEX IX_ITEM_STATUS_HISTORY_report_date ON dbo.ITEM_STATUS_HISTORY (report_id, changed_at);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_AUDIT_LOGS_actor_date')
    CREATE INDEX IX_AUDIT_LOGS_actor_date ON dbo.AUDIT_LOGS (actor_user_id, created_at);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_REVOKED_TOKENS_expires'
    AND object_id = OBJECT_ID('dbo.REVOKED_TOKENS'))
    CREATE INDEX IX_REVOKED_TOKENS_expires ON dbo.REVOKED_TOKENS (expires_at_epoch_seconds);

PRINT 'Constraints and indexes added.';
GO

-- Step 5: Create Triggers
PRINT 'Creating triggers...';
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

PRINT 'Triggers created.';
GO

-- Step 6: Insert Default Data
PRINT 'Inserting default roles...';
GO

INSERT INTO dbo.ROLES (role_name, description)
SELECT seed.role_name, seed.description
FROM (VALUES
    ('USER', 'Registered campus user'),
    ('OFFICER', 'Authorized Lost and Found Office officer'),
    ('ADMIN', 'System administrator')
) AS seed(role_name, description)
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.ROLES AS existing
    WHERE existing.role_name = seed.role_name
);
GO

PRINT 'Inserting default categories...';
GO

INSERT INTO dbo.CATEGORIES (category_name, description)
SELECT seed.category_name, seed.description
FROM (VALUES
    ('Electronics', 'Phones, computers, chargers, and other electronic devices'),
    ('Documents', 'Identification cards, books, papers, and certificates'),
    ('Bags', 'Backpacks, purses, wallets, and luggage'),
    ('Keys', 'Keys and key rings'),
    ('Clothing', 'Clothing, shoes, and accessories'),
    ('Other', 'Items that do not fit another category')
) AS seed(category_name, description)
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.CATEGORIES AS existing
    WHERE existing.category_name = seed.category_name
);
GO

PRINT '';
PRINT '=====================================================';
PRINT 'CampusFind Database Setup Completed Successfully!';
PRINT '=====================================================';
PRINT 'Database: campusfind_test';
PRINT 'Tables created: 15';
PRINT 'Triggers created: 3';
PRINT 'Default roles: 3 (USER, OFFICER, ADMIN)';
PRINT 'Default categories: 6';
PRINT '=====================================================';
GO

