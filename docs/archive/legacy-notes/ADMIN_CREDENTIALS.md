# Admin Credentials & User Management

## 🔐 Existing Admin Accounts

Based on the database query, here are the existing admin accounts:

### Admin Users:
1. **Email:** `adisu@gmail.com`
   - **Name:** Adisu
   - **Role:** ADMIN
   - **User ID:** 14

2. **Email:** `campusfind-b9aa1bba-1e3f-4f65-888a-daba35184350@example.com`
   - **Name:** Postman Test User Updated
   - **Role:** ADMIN
   - **User ID:** 6

### Officer Users:
1. **Email:** `yonas@gmail.com`
   - **Name:** Yonas Dese
   - **Role:** OFFICER
   - **User ID:** 13

2. **Email:** `eyob@gmail.com`
   - **Name:** Eyob
   - **Role:** OFFICER
   - **User ID:** 20

---

## ❗ Password Information

**The passwords are encrypted (BCrypt hashed) in the database and cannot be retrieved.**

You have 3 options:

### Option 1: Use Password Reset Feature (RECOMMENDED)

1. **Start the backend with dev mode enabled:**
   ```powershell
   $env:PASSWORD_RESET_DEV_LINK_ENABLED="true"
   mvn spring-boot:run
   ```

2. **Go to the forgot password page:**
   ```
   http://localhost:5173/forgot-password
   ```

3. **Enter the admin email** (e.g., `adisu@gmail.com`)

4. **Choose reset method:**
   - **Email Link:** If you have SMTP configured, check your email
   - **OTP Code:** Receive a 6-digit code (requires SMTP)
   - **Dev Link:** If using dev mode and accessing from localhost, you'll get a direct reset link

5. **Set a new password**

---

### Option 2: Create a New Admin Account

#### Step 1: Register a new user via the application

1. **Start frontend and backend:**
   ```powershell
   # Terminal 1
   mvn spring-boot:run
   
   # Terminal 2
   cd frontend
   npm run dev
   ```

2. **Go to registration page:**
   ```
   http://localhost:5173/register
   ```

3. **Register with your email and password**
   - Full Name: Your Name
   - Email: youremail@example.com
   - Password: YourSecurePassword123
   - Phone: (optional)
   - User Type: STUDENT, STAFF, or EXTERNAL

4. **Note the email you used**

#### Step 2: Grant ADMIN role via database

```sql
-- Replace 'youremail@example.com' with the email you just registered
DECLARE @userId INT = (SELECT user_id FROM dbo.USERS WHERE email = 'youremail@example.com');
DECLARE @roleId INT = (SELECT role_id FROM dbo.ROLES WHERE role_name = 'ADMIN');

IF @userId IS NOT NULL AND @roleId IS NOT NULL
    AND NOT EXISTS (SELECT 1 FROM dbo.USER_ROLES WHERE user_id = @userId AND role_id = @roleId)
BEGIN
    INSERT INTO dbo.USER_ROLES (user_id, role_id) VALUES (@userId, @roleId);
    PRINT 'ADMIN role granted successfully';
END
ELSE
BEGIN
    PRINT 'User or role not found, or role already assigned';
END
GO
```

**Run this in SQL Server Management Studio or sqlcmd:**
```powershell
sqlcmd -S localhost -d campusfind -E -i grant_admin_role.sql
```

---

### Option 3: Manually Update Password (NOT RECOMMENDED)

You can manually set a BCrypt hashed password in the database, but this is complex.

#### Generate BCrypt Hash:

Use an online BCrypt generator or run this Java code:

```java
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class GeneratePassword {
    public static void main(String[] args) {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String password = "Admin@123"; // Your desired password
        String hash = encoder.encode(password);
        System.out.println("BCrypt hash: " + hash);
    }
}
```

#### Update in Database:

```sql
-- Replace the email and hashed password
UPDATE USERS 
SET password_hash = '$2a$10$your_bcrypt_hash_here'
WHERE email = 'adisu@gmail.com';
```

---

## 🎯 Quick Setup Script

Here's a complete script to create a new admin account:

**create_admin.sql:**
```sql
USE campusfind;
GO

-- Step 1: Check if roles exist
SELECT * FROM ROLES;

-- Step 2: After registering via the app, grant ADMIN role
-- Replace 'youremail@example.com' with your registered email

DECLARE @userEmail NVARCHAR(255) = 'youremail@example.com'; -- CHANGE THIS
DECLARE @userId INT = (SELECT user_id FROM dbo.USERS WHERE email = @userEmail);
DECLARE @adminRoleId INT = (SELECT role_id FROM dbo.ROLES WHERE role_name = 'ADMIN');

IF @userId IS NULL
BEGIN
    PRINT 'ERROR: User not found. Please register first at http://localhost:5173/register';
END
ELSE IF @adminRoleId IS NULL
BEGIN
    PRINT 'ERROR: ADMIN role not found in database';
END
ELSE IF EXISTS (SELECT 1 FROM dbo.USER_ROLES WHERE user_id = @userId AND role_id = @adminRoleId)
BEGIN
    PRINT 'User already has ADMIN role';
END
ELSE
BEGIN
    INSERT INTO dbo.USER_ROLES (user_id, role_id) VALUES (@userId, @adminRoleId);
    PRINT 'SUCCESS: ADMIN role granted to ' + @userEmail;
END
GO

-- Verify the assignment
SELECT u.user_id, u.email, u.full_name, r.role_name
FROM USERS u
JOIN USER_ROLES ur ON u.user_id = ur.user_id
JOIN ROLES r ON ur.role_id = r.role_id
WHERE r.role_name = 'ADMIN';
GO
```

---

## 🔒 Password Requirements

When setting a new password, ensure it meets these requirements:
- **Minimum length:** 8 characters
- **Maximum length:** 72 characters
- **Must contain:** At least one letter AND one number
- **Pattern:** `^(?=.*[a-zA-Z])(?=.*\d).+$`

**Examples of valid passwords:**
- `Admin@123`
- `SecurePass1`
- `CampusFind2024`

---

## 📧 SMTP Configuration (For Password Reset)

If you want to use email-based password reset, configure SMTP:

```powershell
$env:EMAIL_USERNAME="your-email@gmail.com"
$env:EMAIL_PASSWORD="your-app-password"
$env:EMAIL_FROM="noreply@bdu.edu.et"
```

**For Gmail:**
1. Enable 2-factor authentication
2. Generate an "App Password" from Google Account settings
3. Use the app password (not your regular Gmail password)

---

## 🎭 Testing Admin Access

After creating or resetting your admin account:

1. **Login at:** http://localhost:5173/login
2. **Enter your email and password**
3. **You should see:** "Admin workspace" link in the sidebar
4. **Click it to access:** http://localhost:5173/admin

**Admin Dashboard Features:**
- User Management
- Item Management
- Claim Management
- Category Management
- Location Management
- Handover Management

---

## 🛡️ Security Notes

1. **Never commit passwords** to version control
2. **Change default passwords** immediately in production
3. **Use strong passwords** (12+ characters, mixed case, numbers, symbols)
4. **Enable OTP** for additional security on password reset
5. **Limit admin accounts** to only necessary personnel
6. **Audit admin actions** regularly in production

---

## 📋 Summary

**Existing Admin:** `adisu@gmail.com` (password unknown, needs reset)

**Recommended Actions:**
1. Use forgot password feature with dev mode to reset `adisu@gmail.com`
2. OR register a new account and grant ADMIN role via SQL
3. Set a strong password following the requirements above
4. Configure SMTP for production email functionality

**Need Help?**
- Password Reset Guide: Use the forgot password feature
- OTP Feature: See `TASK_4_OTP_IMPLEMENTATION_GUIDE.md`
- Google Sign-In: See `QUICK_START_GOOGLE_SIGNIN.md`
