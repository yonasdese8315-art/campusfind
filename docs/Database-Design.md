# CampusFind Database Design (13 Entities)

SQL Server scripts live in `database/` and execute in order (`01` through `07`). Use `08_reconcile_users_schema.sql` only when migrating a legacy database.

1. **USERS** — `user_id` (PK), `full_name`, `email` (unique), `password_hash`, `phone`, `user_type` (`STUDENT`, `STAFF`, `GUEST`, `EXTERNAL`), `account_status` (`ACTIVE`, `INACTIVE`, `SUSPENDED`), `email_verified`, `phone_verified`, `created_at`
2. **ROLES** — `role_id` (PK), `role_name` (unique: `USER`, `OFFICER`, `ADMIN`), `description`
3. **USER_ROLES** — `user_id` (PK, FK), `role_id` (PK, FK), `assigned_at`
4. **CATEGORIES** — `category_id` (PK), `category_name` (unique), `description`
5. **LOCATIONS** — `location_id` (PK), `building_name`, `room_number`, `description`
6. **ITEM_REPORTS** — `report_id` (PK), `user_id` (FK), `category_id` (FK), `location_id` (nullable FK), `item_name`, `description`, `report_type` (`LOST`, `FOUND`), `status` (`LOST`, `FOUND`, `CLAIMED`, `RETURNED`, `CLOSED`), `incident_date`, `created_at`, `updated_at`
7. **ITEM_IMAGES** — `image_id` (PK), `report_id` (FK), `image_path`, `uploaded_at`
8. **CLAIMS** — `claim_id` (PK), `report_id` (FK), `claimant_user_id` (FK), `reviewed_by_user_id` (nullable FK), `proof_description`, `proof_file_path`, `claim_status` (`PENDING`, `APPROVED`, `REJECTED`), `verification_note`, `created_at`, `reviewed_at`
9. **NOTIFICATIONS** — `notification_id` (PK), `user_id` (FK), `title`, `message`, `notification_type`, `is_read`, `created_at`
10. **ITEM_HANDOVERS** — `handover_id` (PK), `claim_id` (unique FK), `officer_user_id` (FK), `location_id` (nullable FK), `handover_date`, `handover_note`
11. **ITEM_STATUS_HISTORY** — `history_id` (PK), `report_id` (FK), `changed_by_user_id` (FK), `old_status`, `new_status`, `change_reason`, `changed_at`
12. **ITEM_MATCHES** — `match_id` (PK), `lost_report_id` (FK), `found_report_id` (FK), `match_status` (`SUGGESTED`, `CONFIRMED`, `DISMISSED`), `match_score`, `created_at`
13. **AUDIT_LOGS** — `log_id` (PK), `actor_user_id` (FK), `action`, `target_user_id` (nullable FK), `report_id` (nullable FK), `details`, `created_at`
