# 👨‍💼 Admin Password Reset Helper

## For IT Support / Help Desk Staff

---

## 🎯 Quick Reference

When a user forgets their password:

### **Option 1: Get Link from Database (SQL)**

```sql
-- Step 1: User requests reset at help desk
-- Step 2: Run this query (replace email):

USE campusfind;

DECLARE @userEmail NVARCHAR(254) = 'user@bdu.edu.et';  -- CHANGE THIS

SELECT TOP 1 
    'http://localhost:5173/forgot-password?token=' + token as [Reset Link],
    u.full_name as [User Name],
    u.email as [Email],
    CONVERT(VARCHAR, expiry_date, 120) as [Expires At]
FROM PASSWORD_RESET_TOKENS prt
INNER JOIN USERS u ON prt.user_id = u.user_id
WHERE u.email = @userEmail
  AND used = 0
  AND expiry_date > GETDATE()
ORDER BY created_at DESC;
```

### **Option 2: Use Helper Script**

```powershell
# Already created for you:
sqlcmd -S localhost -d campusfind -E -i "C:\Users\H\campusfind\database\GET_RESET_LINK.sql"
```

This shows the LATEST reset link for ANY user.

---

## 📋 Admin Workflow

### **User arrives at help desk:**

**👤 User:** "I forgot my CampusFind password"

**👨‍💼 Admin:** "What's your email address?"

**👤 User:** "john@bdu.edu.et"

**👨‍💼 Admin Actions:**

1. **Open browser:** http://localhost:5173/forgot-password
2. **Enter user's email:** john@bdu.edu.et
3. **Click:** "Send Reset Link"
4. **Run SQL query** (replace email with user's email)
5. **Copy the reset link**
6. **Send to user via:**
   - WhatsApp
   - Telegram  
   - SMS
   - Email (personal)
   - Write on paper
   - Show QR code

**👤 User:** Opens link, resets password, done!

**⏱️ Time:** 2 minutes per user

---

## 🖥️ Create Desktop Shortcut (Optional)

Make it easier for admins:

### **Create: Get_Password_Reset_Link.bat**

```batch
@echo off
echo ========================================
echo CampusFind - Password Reset Helper
echo ========================================
echo.
set /p email="Enter user's email: "
echo.
echo Generating reset link...
echo.

sqlcmd -S localhost -d campusfind -E -Q "USE campusfind; SELECT TOP 1 'http://localhost:5173/forgot-password?token=' + token as ResetLink FROM PASSWORD_RESET_TOKENS prt INNER JOIN USERS u ON prt.user_id = u.user_id WHERE u.email = '%email%' AND used = 0 AND expiry_date > GETDATE() ORDER BY created_at DESC;" -W -s","

echo.
echo Copy the link above and send to user
echo.
pause
```

**Save as:** `Get_Password_Reset_Link.bat` on desktop

**Usage:**
1. Double-click file
2. Enter user's email
3. Copy link
4. Send to user

---

## 📱 Admin Tools

### **Tool 1: Check if Email Exists**
```sql
SELECT user_id, full_name, email, account_status 
FROM USERS 
WHERE email = 'user@bdu.edu.et';
```

### **Tool 2: See All Pending Resets**
```sql
SELECT 
    u.full_name,
    u.email,
    'http://localhost:5173/forgot-password?token=' + prt.token as ResetLink,
    prt.created_at,
    prt.expiry_date
FROM PASSWORD_RESET_TOKENS prt
INNER JOIN USERS u ON prt.user_id = u.user_id
WHERE prt.used = 0 
  AND prt.expiry_date > GETDATE()
ORDER BY prt.created_at DESC;
```

### **Tool 3: Manually Create Reset for User**
```sql
-- If automated reset doesn't work, admin can create one manually
USE campusfind;

DECLARE @userEmail NVARCHAR(254) = 'user@bdu.edu.et';  -- CHANGE THIS
DECLARE @token NVARCHAR(255) = NEWID();
DECLARE @userId INT;

SELECT @userId = user_id FROM USERS WHERE email = @userEmail;

IF @userId IS NOT NULL
BEGIN
    -- Delete old tokens
    DELETE FROM PASSWORD_RESET_TOKENS WHERE user_id = @userId;
    
    -- Create new token
    INSERT INTO PASSWORD_RESET_TOKENS (token, user_id, expiry_date, used, created_at)
    VALUES (@token, @userId, DATEADD(HOUR, 24, GETDATE()), 0, GETDATE());
    
    -- Show link
    SELECT 'http://localhost:5173/forgot-password?token=' + @token as [Reset Link];
END
ELSE
BEGIN
    PRINT 'User not found!';
END
```

---

## 🔒 Security Notes for Admins

✅ **DO:**
- Verify user identity before giving reset link
- Check student ID or staff card
- Send link securely (not public chat)
- Delete used/expired tokens periodically

❌ **DON'T:**
- Give reset links without verifying identity
- Post reset links publicly
- Reuse expired tokens
- Share user passwords

---

## 📊 Statistics (Admin Dashboard Ideas)

Track password reset requests:

```sql
-- How many resets today?
SELECT COUNT(*) as ResetRequests
FROM PASSWORD_RESET_TOKENS
WHERE CAST(created_at AS DATE) = CAST(GETDATE() AS DATE);

-- How many resets this week?
SELECT COUNT(*) as ResetRequests
FROM PASSWORD_RESET_TOKENS
WHERE created_at >= DATEADD(DAY, -7, GETDATE());

-- Which users reset most often?
SELECT 
    u.full_name,
    u.email,
    COUNT(*) as ResetCount
FROM PASSWORD_RESET_TOKENS prt
INNER JOIN USERS u ON prt.user_id = u.user_id
GROUP BY u.full_name, u.email
HAVING COUNT(*) > 2
ORDER BY ResetCount DESC;
```

---

## 🎓 Training for Help Desk Staff

### **Common Questions:**

**Q: User says they didn't receive the email**
**A:** We're using manual distribution now. Admin gets link from database and sends it.

**Q: Link doesn't work**
**A:** Check if:
- Link expired (24 hours)
- Link already used
- User copied full link

**Q: User needs immediate access**
**A:** Generate new reset token manually (see Tool 3 above)

**Q: Multiple reset requests for same user**
**A:** System deletes old tokens automatically. Only latest one works.

---

## ⏰ Maintenance Tasks

### **Daily:**
- None required (system auto-manages tokens)

### **Weekly:**
- Check reset request statistics
- Identify users who reset frequently (possible security issue)

### **Monthly:**
- Clean up old tokens (optional - system auto-expires):
```sql
DELETE FROM PASSWORD_RESET_TOKENS 
WHERE expiry_date < DATEADD(MONTH, -1, GETDATE());
```

---

## 🆘 Escalation

If user still can't reset password:

1. **Check account status:**
```sql
SELECT account_status FROM USERS WHERE email = 'user@bdu.edu.et';
```

2. **If SUSPENDED or INACTIVE:**
   - Contact system administrator
   - May need manual activation

3. **If email doesn't exist:**
   - User not registered
   - Direct to registration page

4. **If all else fails:**
   - Admin can manually reset password in database (not recommended)
   - Better: Create new account

---

## ✅ Quick Checklist

When helping user reset password:

- [ ] Ask for email address
- [ ] Verify user identity (ID card)
- [ ] Request reset via frontend
- [ ] Get link from database
- [ ] Copy full link (including token)
- [ ] Send link securely to user
- [ ] Confirm user received it
- [ ] Verify link works (optional)
- [ ] Log the help request (optional)

---

## 📞 Support Contacts

**Technical Issues:**
- Database not responding
- Link generation fails
- System errors

**Contact:** System Administrator / IT Department

---

**Last Updated:** December 2024  
**For:** BDU IT Help Desk / Support Staff
