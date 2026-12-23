USE campusfind;
GO

/* ============================================================================
   1. Create or rename columns on dbo.USERS
   ============================================================================ */
IF OBJECT_ID('dbo.USERS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.USERS (
        user_id INT IDENTITY(1,1) NOT NULL,
        full_name VARCHAR(100) NOT NULL,
        email VARCHAR(254) NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        phone VARCHAR(20) NULL,
        user_type VARCHAR(20) NOT NULL
            CONSTRAINT DF_USERS_user_type DEFAULT ('STUDENT'),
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
END;
ELSE
BEGIN
    IF COL_LENGTH('dbo.USERS', 'user_id') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.USERS', 'UserId') IS NOT NULL
            EXEC sp_rename 'dbo.USERS.UserId', 'user_id', 'COLUMN';
        ELSE IF COL_LENGTH('dbo.USERS', 'id') IS NOT NULL
            EXEC sp_rename 'dbo.USERS.id', 'user_id', 'COLUMN';
        ELSE
            THROW 51004, 'dbo.USERS has no recognized user identifier column. Inspect its columns before migrating.', 1;
    END;

    IF COL_LENGTH('dbo.USERS', 'full_name') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.USERS', 'FullName') IS NOT NULL
            EXEC sp_rename 'dbo.USERS.FullName', 'full_name', 'COLUMN';
        ELSE
            THROW 51005, 'dbo.USERS has no full name column.', 1;
    END;

    IF COL_LENGTH('dbo.USERS', 'password_hash') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.USERS', 'PasswordHash') IS NOT NULL
            EXEC sp_rename 'dbo.USERS.PasswordHash', 'password_hash', 'COLUMN';
        ELSE
            THROW 51006, 'dbo.USERS has no password hash column.', 1;
    END;

    IF COL_LENGTH('dbo.USERS', 'created_at') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.USERS', 'CreatedAt') IS NOT NULL
            EXEC sp_rename 'dbo.USERS.CreatedAt', 'created_at', 'COLUMN';
        ELSE
            ALTER TABLE dbo.USERS
                ADD created_at DATETIME2(0) NOT NULL
                    CONSTRAINT DF_USERS_created_at DEFAULT (SYSUTCDATETIME());
    END;

    IF COL_LENGTH('dbo.USERS', 'user_type') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.USERS', 'affiliation') IS NOT NULL
            EXEC sp_rename 'dbo.USERS.affiliation', 'user_type', 'COLUMN';
        ELSE
            ALTER TABLE dbo.USERS ADD user_type VARCHAR(20) NULL;
    END;

    IF COL_LENGTH('dbo.USERS', 'account_status') IS NULL
        ALTER TABLE dbo.USERS ADD account_status VARCHAR(20) NULL;

    IF COL_LENGTH('dbo.USERS', 'email_verified') IS NULL
        ALTER TABLE dbo.USERS
            ADD email_verified BIT NOT NULL
                CONSTRAINT DF_USERS_email_verified DEFAULT (0);

    IF COL_LENGTH('dbo.USERS', 'phone_verified') IS NULL
        ALTER TABLE dbo.USERS
            ADD phone_verified BIT NOT NULL
                CONSTRAINT DF_USERS_phone_verified DEFAULT (0);
END;
GO

/* ============================================================================
   2. Normalize data and apply constraints/indexes on dbo.USERS (new batch)
   ============================================================================ */
IF OBJECT_ID('dbo.USERS', 'U') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.CK_USERS_AFFILIATION', 'C') IS NOT NULL
        ALTER TABLE dbo.USERS DROP CONSTRAINT CK_USERS_AFFILIATION;

    IF OBJECT_ID('dbo.CK_USERS_USER_TYPE', 'C') IS NOT NULL
        ALTER TABLE dbo.USERS DROP CONSTRAINT CK_USERS_USER_TYPE;

    IF OBJECT_ID('dbo.CK_USERS_ACCOUNT_STATUS', 'C') IS NOT NULL
        ALTER TABLE dbo.USERS DROP CONSTRAINT CK_USERS_ACCOUNT_STATUS;

    EXEC sys.sp_executesql N'
        UPDATE dbo.USERS
        SET user_type = UPPER(LTRIM(RTRIM(user_type)))
        WHERE user_type IS NOT NULL;

        UPDATE dbo.USERS
        SET user_type = ''STUDENT''
        WHERE user_type IS NULL
           OR user_type NOT IN (''STUDENT'', ''STAFF'', ''GUEST'', ''EXTERNAL'');';

    EXEC sys.sp_executesql
        N'ALTER TABLE dbo.USERS ALTER COLUMN user_type VARCHAR(20) NOT NULL;';

    IF NOT EXISTS (
        SELECT 1 FROM sys.default_constraints
        WHERE parent_object_id = OBJECT_ID('dbo.USERS')
          AND parent_column_id = COLUMNPROPERTY(OBJECT_ID('dbo.USERS'), 'user_type', 'ColumnId')
    )
        EXEC sys.sp_executesql
            N'ALTER TABLE dbo.USERS ADD CONSTRAINT DF_USERS_user_type DEFAULT (''STUDENT'') FOR user_type;';

    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.USERS
            ADD CONSTRAINT CK_USERS_USER_TYPE
            CHECK (user_type IN (''STUDENT'', ''STAFF'', ''GUEST'', ''EXTERNAL''));';

    IF COL_LENGTH('dbo.USERS', 'IsActive') IS NOT NULL
    BEGIN
        EXEC sys.sp_executesql N'
            UPDATE dbo.USERS
            SET account_status = CASE WHEN IsActive = 1 THEN ''ACTIVE'' ELSE ''INACTIVE'' END
            WHERE account_status IS NULL;';

        IF NOT EXISTS (
            SELECT 1 FROM sys.default_constraints
            WHERE parent_object_id = OBJECT_ID('dbo.USERS')
              AND parent_column_id = COLUMNPROPERTY(OBJECT_ID('dbo.USERS'), 'IsActive', 'ColumnId')
        )
            EXEC sys.sp_executesql
                N'ALTER TABLE dbo.USERS ADD CONSTRAINT DF_USERS_IsActive DEFAULT (1) FOR IsActive;';
    END;

    EXEC sys.sp_executesql N'
        UPDATE dbo.USERS
        SET account_status = CASE
            WHEN account_status IS NULL THEN ''ACTIVE''
            WHEN UPPER(LTRIM(RTRIM(account_status))) = ''DISABLED'' THEN ''INACTIVE''
            WHEN UPPER(LTRIM(RTRIM(account_status))) IN (''ACTIVE'', ''INACTIVE'', ''SUSPENDED'')
                THEN UPPER(LTRIM(RTRIM(account_status)))
            ELSE ''ACTIVE''
        END;';

    EXEC sys.sp_executesql
        N'ALTER TABLE dbo.USERS ALTER COLUMN account_status VARCHAR(20) NOT NULL;';

    IF NOT EXISTS (
        SELECT 1 FROM sys.default_constraints
        WHERE parent_object_id = OBJECT_ID('dbo.USERS')
          AND parent_column_id = COLUMNPROPERTY(OBJECT_ID('dbo.USERS'), 'account_status', 'ColumnId')
    )
        EXEC sys.sp_executesql
            N'ALTER TABLE dbo.USERS ADD CONSTRAINT DF_USERS_account_status DEFAULT (''ACTIVE'') FOR account_status;';

    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.USERS
            ADD CONSTRAINT CK_USERS_ACCOUNT_STATUS
            CHECK (account_status IN (''ACTIVE'', ''INACTIVE'', ''SUSPENDED''));';

    IF EXISTS (
        SELECT 1
        FROM sys.columns
        WHERE object_id = OBJECT_ID('dbo.USERS')
          AND name = 'StudentId'
          AND is_nullable = 0
    )
    BEGIN
        DECLARE @studentIdType NVARCHAR(100);
        DECLARE @studentIdLength INT;
        DECLARE @studentIdSql NVARCHAR(300);

        SELECT
            @studentIdType = t.name,
            @studentIdLength = c.max_length
        FROM sys.columns AS c
        INNER JOIN sys.types AS t ON t.user_type_id = c.user_type_id
        WHERE c.object_id = OBJECT_ID('dbo.USERS')
          AND c.name = 'StudentId';

        IF @studentIdType IN ('nvarchar', 'nchar')
            SET @studentIdType += '(' + CASE WHEN @studentIdLength = -1
                THEN 'MAX' ELSE CONVERT(VARCHAR(10), @studentIdLength / 2) END + ')';
        ELSE IF @studentIdType IN ('varchar', 'char', 'varbinary', 'binary')
            SET @studentIdType += '(' + CASE WHEN @studentIdLength = -1
                THEN 'MAX' ELSE CONVERT(VARCHAR(10), @studentIdLength) END + ')';

        SET @studentIdSql = N'ALTER TABLE dbo.USERS ALTER COLUMN StudentId ' + @studentIdType + N' NULL;';
        EXEC sys.sp_executesql @studentIdSql;
    END;

    IF NOT EXISTS (
        SELECT 1
        FROM sys.key_constraints
        WHERE parent_object_id = OBJECT_ID('dbo.USERS')
          AND type = 'PK'
    )
        EXEC sys.sp_executesql N'ALTER TABLE dbo.USERS ADD CONSTRAINT PK_USERS PRIMARY KEY (user_id);';

    IF NOT EXISTS (
        SELECT 1
        FROM sys.indexes
        WHERE object_id = OBJECT_ID('dbo.USERS')
          AND name = 'UX_USERS_email'
    )
    BEGIN
        IF EXISTS (
            SELECT email
            FROM dbo.USERS
            GROUP BY email
            HAVING COUNT(*) > 1
        )
            THROW 51007, 'Duplicate emails prevent creating the required unique email index. Resolve duplicates before retrying.', 1;

        EXEC sys.sp_executesql N'CREATE UNIQUE INDEX UX_USERS_email ON dbo.USERS (email);';
    END;
END;
GO

/* ============================================================================
   3. Reconcile dbo.ROLES and dbo.USER_ROLES
   ============================================================================ */
IF OBJECT_ID('dbo.ROLES', 'U') IS NOT NULL
BEGIN
    IF COL_LENGTH('dbo.ROLES', 'role_id') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.ROLES', 'RoleId') IS NOT NULL
            EXEC sp_rename 'dbo.ROLES.RoleId', 'role_id', 'COLUMN';
        ELSE IF COL_LENGTH('dbo.ROLES', 'id') IS NOT NULL
            EXEC sp_rename 'dbo.ROLES.id', 'role_id', 'COLUMN';
        ELSE
            THROW 51008, 'dbo.ROLES has no recognized role identifier column.', 1;
    END;

    IF COL_LENGTH('dbo.ROLES', 'role_name') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.ROLES', 'RoleName') IS NOT NULL
            EXEC sp_rename 'dbo.ROLES.RoleName', 'role_name', 'COLUMN';
        ELSE IF COL_LENGTH('dbo.ROLES', 'name') IS NOT NULL
            EXEC sp_rename 'dbo.ROLES.name', 'role_name', 'COLUMN';
        ELSE
            THROW 51009, 'dbo.ROLES has no recognized role name column.', 1;
    END;

    IF COL_LENGTH('dbo.ROLES', 'description') IS NULL
    BEGIN
        IF COL_LENGTH('dbo.ROLES', 'RoleDescription') IS NOT NULL
            EXEC sp_rename 'dbo.ROLES.RoleDescription', 'description', 'COLUMN';
        ELSE
            ALTER TABLE dbo.ROLES ADD description VARCHAR(255) NULL;
    END;
END;
GO

IF OBJECT_ID('dbo.ROLES', 'U') IS NOT NULL
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM sys.key_constraints
        WHERE parent_object_id = OBJECT_ID('dbo.ROLES')
          AND type = 'PK'
    )
        EXEC sys.sp_executesql N'ALTER TABLE dbo.ROLES ADD CONSTRAINT PK_ROLES PRIMARY KEY (role_id);';

    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE object_id = OBJECT_ID('dbo.ROLES')
          AND name = 'UX_ROLES_role_name'
    )
        EXEC sys.sp_executesql N'CREATE UNIQUE INDEX UX_ROLES_role_name ON dbo.ROLES (role_name);';
END;
GO

IF OBJECT_ID('dbo.USER_ROLES', 'U') IS NULL
   AND OBJECT_ID('dbo.UserRoles', 'U') IS NOT NULL
    EXEC sp_rename 'dbo.UserRoles', 'USER_ROLES';
GO

IF OBJECT_ID('dbo.USER_ROLES', 'U') IS NOT NULL
BEGIN
    IF COL_LENGTH('dbo.USER_ROLES', 'user_id') IS NULL
       AND COL_LENGTH('dbo.USER_ROLES', 'UserId') IS NOT NULL
        EXEC sp_rename 'dbo.USER_ROLES.UserId', 'user_id', 'COLUMN';

    IF COL_LENGTH('dbo.USER_ROLES', 'role_id') IS NULL
       AND COL_LENGTH('dbo.USER_ROLES', 'RoleId') IS NOT NULL
        EXEC sp_rename 'dbo.USER_ROLES.RoleId', 'role_id', 'COLUMN';

    IF COL_LENGTH('dbo.USER_ROLES', 'assigned_at') IS NULL
       AND COL_LENGTH('dbo.USER_ROLES', 'AssignedAt') IS NOT NULL
        EXEC sp_rename 'dbo.USER_ROLES.AssignedAt', 'assigned_at', 'COLUMN';
END;
GO

/* ============================================================================
   4. Ensure newly introduced tables from the 13-entity schema exist
   ============================================================================ */
IF OBJECT_ID('dbo.LOCATIONS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.LOCATIONS (
        location_id INT IDENTITY(1,1) NOT NULL,
        building_name VARCHAR(100) NOT NULL,
        room_number VARCHAR(50) NULL,
        description VARCHAR(255) NULL,
        CONSTRAINT PK_LOCATIONS PRIMARY KEY (location_id)
    );
END;

IF OBJECT_ID('dbo.NOTIFICATIONS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.NOTIFICATIONS (
        notification_id INT IDENTITY(1,1) NOT NULL,
        user_id INT NOT NULL,
        title VARCHAR(150) NOT NULL,
        message VARCHAR(500) NOT NULL,
        notification_type VARCHAR(50) NOT NULL,
        is_read BIT NOT NULL
            CONSTRAINT DF_NOTIFICATIONS_is_read DEFAULT (0),
        created_at DATETIME2(0) NOT NULL
            CONSTRAINT DF_NOTIFICATIONS_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_NOTIFICATIONS PRIMARY KEY (notification_id),
        CONSTRAINT FK_NOTIFICATIONS_USERS FOREIGN KEY (user_id) REFERENCES dbo.USERS (user_id)
    );
END;

IF OBJECT_ID('dbo.ITEM_REPORTS', 'U') IS NOT NULL
BEGIN
    IF OBJECT_ID('dbo.ITEM_IMAGES', 'U') IS NULL
    BEGIN
        CREATE TABLE dbo.ITEM_IMAGES (
            image_id INT IDENTITY(1,1) NOT NULL,
            report_id INT NOT NULL,
            image_path VARCHAR(255) NOT NULL,
            uploaded_at DATETIME2(0) NOT NULL
                CONSTRAINT DF_ITEM_IMAGES_uploaded_at DEFAULT (SYSUTCDATETIME()),
            CONSTRAINT PK_ITEM_IMAGES PRIMARY KEY (image_id),
            CONSTRAINT FK_ITEM_IMAGES_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id)
        );
    END;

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
            CONSTRAINT PK_ITEM_STATUS_HISTORY PRIMARY KEY (history_id),
            CONSTRAINT FK_ITEM_STATUS_HISTORY_REPORTS FOREIGN KEY (report_id) REFERENCES dbo.ITEM_REPORTS (report_id),
            CONSTRAINT FK_ITEM_STATUS_HISTORY_USERS FOREIGN KEY (changed_by_user_id) REFERENCES dbo.USERS (user_id)
        );
    END;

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
            CONSTRAINT PK_ITEM_MATCHES PRIMARY KEY (match_id),
            CONSTRAINT FK_ITEM_MATCHES_LOST_REPORT FOREIGN KEY (lost_report_id) REFERENCES dbo.ITEM_REPORTS (report_id),
            CONSTRAINT FK_ITEM_MATCHES_FOUND_REPORT FOREIGN KEY (found_report_id) REFERENCES dbo.ITEM_REPORTS (report_id),
            CONSTRAINT CK_ITEM_MATCHES_STATUS CHECK (match_status IN ('SUGGESTED', 'CONFIRMED', 'DISMISSED')),
            CONSTRAINT CK_ITEM_MATCHES_DISTINCT_REPORTS CHECK (lost_report_id <> found_report_id)
        );
    END;
END;
GO

/* Verify final dbo.USERS columns */
SELECT
    c.name AS column_name,
    t.name AS data_type,
    c.max_length,
    c.is_nullable,
    c.is_identity
FROM sys.columns AS c
INNER JOIN sys.types AS t ON t.user_type_id = c.user_type_id
WHERE c.object_id = OBJECT_ID('dbo.USERS')
ORDER BY c.column_id;
GO
