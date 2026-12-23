# CampusFind Database Guide

CampusFind persists application state in Microsoft SQL Server. JPA entities map to the dbo schema, and Hibernate schema generation is disabled. SQL scripts must be applied manually and matched to the application version; there is no Flyway/Liquibase history table.

## Current schema objects

The complete setup includes the conversation, support, password recovery and login-attempt tables. It also creates the constraints and indexes used by the application.

| Table | Purpose |
|---|---|
| USERS, ROLES, USER_ROLES | Accounts, application permissions, and their join table. |
| CATEGORIES, LOCATIONS | Item categories and campus locations. |
| ITEM_REPORTS, ITEM_IMAGES | Lost/found reports and image metadata. |
| CLAIMS, CLAIM_HISTORY, CLAIM_EVIDENCE | Ownership claims, workflow history, and private evidence metadata. |
| ITEM_HANDOVERS, ITEM_STATUS_HISTORY | Receipt/release records and report state history. |
| ITEM_MATCHES | Suggested or reviewed lost/found pairs. |
| NOTIFICATIONS | User-scoped in-app notifications. |
| AUDIT_LOGS | Administrative and operational event records. |
| REVOKED_TOKENS | JWT revocation keys retained across application restarts. |
| CONVERSATIONS, CONVERSATION_MEMBERS, CONVERSATION_MESSAGES | Case-linked private conversations and chronological messages. |
| SUPPORT_MESSAGES | Public contact submissions and their staff workflow state. |

## Relationships and workflow rules

- USER_ROLES joins USERS to ROLES. User type (STUDENT, STAFF, GUEST, EXTERNAL) is separate from system permission.
- ITEM_REPORTS references its reporter, category, and optional location. ITEM_IMAGES reference a report.
- CLAIMS reference a found report and a claimant; evidence and history belong to claims.
- A filtered unique index allows only one approved claim per report while allowing competing pending claims.
- An office receipt can have no claim. A verified release links to the approved claim and records the physical return.
- Conversation members and messages belong to a conversation. Migration 16 adds exactly one case reference: a claim or an item report.
- SUPPORT_MESSAGES stores sender contact information for staff replies. The public submit endpoint does not return inbox contents.
- Reviews, custody, and report status are separate fields. Approval does not itself record physical return.

The scripts also define foreign keys, unique and filtered indexes, state constraints, and triggers for claim/report and handover workflows. Their presence depends on applying the right script sequence.

## Fresh setup and upgrades

See [Database Setup](Database-Setup.md) for the precise path. A new database uses only `database/00_COMPLETE_SETUP.sql`. Existing databases need a backup, schema inspection, and only the applicable archived migrations.

The archived test setup is separate and incomplete. Review it before using it for feature tests.

## Backups and operations

Back up the SQL Server database before any schema migration and verify a restore. Rehearse legacy reconciliation against a restored copy, compare row counts and representative records, and record the scripts and outcomes. Define retention and backup procedures for uploads, private claim evidence, audit logs, notifications, and revoked tokens.

SQL defaults use UTC functions; entity callbacks use UTC LocalDateTime. Standardize timestamp serialization and timezone assumptions in production.
