# CampusFind Database Migration Guide

## Overview
This document explains the correct order to execute database migration scripts and resolves numbering conflicts.

## ⚠️ IMPORTANT ISSUES IDENTIFIED

### Issue 1: Duplicate Script Number 17
There are **TWO scripts numbered 17**:
1. `17_PASSWORD_RESET_TOKENS.sql` - **DEPRECATED** (Do not run)
2. `17_private_item_verification_details.sql` - **ACTIVE** (Should be run)

### Issue 2: Script 19 Also Creates Reset Tokens
- `19_password_reset_tokens.sql` creates the PASSWORD_RESET_TOKENS table
- This is the **correct** reset token implementation (uses secure hashing)
- Script 17_PASSWORD_RESET_TOKENS.sql is obsolete and disabled

## Recommended Fix
**Rename** `17_private_item_verification_details.sql` to avoid confusion:
```
OLD: 17_private_item_verification_details.sql
NEW: 18_private_item_verification_details.sql
```

Then shift subsequent scripts:
```
OLD: 18_support_messages.sql     → NEW: 19_support_messages.sql
OLD: 19_password_reset_tokens.sql → NEW: 20_password_reset_tokens.sql
NEW: 20_login_attempts.sql        → NEW: 21_login_attempts.sql
```

## Current Correct Execution Order

### For Fresh Installation (New Database)

**Option A: Use Complete Setup Script**
```sql
-- Run the all-in-one setup script
database/00_COMPLETE_SETUP.sql
```
Then apply additional migrations 08-20.

**Option B: Run Individual Scripts in Order**
```
01. database/01_create_database.sql
02. database/02_create_tables.sql
03. database/03_foreign_keys.sql
04. database/04_constraints_and_indexes.sql
05. database/05_insert_roles.sql
06. database/06_insert_categories.sql
07. database/07_sample_data.sql (optional - for testing)
08. database/08_reconcile_users_schema.sql
09. database/09_add_public_uuids.sql
10. database/10_reconcile_workflow_and_locations.sql
11. database/11_persist_revoked_tokens.sql
12. database/12_add_in_office_status.sql
13. database/13_role_workflows_and_reference_activation.sql
14. database/14_location_coordinates.sql
15. database/15_create_conversations.sql
16. database/16_link_conversations_to_cases.sql
17. database/17_private_item_verification_details.sql  ← ACTIVE SCRIPT
18. database/18_support_messages.sql
19. database/19_password_reset_tokens.sql  ← Creates reset tokens table
20. database/20_login_attempts.sql  ← NEW: Login lockout feature
```

**DO NOT RUN:**
- ❌ `17_PASSWORD_RESET_TOKENS.sql` (deprecated, explicitly disabled)

### For Existing Database (Incremental Updates)

If your database is already set up, determine which migrations you need:

**Check which tables/columns exist:**
```sql
-- Check if PASSWORD_RESET_TOKENS table exists
SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES 
WHERE TABLE_NAME = 'PASSWORD_RESET_TOKENS';

-- Check if LOGIN_ATTEMPTS table exists
SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES 
WHERE TABLE_NAME = 'LOGIN_ATTEMPTS';

-- Check if verification_details column exists
SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS 
WHERE TABLE_NAME = 'ITEM_REPORTS' 
AND COLUMN_NAME = 'verification_details';
```

**Apply only missing migrations:**
- If PASSWORD_RESET_TOKENS missing → Run 19_password_reset_tokens.sql
- If verification_details missing → Run 17_private_item_verification_details.sql
- If LOGIN_ATTEMPTS missing → Run 20_login_attempts.sql
- If CONVERSATIONS missing → Run 15 & 16
- If SUPPORT_MESSAGES missing → Run 18

## Script Descriptions

### Foundation Scripts (01-07)
| Script | Purpose | Dependencies |
|--------|---------|-------------|
| 01_create_database.sql | Creates campusfind database | None |
| 02_create_tables.sql | Creates all core tables | 01 |
| 03_foreign_keys.sql | Adds foreign key relationships | 02 |
| 04_constraints_and_indexes.sql | Adds constraints, indexes | 02-03 |
| 05_insert_roles.sql | Inserts default roles (USER, OFFICER, ADMIN) | 02 |
| 06_insert_categories.sql | Inserts item categories | 02 |
| 07_sample_data.sql | Sample test data (optional) | 02-06 |

### Schema Evolution Scripts (08-20)
| Script | Purpose | What It Does | Dependencies |
|--------|---------|--------------|-------------|
| 08_reconcile_users_schema.sql | Updates USERS table schema | Ensures consistent column structure | 02 |
| 09_add_public_uuids.sql | Adds public_id UUIDs | Adds public_id column to relevant tables | 02, 08 |
| 10_reconcile_workflow_and_locations.sql | Updates workflow/location schema | Adds location coordinate fields | 02 |
| 11_persist_revoked_tokens.sql | JWT token revocation | Creates REVOKED_TOKENS table | 02 |
| 12_add_in_office_status.sql | Item custody tracking | Adds in_office status to items | 02 |
| 13_role_workflows_and_reference_activation.sql | Role-based workflows | Updates role and workflow logic | 02, 05 |
| 14_location_coordinates.sql | Location geolocation | Adds lat/long fields to locations | 02, 10 |
| 15_create_conversations.sql | Messaging system | Creates CONVERSATIONS table | 02, 08 |
| 16_link_conversations_to_cases.sql | Link messages to items | Adds FK from conversations to items | 15 |
| **17_private_item_verification_details.sql** | Private claim verification | Adds verification_details column | 02 |
| 18_support_messages.sql | Support ticket system | Creates SUPPORT_MESSAGES table | 02, 08 |
| **19_password_reset_tokens.sql** | Password reset (secure) | Creates PASSWORD_RESET_TOKENS table with hashing | 02, 08 |
| **20_login_attempts.sql** | Login lockout protection | Creates LOGIN_ATTEMPTS table | 02, 08 |

### Deprecated/Skip Scripts
| Script | Status | Reason |
|--------|--------|--------|
| 17_PASSWORD_RESET_TOKENS.sql | ❌ DEPRECATED | Old insecure implementation, replaced by script 19 |
| GET_RESET_LINK.sql | ⚠️ Utility | Helper query, not a migration |
| setup_campusfind_test.sql | ⚠️ Testing | Test database setup, not production |
| verify_setup.sql | ⚠️ Utility | Verification query, not a migration |

## Migration Properties

### Idempotent Scripts (Safe to Rerun)
These scripts check if changes already exist before applying:
- ✅ 08, 09, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20

### Non-Idempotent Scripts (Run Once Only)
These will fail or duplicate data if run twice:
- ⚠️ 01, 02, 03, 04, 05, 06, 07

## How to Apply Migrations

### Method 1: SQL Server Management Studio (SSMS)
```
1. Open SSMS and connect to your SQL Server instance
2. File → Open → Select the script
3. Click Execute (F5)
4. Check Messages tab for success confirmation
```

### Method 2: sqlcmd (Command Line)
```powershell
# Single script
sqlcmd -S localhost -d campusfind -i database/19_password_reset_tokens.sql

# Multiple scripts in order
Get-Content database/01_create_database.sql, 
            database/02_create_tables.sql, 
            database/03_foreign_keys.sql |
sqlcmd -S localhost
```

### Method 3: PowerShell Script
```powershell
# Run all migrations in correct order
$scripts = @(
    "01_create_database.sql",
    "02_create_tables.sql",
    "03_foreign_keys.sql",
    "04_constraints_and_indexes.sql",
    "05_insert_roles.sql",
    "06_insert_categories.sql",
    "08_reconcile_users_schema.sql",
    "09_add_public_uuids.sql",
    "10_reconcile_workflow_and_locations.sql",
    "11_persist_revoked_tokens.sql",
    "12_add_in_office_status.sql",
    "13_role_workflows_and_reference_activation.sql",
    "14_location_coordinates.sql",
    "15_create_conversations.sql",
    "16_link_conversations_to_cases.sql",
    "17_private_item_verification_details.sql",
    "18_support_messages.sql",
    "19_password_reset_tokens.sql",
    "20_login_attempts.sql"
)

foreach ($script in $scripts) {
    Write-Host "Applying $script..." -ForegroundColor Cyan
    sqlcmd -S localhost -d campusfind -i "database/$script"
    if ($LASTEXITCODE -eq 0) {
        Write-Host "✓ $script completed successfully" -ForegroundColor Green
    } else {
        Write-Host "✗ $script failed" -ForegroundColor Red
        break
    }
}
```

## Verification Queries

### Check Database Exists
```sql
SELECT name FROM sys.databases WHERE name = 'campusfind';
```

### Check All Tables
```sql
USE campusfind;
SELECT TABLE_NAME 
FROM INFORMATION_SCHEMA.TABLES 
WHERE TABLE_SCHEMA = 'dbo'
ORDER BY TABLE_NAME;
```

### Expected Tables (After Full Migration)
```
- AUDIT_LOGS
- CATEGORIES
- CLAIMS
- CLAIM_EVIDENCE
- CONVERSATIONS
- ITEM_HANDOVERS
- ITEM_IMAGES
- ITEM_REPORTS
- ITEM_STATUS_HISTORY
- LOCATIONS
- LOGIN_ATTEMPTS          ← New (script 20)
- NOTIFICATIONS
- PASSWORD_RESET_TOKENS   ← From script 19
- REVOKED_TOKENS
- ROLES
- SUPPORT_MESSAGES
- USERS
- USER_ROLES
```

### Check Migration Status
```sql
-- Check if key features exist
SELECT 
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'PASSWORD_RESET_TOKENS') 
        THEN '✓' ELSE '✗' END AS 'Password Reset',
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'LOGIN_ATTEMPTS') 
        THEN '✓' ELSE '✗' END AS 'Login Lockout',
    CASE WHEN EXISTS (SELECT 1 FROM sys.tables WHERE name = 'CONVERSATIONS') 
        THEN '✓' ELSE '✗' END AS 'Messaging',
    CASE WHEN EXISTS (SELECT 1 FROM sys.columns WHERE object_id = OBJECT_ID('ITEM_REPORTS') AND name = 'verification_details') 
        THEN '✓' ELSE '✗' END AS 'Verification Details';
```

## Troubleshooting

### "Table already exists" Error
**Solution:** This is normal if table exists. The script will skip creation.

### "Column already exists" Error
**Solution:** Most migration scripts check before adding columns. If you see this, the migration is likely already applied.

### Foreign Key Constraint Error
**Solution:** Ensure parent tables exist first. Follow the dependency order above.

### Cannot drop database (in use)
**Solution:** 
```sql
USE master;
ALTER DATABASE campusfind SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
DROP DATABASE campusfind;
-- Then run setup again
```

## Recommended Next Steps

1. **Rename conflicting script:**
   ```
   mv database/17_private_item_verification_details.sql database/18_private_item_verification_details.sql
   ```

2. **Update subsequent script numbers:**
   ```
   mv database/18_support_messages.sql database/19_support_messages.sql
   mv database/19_password_reset_tokens.sql database/20_password_reset_tokens.sql
   mv database/20_login_attempts.sql database/21_login_attempts.sql
   ```

3. **Document changes** in version control commit message

4. **Update any documentation** referencing old script numbers

## Summary

✅ **Scripts 01-16:** Core database setup
✅ **Script 17 (private_item...):** Add verification details column
✅ **Script 18 (support_messages):** Support ticket system
✅ **Script 19 (password_reset_tokens):** Secure password reset
✅ **Script 20 (login_attempts):** Login lockout protection

❌ **Script 17_PASSWORD_RESET_TOKENS.sql:** DO NOT USE (deprecated)

The database is well-structured with proper migrations. The only issue is the duplicate script number 17, which should be resolved by renaming for clarity.
