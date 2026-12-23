USE campusfind;
GO

-- Run 05_insert_roles.sql and 06_insert_categories.sql first, then register users
-- via POST /api/auth/register (which creates valid BCrypt password hashes).
-- Example query to grant OFFICER or ADMIN role to a registered user:
--
-- DECLARE @userId INT = (SELECT user_id FROM dbo.USERS WHERE email = 'admin@campusfind.edu');
-- DECLARE @roleId INT = (SELECT role_id FROM dbo.ROLES WHERE role_name = 'ADMIN');
-- IF @userId IS NOT NULL AND @roleId IS NOT NULL
--     AND NOT EXISTS (SELECT 1 FROM dbo.USER_ROLES WHERE user_id = @userId AND role_id = @roleId)
-- BEGIN
--     INSERT INTO dbo.USER_ROLES (user_id, role_id) VALUES (@userId, @roleId);
-- END;

-- No sample campus buildings are inserted. Add only locations confirmed by the
-- university; new entries remain inactive drafts until coordinates are verified.
GO
