# CampusFind Database Design

The SQL Server schema is defined by `database/00_COMPLETE_SETUP.sql` for a new database and by reviewed, numbered reconciliation scripts for an existing database. Hibernate schema generation is disabled (`ddl-auto=none`). The current schema contains 16 tables.

| Table | Primary key | Main relationships and notes |
|---|---|---|
| `USERS` | `user_id` | Unique email and public UUID; account state and verification flags |
| `ROLES` | `role_id` | Unique role name (`USER`, `OFFICER`, `ADMIN`) |
| `USER_ROLES` | (`user_id`, `role_id`) | User/role join table |
| `CATEGORIES` | `category_id` | Unique category name |
| `LOCATIONS` | `location_id` | Campus, location category, building, room, description, active flag |
| `ITEM_REPORTS` | `report_id` | Reporter, category, optional location; unique public UUID; status includes `IN_OFFICE` |
| `ITEM_IMAGES` | `image_id` | Image metadata attached to an item report |
| `CLAIMS` | `claim_id` | Report, claimant, optional reviewer; canonical claim and verification fields; public UUID |
| `CLAIM_EVIDENCE` | `evidence_id` | Private evidence metadata attached to a claim |
| `ITEM_HANDOVERS` | `handover_id` | Report, officer, location, optional claim; `RECEIVED` and `RELEASED` records |
| `NOTIFICATIONS` | `notification_id` | Recipient, optional report and claim |
| `ITEM_STATUS_HISTORY` | `history_id` | Report, actor, previous/new status and reason |
| `ITEM_MATCHES` | `match_id` | Unique lost/found report pair and match state |
| `AUDIT_LOGS` | `log_id` | Actor, optional target user/report, action and details |
| `REVOKED_TOKENS` | `token_key` | Expiry-indexed keys for persistent JWT logout revocation |

## Workflow constraints

- A claim must reference a `FOUND` report. A filtered unique index prevents duplicate pending claims by the same claimant for the same report; another prevents multiple approved claims per report.
- `ITEM_HANDOVERS.claim_id` is nullable so an office receipt can be recorded before a claimant exists. Its unique index filters out NULL, allowing multiple receipt events while preventing duplicate releases for one claim.
- A `RECEIVED` handover moves a found report to `IN_OFFICE`. Claim approval moves it to `CLAIMED`; a verified `RELEASED` handover moves it to `RETURNED`.
- Status and foreign-key constraints protect the SQL schema in addition to service validation. Review `database/10_reconcile_workflow_and_locations.sql`, `database/12_add_in_office_status.sql`, and `database/13_role_workflows_and_reference_activation.sql` before applying them to any existing database.

## Operational workflow state

- `ITEM_REPORTS.review_status` records whether a found report awaits review, was approved, or was rejected. `custody_status` independently records whether the physical item is with its finder, received in the office, or released. Lost reports have no custody state.
- `CLAIMS.assigned_officer_user_id` and `assigned_at` record current ownership of review work. `CLAIM_HISTORY` records assignment and review state changes with actor, reason/details, and timestamp.
- `CATEGORIES.is_active` and `LOCATIONS.is_active` support deactivation without deleting references used by older reports.
- `AUDIT_LOGS.target_type` and `target_id` identify non-user targets such as categories, locations, claims, and handovers while existing foreign-key columns remain intact.

See [current database guide](../../database/Database-Guide.md) for current relationships and schema reconciliation notes.


