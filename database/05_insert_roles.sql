USE campusfind;
GO

-- Insert Student role if it doesn't exist
IF NOT EXISTS (
    SELECT 1 FROM dbo.Roles
    WHERE RoleName = 'Student'
)
BEGIN
INSERT INTO dbo.Roles (RoleName, Description)
VALUES ('Student', 'Registered student who can report lost and found items');
END;
GO

-- Insert Officer role if it doesn't exist
IF NOT EXISTS (
    SELECT 1 FROM dbo.Roles
    WHERE RoleName = 'Officer'
)
BEGIN
INSERT INTO dbo.Roles (RoleName, Description)
VALUES ('Officer', 'Lost and Found Office officer');
END;
GO

-- Insert Administrator role if it doesn't exist
IF NOT EXISTS (
    SELECT 1 FROM dbo.Roles
    WHERE RoleName = 'Administrator'
)
BEGIN
INSERT INTO dbo.Roles (RoleName, Description)
VALUES ('Administrator', 'System administrator');
END;
GO