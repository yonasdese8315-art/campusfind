USE campusfind;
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