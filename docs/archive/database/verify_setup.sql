-- =====================================================
-- CampusFind Database Verification Script
-- =====================================================
-- Run this script to verify the database setup
-- =====================================================

USE campusfind;
GO

PRINT '=====================================================';
PRINT 'CampusFind Database Verification';
PRINT '=====================================================';
PRINT '';

-- Check database exists
IF DB_ID('campusfind') IS NOT NULL
    PRINT '✓ Database "campusfind" exists';
ELSE
BEGIN
    PRINT '✗ Database "campusfind" NOT found';
    PRINT '  Run 00_COMPLETE_SETUP.sql first';
END;
GO

-- Count tables
DECLARE @TableCount INT;
SELECT @TableCount = COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE';
PRINT '✓ Tables created: ' + CAST(@TableCount AS VARCHAR) + ' (Expected: 15)';

IF OBJECT_ID('dbo.REVOKED_TOKENS', 'U') IS NOT NULL
    PRINT '✓ Persistent JWT revocation table exists';
ELSE
    PRINT '✗ REVOKED_TOKENS is missing; apply 11_persist_revoked_tokens.sql before starting the current application';

-- Check roles
DECLARE @RoleCount INT;
SELECT @RoleCount = COUNT(*) FROM dbo.ROLES;
PRINT '✓ Roles inserted: ' + CAST(@RoleCount AS VARCHAR) + ' (Expected: 3)';

-- Check categories
DECLARE @CategoryCount INT;
SELECT @CategoryCount = COUNT(*) FROM dbo.CATEGORIES;
PRINT '✓ Categories inserted: ' + CAST(@CategoryCount AS VARCHAR) + ' (Expected: 6)';

PRINT '';
PRINT '=====================================================';
PRINT 'Detailed Information';
PRINT '=====================================================';
PRINT '';

-- List all tables
PRINT 'Tables:';
SELECT '  - ' + TABLE_NAME AS [Table Name]
FROM INFORMATION_SCHEMA.TABLES 
WHERE TABLE_TYPE = 'BASE TABLE'
ORDER BY TABLE_NAME;

PRINT '';
PRINT 'Roles:';
SELECT '  - ' + role_name + ' (' + ISNULL(description, 'No description') + ')' AS [Role]
FROM dbo.ROLES;

PRINT '';
PRINT 'Categories:';
SELECT '  - ' + category_name + ' (' + ISNULL(description, 'No description') + ')' AS [Category]
FROM dbo.CATEGORIES;

PRINT '';
PRINT '=====================================================';
PRINT 'Verification Complete!';
PRINT '=====================================================';
