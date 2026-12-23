# Task 4: Database Script Review - Summary

## Issues Found

### 🔴 Issue 1: Duplicate Script Number 17
Two scripts have the same number:
1. `17_PASSWORD_RESET_TOKENS.sql` - **DEPRECATED & DISABLED**
2. `17_private_item_verification_details.sql` - **ACTIVE**

### 🔴 Issue 2: Script 19 Also Handles Reset Tokens
- `19_password_reset_tokens.sql` creates the PASSWORD_RESET_TOKENS table
- This is the **correct, secure implementation** (uses SHA-256 hashing)
- The old script 17 is obsolete and explicitly disabled

## Correct Execution Order

### For New Database (Fresh Install)

**Quick Method:**
```sql
-- Run the all-in-one script
database/00_COMPLETE_SETUP.sql
```
Then run migrations 08-20.

**Step-by-Step Method:**
```
✅ 01. create_database.sql
✅ 02. create_tables.sql
✅ 03. foreign_keys.sql
✅ 04. constraints_and_indexes.sql
✅ 05. insert_roles.sql
✅ 06. insert_categories.sql
⚠️ 07. sample_data.sql (optional - test data only)
✅ 08. reconcile_users_schema.sql
✅ 09. add_public_uuids.sql
✅ 10. reconcile_workflow_and_locations.sql
✅ 11. persist_revoked_tokens.sql
✅ 12. add_in_office_status.sql
✅ 13. role_workflows_and_reference_activation.sql
✅ 14. location_coordinates.sql
✅ 15. create_conversations.sql
✅ 16. link_conversations_to_cases.sql
✅ 17. private_item_verification_details.sql  ← ACTIVE
❌ 17. PASSWORD_RESET_TOKENS.sql  ← SKIP (deprecated)
✅ 18. support_messages.sql
✅ 19. password_reset_tokens.sql  ← Creates reset token table
✅ 20. login_attempts.sql  ← NEW (Task 3)
```

### For Existing Database (Updates Only)

Check what's missing, then apply only needed scripts:

```sql
-- Check missing features
SELECT 
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'PASSWORD_RESET_TOKENS') 
        THEN '✓ Installed' ELSE '✗ Missing' END AS 'Password Reset (Script 19)',
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'LOGIN_ATTEMPTS') 
        THEN '✓ Installed' ELSE '✗ Missing' END AS 'Login Lockout (Script 20)',
    CASE WHEN EXISTS (SELECT 1 FROM sys.columns WHERE object_id = OBJECT_ID('ITEM_REPORTS') AND name = 'verification_details') 
        THEN '✓ Installed' ELSE '✗ Missing' END AS 'Verification Details (Script 17)';
```

## Script Purposes

| # | Script | What It Does | Required? |
|---|--------|--------------|-----------|
| 01 | create_database | Creates campusfind database | Yes |
| 02 | create_tables | Core tables (USERS, ITEMS, etc) | Yes |
| 03 | foreign_keys | Relationships between tables | Yes |
| 04 | constraints_and_indexes | Performance & data integrity | Yes |
| 05 | insert_roles | USER, OFFICER, ADMIN roles | Yes |
| 06 | insert_categories | Item categories | Yes |
| 07 | sample_data | Test data | No (testing only) |
| 08 | reconcile_users_schema | Fixes USERS table structure | Yes |
| 09 | add_public_uuids | Public IDs for API | Yes |
| 10 | reconcile_workflow_and_locations | Workflow updates | Yes |
| 11 | persist_revoked_tokens | JWT logout/revocation | Yes |
| 12 | add_in_office_status | Item custody tracking | Yes |
| 13 | role_workflows_and_reference_activation | Role permissions | Yes |
| 14 | location_coordinates | GPS coordinates | Yes |
| 15 | create_conversations | Messaging system | Yes |
| 16 | link_conversations_to_cases | Message-item links | Yes |
| 17 | private_item_verification_details | Claim verification | Yes |
| 17 | PASSWORD_RESET_TOKENS (old) | ❌ **DO NOT RUN** | No |
| 18 | support_messages | Support tickets | Yes |
| 19 | password_reset_tokens | Secure password reset | Yes |
| 20 | login_attempts | Login lockout | Yes |

## Recommended Fix

**Rename to avoid confusion:**
```powershell
# PowerShell commands
Rename-Item "database\17_private_item_verification_details.sql" "18_private_item_verification_details.sql"
Rename-Item "database\18_support_messages.sql" "19_support_messages.sql"
Rename-Item "database\19_password_reset_tokens.sql" "20_password_reset_tokens.sql"
Rename-Item "database\20_login_attempts.sql" "21_login_attempts.sql"

# Optional: Mark deprecated script clearly
Rename-Item "database\17_PASSWORD_RESET_TOKENS.sql" "DEPRECATED_17_PASSWORD_RESET_TOKENS.sql"
```

## Why Script 19 Supersedes Old Script 17

**Old Script 17 (DEPRECATED):**
- Stored raw password reset tokens (security risk)
- Could leak sensitive tokens if database compromised

**New Script 19 (CURRENT):**
- Stores SHA-256 hashes of tokens (secure)
- Idempotent (safe to rerun)
- Migrates old data to hashed format automatically
- Adds expiry tracking and usage flags

## Key Migration Properties

### ✅ Safe to Rerun (Idempotent)
Scripts 08-20 check if changes exist before applying:
- Won't create duplicate columns
- Won't fail if table already exists
- Safe for production

### ⚠️ Run Once Only
Scripts 01-07 will error if run twice:
- Database/table creation
- Initial data inserts

## How to Apply

### Method 1: SQL Server Management Studio
```
1. Open SSMS
2. File → Open → database/[script_name].sql
3. Execute (F5)
4. Check Messages for success
```

### Method 2: Command Line
```powershell
sqlcmd -S localhost -d campusfind -i database/19_password_reset_tokens.sql
sqlcmd -S localhost -d campusfind -i database/20_login_attempts.sql
```

## Documentation Created

📄 **`database/DATABASE_MIGRATION_GUIDE.md`**
- Complete migration guide
- Detailed script descriptions
- Troubleshooting section
- Verification queries
- PowerShell automation examples

## Verification

After running migrations, verify with:

```sql
-- Count tables (should be 18+ tables)
USE campusfind;
SELECT COUNT(*) AS TableCount 
FROM INFORMATION_SCHEMA.TABLES 
WHERE TABLE_SCHEMA = 'dbo';

-- Check for new features
SELECT 
    'PASSWORD_RESET_TOKENS' AS Feature,
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'PASSWORD_RESET_TOKENS') 
        THEN 'Installed' ELSE 'Missing' END AS Status
UNION ALL
SELECT 
    'LOGIN_ATTEMPTS',
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'LOGIN_ATTEMPTS') 
        THEN 'Installed' ELSE 'Missing' END;
```

## Summary

✅ **Identified Issues:**
- Duplicate script number 17
- Script 19 creates same table as deprecated script 17

✅ **Documented:**
- Correct execution order
- Script dependencies
- Migration properties
- Recommended renaming

✅ **Created:**
- Complete migration guide (DATABASE_MIGRATION_GUIDE.md)
- Verification queries
- Troubleshooting steps

⚠️ **Action Required:**
- **Do NOT run 17_PASSWORD_RESET_TOKENS.sql**
- **Do run 19_password_reset_tokens.sql** for secure password reset
- **Do run 20_login_attempts.sql** for login lockout
- **Consider renaming** scripts to avoid duplicate numbers

---

**No database commands were executed** as requested. All scripts were reviewed and documented only.
