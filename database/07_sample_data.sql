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

INSERT INTO dbo.LOCATIONS (building_name, room_number, description)
SELECT seed.building_name, seed.room_number, seed.description
FROM (VALUES
    ('Main Library', '2nd Floor Study Area', 'Central campus library study tables'),
    ('Science Building', 'Room 204', 'Lecture hall and adjoining corridor'),
    ('Central Cafeteria', 'Main Entrance', 'Student dining hall entrance'),
    ('Campus Security Office', 'Ground Floor Desk', 'Designated lost and found handover office')
) AS seed(building_name, room_number, description)
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.LOCATIONS AS existing
    WHERE existing.building_name = seed.building_name
      AND ISNULL(existing.room_number, '') = ISNULL(seed.room_number, '')
);
GO
