USE campusfind;
GO
SET XACT_ABORT ON;
GO

IF OBJECT_ID('dbo.USERS', 'U') IS NULL OR OBJECT_ID('dbo.ROLES', 'U') IS NULL
    THROW 51000, 'Run the CampusFind core database setup before migration 15.', 1;
GO

IF OBJECT_ID('dbo.CONVERSATIONS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CONVERSATIONS (
        conversation_id INT IDENTITY(1,1) NOT NULL,
        public_id UNIQUEIDENTIFIER NOT NULL CONSTRAINT DF_CONVERSATIONS_public_id DEFAULT (NEWID()),
        created_at DATETIME2(0) NOT NULL CONSTRAINT DF_CONVERSATIONS_created_at DEFAULT (SYSUTCDATETIME()),
        last_message_at DATETIME2(0) NOT NULL CONSTRAINT DF_CONVERSATIONS_last_message_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CONVERSATIONS PRIMARY KEY (conversation_id),
        CONSTRAINT UQ_CONVERSATIONS_public_id UNIQUE (public_id)
    );
END;
GO

IF OBJECT_ID('dbo.CONVERSATION_MEMBERS', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CONVERSATION_MEMBERS (
        member_id INT IDENTITY(1,1) NOT NULL,
        conversation_id INT NOT NULL,
        user_id INT NOT NULL,
        role_snapshot NVARCHAR(255) NOT NULL,
        joined_at DATETIME2(0) NOT NULL CONSTRAINT DF_CONVERSATION_MEMBERS_joined_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CONVERSATION_MEMBERS PRIMARY KEY (member_id),
        CONSTRAINT UQ_CONVERSATION_MEMBERS_conversation_user UNIQUE (conversation_id, user_id),
        CONSTRAINT FK_CONVERSATION_MEMBERS_conversation FOREIGN KEY (conversation_id)
            REFERENCES dbo.CONVERSATIONS(conversation_id),
        CONSTRAINT FK_CONVERSATION_MEMBERS_user FOREIGN KEY (user_id)
            REFERENCES dbo.USERS(user_id)
    );
END;
GO

IF OBJECT_ID('dbo.CONVERSATION_MESSAGES', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.CONVERSATION_MESSAGES (
        message_id BIGINT IDENTITY(1,1) NOT NULL,
        conversation_id INT NOT NULL,
        sender_user_id INT NOT NULL,
        sender_role_snapshot NVARCHAR(255) NOT NULL,
        body NVARCHAR(4000) NOT NULL,
        created_at DATETIME2(0) NOT NULL CONSTRAINT DF_CONVERSATION_MESSAGES_created_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT PK_CONVERSATION_MESSAGES PRIMARY KEY (message_id),
        CONSTRAINT FK_CONVERSATION_MESSAGES_member FOREIGN KEY (conversation_id, sender_user_id)
            REFERENCES dbo.CONVERSATION_MEMBERS(conversation_id, user_id)
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CONVERSATION_MEMBERS_user_conversation'
               AND object_id = OBJECT_ID('dbo.CONVERSATION_MEMBERS'))
    CREATE INDEX IX_CONVERSATION_MEMBERS_user_conversation
        ON dbo.CONVERSATION_MEMBERS(user_id, conversation_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'IX_CONVERSATION_MESSAGES_conversation_created'
               AND object_id = OBJECT_ID('dbo.CONVERSATION_MESSAGES'))
    CREATE INDEX IX_CONVERSATION_MESSAGES_conversation_created
        ON dbo.CONVERSATION_MESSAGES(conversation_id, created_at, message_id);
GO

PRINT 'Migration 15 created persistent conversations, immutable member role snapshots, and ordered message history.';
GO
