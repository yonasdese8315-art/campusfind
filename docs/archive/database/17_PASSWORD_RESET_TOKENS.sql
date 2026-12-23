-- Deprecated legacy script retained for project history.
-- The old version dropped reset-token data and stored raw bearer tokens.
-- Do not run it. Use the idempotent database/19_password_reset_tokens.sql migration.
PRINT 'This legacy script is disabled. Run database/19_password_reset_tokens.sql instead.';
GO
