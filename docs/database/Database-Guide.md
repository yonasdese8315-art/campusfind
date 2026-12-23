# Database Guide

CampusFind uses Microsoft SQL Server. Hibernate schema generation is disabled, and scripts are applied manually.

## New database

Open `database/00_COMPLETE_SETUP.sql` in SQL Server Management Studio and execute the whole file for a fresh local installation. It creates the campusfind database, dbo tables, and seed roles and categories. No additional scripts are needed for a fresh installation.

## Existing database

Back up and verify restoration first. Inspect the schema on a restored copy and apply only missing, reviewed migrations from `docs/archive/database` in dependency order. Do not run the fresh setup as an upgrade.

The archive contains the alternative modular setup (01-07), legacy reconciliation (08-14), conversation and support changes (15-18), and recovery and login tracking (19-21). Disabled and verification scripts are historical. Migration 21 is not safe to rerun when its table already exists.

The root `apply-migrations.ps1` helper applies only 19-21 to an existing local campusfind database using Windows authentication and sqlcmd. It does not apply earlier changes. Review the target and backup before running it.

If an existing database reports `Invalid column name 'purpose'` for `PASSWORD_RESET_OTP`, back it up and run `database/22_upgrade_otp_storage.sql` in SSMS. This adds the purpose field and widens OTP storage for hashes. It can be rerun and preserves existing rows. Legacy codes may need to be requested again. The fresh setup already includes these changes.

## Main tables

| Tables | Purpose |
|---|---|
| USERS, ROLES, USER_ROLES | Accounts and permissions |
| CATEGORIES, LOCATIONS | Reporting catalogs |
| ITEM_REPORTS, ITEM_IMAGES, ITEM_STATUS_HISTORY | Reports, photos and status changes |
| CLAIMS, CLAIM_HISTORY, CLAIM_EVIDENCE | Ownership claims and private evidence |
| ITEM_HANDOVERS, ITEM_MATCHES | Physical custody and suggested matches |
| CONVERSATIONS, CONVERSATION_MEMBERS, CONVERSATION_MESSAGES | Private case messages |
| NOTIFICATIONS, AUDIT_LOGS, SUPPORT_MESSAGES | User alerts, audit events and contact inbox |
| PASSWORD_RESET_TOKENS, PASSWORD_RESET_OTP, LOGIN_ATTEMPTS, REVOKED_TOKENS | Account recovery and authentication tracking |

Claims reference found reports and claimants. Only one claim per report can be approved. Office receipt and verified release are separate handovers. A conversation links to one claim or report.

Verify constraints, indexes and triggers after migrations. Back up uploads and private evidence alongside the database. Restrict access to private files and test restores.
