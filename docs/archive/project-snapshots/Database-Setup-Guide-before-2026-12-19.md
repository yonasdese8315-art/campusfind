# CampusFind Database Setup Guide

## Quick Setup Instructions

### Step 1: Run the Complete Setup Script in SSMS

1. **Open SQL Server Management Studio (SSMS)**
2. **Connect** using Windows Authentication (you're already connected)
3. Click **File → Open → File** (or press `Ctrl+O`)
4. Navigate to: `database\00_COMPLETE_SETUP.sql` in this checkout
5. Click **Execute** (or press `F5`)

Use this all-in-one script only for a new database. It is not a migration for an existing, data-bearing database. For an existing database, inspect `database/verify_setup.sql`, back up and verify restore, then apply only the required numbered migration scripts after reviewing them. Migration `15_create_conversations.sql` adds private message history and stored member-role snapshots.

The script will:
- ✅ Create the `campusfind` database
- ✅ Create all 18 tables, including claim workflow history, persistent JWT revocations, and conversations
- ✅ Add all foreign keys
- ✅ Add constraints and indexes
- ✅ Create triggers
- ✅ Insert default roles (USER, OFFICER, ADMIN)
- ✅ Insert default categories (Electronics, Documents, Bags, Keys, Clothing, Other)

### Step 2: Verify Database Creation

After running the script, in the **Object Explorer** (left panel):
1. Right-click on **Databases** → **Refresh**
2. Expand **Databases**
3. You should see **campusfind**
4. Expand it to see the **Tables** folder with 18 tables

### Step 3: Test the Spring Boot Application

Once the database is set up, return to your terminal and run:

```powershell
cd c:\Users\H\campusfind
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
mvn spring-boot:run
```

The application should now start on `http://localhost:8080`. `JWT_SECRET` is required; keep the generated development value in this terminal session only.

---

## Troubleshooting

### If `campusfind` already exists:
Do not run the all-in-one setup as a repair shortcut. It is not a schema migration and cannot reconcile every older schema safely. Verify the current schema, back it up, and apply only reviewed migrations in order. Script `11_persist_revoked_tokens.sql` is required by the current persistent logout implementation if the database predates the updated complete setup.

### If you get authentication errors:
Make sure you're connected to SSMS with Windows Authentication (which you are).

### To verify the setup manually:
```sql
USE campusfind;
GO

-- Check tables
SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE';
SELECT OBJECT_ID('dbo.REVOKED_TOKENS', 'U') AS revoked_tokens_table_id;

-- Check roles
SELECT * FROM dbo.ROLES;

-- Check categories
SELECT * FROM dbo.CATEGORIES;
```

---

## Database Schema Overview

### Core Tables:
- **USERS** - System users (students, staff, officers, admins)
- **ROLES** - User roles (USER, OFFICER, ADMIN)
- **USER_ROLES** - User-to-role mapping
- **CATEGORIES** - Item categories
- **LOCATIONS** - Campus locations
- **ITEM_REPORTS** - Lost/Found item reports
- **ITEM_IMAGES** - Images attached to reports
- **CLAIMS** - Claims on found items
- **CLAIM_HISTORY** - Assignment, review, and claimant-response event history
- **CLAIM_EVIDENCE** - Evidence files for claims
- **NOTIFICATIONS** - User notifications
- **ITEM_HANDOVERS** - Item handover records
- **ITEM_STATUS_HISTORY** - Status change tracking
- **ITEM_MATCHES** - Suggested matches between lost/found items
- **AUDIT_LOGS** - System audit trail
- **REVOKED_TOKENS** - Persisted JWT logout revocation keys and expiry

---

## Configuration Used

Your Spring Boot application is configured for:
- **Server:** localhost:1433
- **Database:** campusfind
- **Authentication:** Windows Authentication (integratedSecurity=true)
- **Encryption:** Enabled with trustServerCertificate=true

This is configured in: `src/main/resources/application.properties`
