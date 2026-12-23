# CampusFind Database Documentation

**Database:** Microsoft SQL Server (`campusfind`)  
**ORM:** Spring Data JPA / Hibernate; `ddl-auto=none`, so SQL scripts must match JPA entities.  
**Important:** scripts are manually applied; the app has no migration history table or Flyway/Liquibase integration.

## Tables observed in schema/code

| Table | Key fields / purpose |
|---|---|
| `USERS` | Identity key, UUID, profile, password hash, user type, account state, verification flags, created time |
| `ROLES` | Unique USER/OFFICER/ADMIN role catalog |
| `USER_ROLES` | Composite user/role association and assignment time |
| `CATEGORIES` | Unique item category catalog with soft-deactivation flag |
| `LOCATIONS` | Campus, location category, building, room, description, active flag |
| `ITEM_REPORTS` | Reporter, category, optional location, UUID, report type/status, separate review/custody state, incident and timestamps |
| `ITEM_IMAGES` | Item report image references and upload time |
| `CLAIMS` | Found report, claimant, assigned officer, reviewer, proof, workflow status, review note/timestamps |
| `CLAIM_HISTORY` | Claim assignment and review events with actor, state change, reason/details, and time |
| `CLAIM_EVIDENCE` | Private evidence path/type/upload time per claim |
| `NOTIFICATIONS` | Recipient, optional report/claim, type, text, read state and time |
| `ITEM_HANDOVERS` | Report, optional claim for receipt records, officer, location, type, names, identity flag, note/time |
| `ITEM_STATUS_HISTORY` | Report status changes, actor, old/new state, reason/time |
| `ITEM_MATCHES` | Lost/found report pair, suggested/confirmed/dismissed state, score/time |
| `AUDIT_LOGS` | Actor, action, optional typed target/report, details/time |
| `REVOKED_TOKENS` | Revocation key and JWT expiry for persistent logout; created by updated complete setup or script 11 |

The current source and setup scripts define 16 tables, now enumerated in `docs/Database-Design.md`.

## Relationships

```text
USERS ──< USER_ROLES >── ROLES
USERS ──< ITEM_REPORTS >── CATEGORIES
ITEM_REPORTS ── optional ── LOCATIONS
ITEM_REPORTS ──< ITEM_IMAGES
ITEM_REPORTS ──< CLAIMS >── USERS (claimant; optional reviewer)
CLAIMS ──< CLAIM_EVIDENCE
USERS ──< NOTIFICATIONS; notifications may reference report/claim
ITEM_REPORTS ──< ITEM_HANDOVERS; handover references officer, location, optional claim
ITEM_REPORTS ──< ITEM_STATUS_HISTORY >── USERS
ITEM_REPORTS ──< ITEM_MATCHES (lost report + found report)
USERS ──< AUDIT_LOGS (actor; optional target); audit may reference report
```

`USER_ROLES` uses a composite primary key. Item/claim/handover/audit entities use identity keys and public UUIDs where configured.

## Integrity rules currently present in SQL scripts

- Unique email and public UUID indexes for users, reports, claims, handovers, and audit logs.
- Unique role and category names.
- Check constraints on user type/account state, item report type/status/review/custody, claim workflow status, match status, and distinct lost/found report IDs.
- Filtered unique index allows at most one APPROVED claim per report and at most one PENDING claim per claimant/report.
- Filtered unique handover claim index prevents more than one handover for a non-null claim.
- Claim/report type trigger requires claims to reference FOUND reports.
- Handover/claim trigger requires a linked claim to be APPROVED; approved claims with recorded handovers cannot be downgraded.
- Search, claimant/status, notification, history, and audit indexes are defined.

These protections depend on the database scripts being applied in the intended sequence. They are not created automatically at application startup.

## Script sequence and migration risk

- `database/00_COMPLETE_SETUP.sql`: combined fresh setup script; includes persistent token revocations and is intended for a new database, not as a migration for an existing database.
- `01`–`07`: create database/tables, foreign keys, constraints/indexes, and seed roles/categories/sample data.
- `08`–`15`: user reconciliation, public UUIDs/workflow/locations, persistent revoked tokens, the `IN_OFFICE` report status, verified coordinates, role-specific review/custody/assignment state, and persistent conversation history with member-role snapshots. Existing databases need only the reviewed migrations they do not already have.
- `verify_setup.sql`: schema/data verification queries.
- `DATABASE_SETUP_GUIDE.md`: additional setup notes.

There is no applied-version ledger, checksum, or automated rollback. `10_reconcile_workflow_and_locations.sql` copies values from legacy columns into canonical columns, keeps old claim columns nullable for compatibility, and adds current keys and relationships. Migration 13 preserves existing found reports as approved and derives custody from existing report statuses, handover events, and status history. It may stop if statuses or relationships need manual reconciliation. Before production use: take and verify a full backup; rehearse on a restored copy; compare row counts and representative values; confirm indexes/FKs/triggers; record the script hash and outcome. Never reset or recreate the existing database to solve a schema mismatch.

## Known schema/workflow mismatches

- Found report review (`PENDING_REVIEW`/`APPROVED`/`REJECTED`) and item custody (`WITH_FINDER`/`RECEIVED_IN_OFFICE`/`RELEASED`) are separate states. The application exposes claims only after approval and receipt.
- Base `ITEM_HANDOVERS.claim_id` is nullable. Its filtered unique index permits multiple RECEIVED events while keeping at most one handover per claim.
- The application has no Flyway/Liquibase dependency; `spring.jpa.hibernate.ddl-auto=none` means startup will not correct missing columns or constraints.
- Location hierarchy is currently flat campus/category/building/room, not a multi-level university/campus/building/floor/location graph.
- `data.init.enabled=true` seeds roles in the application. Avoid letting application startup create or mutate production administrative records without a deliberate deployment policy.

## Timestamp, retention, and backups

SQL defaults use UTC functions (`SYSUTCDATETIME`) and entity callbacks use UTC `LocalDateTime`. Standardize API serialization and SQL precision/time-zone assumptions. Define retention for audit, notifications, uploaded evidence, and revoked tokens. Backups and restore tests must be operational procedures, not an undocumented manual step.
