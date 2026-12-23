USE campusfind;
GO

/* Add stable public UUIDs without changing existing INT primary/foreign keys. */
IF COL_LENGTH('dbo.USERS', 'public_id') IS NULL
    ALTER TABLE dbo.USERS ADD public_id UNIQUEIDENTIFIER NULL;
GO

UPDATE dbo.USERS
SET public_id = NEWID()
WHERE public_id IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints
    WHERE name = 'DF_USERS_public_id'
      AND parent_object_id = OBJECT_ID('dbo.USERS')
)
    ALTER TABLE dbo.USERS ADD CONSTRAINT DF_USERS_public_id DEFAULT (NEWID()) FOR public_id;
GO

IF EXISTS (SELECT 1 FROM dbo.USERS WHERE public_id IS NULL)
    THROW 51010, 'USERS.public_id contains NULL values; migration stopped.', 1;
GO

ALTER TABLE dbo.USERS ALTER COLUMN public_id UNIQUEIDENTIFIER NOT NULL;
GO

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

IF EXISTS (SELECT 1 FROM dbo.ITEM_REPORTS WHERE public_id IS NULL)
    THROW 51012, 'ITEM_REPORTS.public_id contains NULL values; migration stopped.', 1;
GO

ALTER TABLE dbo.ITEM_REPORTS ALTER COLUMN public_id UNIQUEIDENTIFIER NOT NULL;
GO

IF COL_LENGTH('dbo.AUDIT_LOGS', 'public_id') IS NULL
    ALTER TABLE dbo.AUDIT_LOGS ADD public_id UNIQUEIDENTIFIER NULL;
GO

UPDATE dbo.AUDIT_LOGS
SET public_id = NEWID()
WHERE public_id IS NULL;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.default_constraints
    WHERE name = 'DF_AUDIT_LOGS_public_id'
      AND parent_object_id = OBJECT_ID('dbo.AUDIT_LOGS')
)
    ALTER TABLE dbo.AUDIT_LOGS ADD CONSTRAINT DF_AUDIT_LOGS_public_id DEFAULT (NEWID()) FOR public_id;
GO

IF EXISTS (SELECT 1 FROM dbo.AUDIT_LOGS WHERE public_id IS NULL)
    THROW 51011, 'AUDIT_LOGS.public_id contains NULL values; migration stopped.', 1;
GO

ALTER TABLE dbo.AUDIT_LOGS ALTER COLUMN public_id UNIQUEIDENTIFIER NOT NULL;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_USERS_public_id' AND object_id = OBJECT_ID('dbo.USERS'))
    CREATE UNIQUE INDEX UX_USERS_public_id ON dbo.USERS(public_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_ITEM_REPORTS_public_id' AND object_id = OBJECT_ID('dbo.ITEM_REPORTS'))
    CREATE UNIQUE INDEX UX_ITEM_REPORTS_public_id ON dbo.ITEM_REPORTS(public_id);
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UX_AUDIT_LOGS_public_id' AND object_id = OBJECT_ID('dbo.AUDIT_LOGS'))
    CREATE UNIQUE INDEX UX_AUDIT_LOGS_public_id ON dbo.AUDIT_LOGS(public_id);
GO
