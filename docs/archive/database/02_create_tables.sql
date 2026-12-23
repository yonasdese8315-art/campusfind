USE campusfind;
GO

CREATE TABLE dbo.ROLES (
    role_id INT IDENTITY(1,1) NOT NULL,
    role_name VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    CONSTRAINT PK_ROLES PRIMARY KEY (role_id)
);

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

CREATE TABLE dbo.USER_ROLES (
    user_id INT NOT NULL,
    role_id INT NOT NULL,
    assigned_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_USER_ROLES_assigned_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT PK_USER_ROLES PRIMARY KEY (user_id, role_id)
);

CREATE TABLE dbo.CATEGORIES (
    category_id INT IDENTITY(1,1) NOT NULL,
    category_name VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    is_active BIT NOT NULL CONSTRAINT DF_CATEGORIES_is_active DEFAULT (1),
    CONSTRAINT PK_CATEGORIES PRIMARY KEY (category_id)
);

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

CREATE TABLE dbo.ITEM_IMAGES (
    image_id INT IDENTITY(1,1) NOT NULL,
    report_id INT NOT NULL,
    image_path VARCHAR(255) NOT NULL,
    uploaded_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_ITEM_IMAGES_uploaded_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT PK_ITEM_IMAGES PRIMARY KEY (image_id)
);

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

CREATE TABLE dbo.CLAIM_EVIDENCE (
    evidence_id INT IDENTITY(1,1) NOT NULL,
    claim_id INT NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_type VARCHAR(100) NOT NULL,
    uploaded_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_CLAIM_EVIDENCE_uploaded_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT PK_CLAIM_EVIDENCE PRIMARY KEY (evidence_id)
);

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

CREATE TABLE dbo.ITEM_HANDOVERS (
    handover_id INT IDENTITY(1,1) NOT NULL,
    public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_ITEM_HANDOVERS_public_id DEFAULT (NEWID()),
    claim_id INT NOT NULL,
    officer_user_id INT NOT NULL,
    location_id INT NULL,
    handover_date DATETIME2(0) NOT NULL
        CONSTRAINT DF_ITEM_HANDOVERS_handover_date DEFAULT (SYSUTCDATETIME()),
    handover_note VARCHAR(500) NULL,
    CONSTRAINT PK_ITEM_HANDOVERS PRIMARY KEY (handover_id)
);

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
