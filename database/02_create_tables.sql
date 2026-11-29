CREATE TABLE dbo.ROLES (
    role_id INT IDENTITY(1,1) NOT NULL,
    role_name VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    CONSTRAINT PK_ROLES PRIMARY KEY (role_id)
);

CREATE TABLE dbo.USERS (
    user_id INT IDENTITY(1,1) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(20) NULL,
    affiliation VARCHAR(20) NULL,
    account_status VARCHAR(10) NOT NULL
        CONSTRAINT DF_USERS_account_status DEFAULT ('ACTIVE'),
    created_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_USERS_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NULL,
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
    CONSTRAINT PK_CATEGORIES PRIMARY KEY (category_id)
);

CREATE TABLE dbo.ITEM_REPORTS (
    report_id INT IDENTITY(1,1) NOT NULL,
    reference_code VARCHAR(20) NULL,
    created_by_user_id INT NULL,
    found_by_user_id INT NULL,
    category_id INT NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    general_description VARCHAR(500) NOT NULL,
    private_details VARCHAR(500) NULL,
    location VARCHAR(200) NOT NULL,
    incident_date DATETIME2(0) NOT NULL,
    photo_path VARCHAR(255) NULL,
    report_type VARCHAR(10) NOT NULL,
    review_status VARCHAR(20) NOT NULL
        CONSTRAINT DF_ITEM_REPORTS_review_status DEFAULT ('PENDING_REVIEW'),
    item_status VARCHAR(20) NULL,
    finder_contact VARCHAR(100) NULL,
    is_anonymous BIT NOT NULL
        CONSTRAINT DF_ITEM_REPORTS_is_anonymous DEFAULT (0),
    created_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_ITEM_REPORTS_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NULL,
    CONSTRAINT PK_ITEM_REPORTS PRIMARY KEY (report_id)
);

CREATE TABLE dbo.CLAIMS (
    claim_id INT IDENTITY(1,1) NOT NULL,
    report_id INT NOT NULL,
    claimant_id INT NOT NULL,
    verification_answer VARCHAR(500) NOT NULL,
    proof_file_path VARCHAR(255) NULL,
    status VARCHAR(10) NOT NULL
        CONSTRAINT DF_CLAIMS_status DEFAULT ('PENDING'),
    reviewed_by_user_id INT NULL,
    review_note VARCHAR(500) NULL,
    created_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_CLAIMS_created_at DEFAULT (SYSUTCDATETIME()),
    reviewed_at DATETIME2(0) NULL,
    CONSTRAINT PK_CLAIMS PRIMARY KEY (claim_id)
);

CREATE TABLE dbo.ITEM_HANDOVERS (
    handover_id INT IDENTITY(1,1) NOT NULL,
    report_id INT NOT NULL,
    claim_id INT NULL,
    officer_id INT NOT NULL,
    handover_type VARCHAR(10) NOT NULL,
    giver_name VARCHAR(100) NOT NULL,
    recipient_name VARCHAR(100) NOT NULL,
    identity_verified BIT NOT NULL
        CONSTRAINT DF_ITEM_HANDOVERS_identity_verified DEFAULT (0),
    handover_date DATETIME2(0) NOT NULL
        CONSTRAINT DF_ITEM_HANDOVERS_handover_date DEFAULT (SYSUTCDATETIME()),
    notes VARCHAR(255) NULL,
    CONSTRAINT PK_ITEM_HANDOVERS PRIMARY KEY (handover_id)
);

CREATE TABLE dbo.ADMIN_LOGS (
    log_id INT IDENTITY(1,1) NOT NULL,
    actor_user_id INT NOT NULL,
    target_user_id INT NULL,
    report_id INT NULL,
    action VARCHAR(50) NOT NULL,
    details VARCHAR(500) NULL,
    created_at DATETIME2(0) NOT NULL
        CONSTRAINT DF_ADMIN_LOGS_created_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT PK_ADMIN_LOGS PRIMARY KEY (log_id)
);