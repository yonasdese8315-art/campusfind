# Database setup

## New local database

Open `database/00_COMPLETE_SETUP.sql` in SQL Server Management Studio and execute the whole file. It creates `campusfind` with the current schema and seed roles and categories. No additional scripts are needed for a fresh installation.

## Existing database

Back up the database and verify the backup before applying changes. Do not use the fresh setup to upgrade a database containing data. Compare the existing schema with the archived migrations in `docs/archive/database` and apply only the missing changes in order on a restored copy first.

The archive contains the original modular setup (01–07), legacy reconciliation scripts (08–14), conversation and support changes (15–18), password recovery and login tracking (19–21), and old verification and test scripts. Script 17_PASSWORD_RESET_TOKENS.sql and GET_RESET_LINK.sql are disabled. The original migration 21 is not safe to rerun if the OTP table already exists. The archive is retained for upgrades and reference.

The root `apply-migrations.ps1` helper applies only migrations 19–21 to an existing local `campusfind` database using Windows authentication. It requires `sqlcmd` and a backup. It does not apply earlier schema changes. Run it from PowerShell with `./apply-migrations.ps1 -Server localhost` after reviewing the target server.

Hibernate schema generation is disabled. Check the SQL output for errors before starting the backend.
