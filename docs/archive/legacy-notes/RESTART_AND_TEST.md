# Restart and Test Guide

## ✅ What's Done

1. **Database migrations applied** - LOGIN_ATTEMPTS and PASSWORD_RESET_TOKENS tables created
2. **Code deployed** - All 5 tasks implemented and committed
3. **Tests passing** - 174 backend + 36 frontend tests pass
4. **Partial verification** - Password validation works perfectly

## ⚠️ What Needs Action

### 1. RESTART SPRING BOOT (Required for Task 3)

Your Spring Boot application is running the old code. It needs to be restarted to:
- Load the new LoginAttemptService
- Connect to the LOGIN_ATTEMPTS table
- Enable the login lockout feature

**How to restart:**

**If running in IDE (IntelliJ/Eclipse):**
- Stop the application (red square button)
- Run it again (green play button)

**If running from command line:**
1. Stop: Press `Ctrl+C` in the terminal where it's running
2. Start: 
```bash
./mvnw spring-boot:run
```

**If running as JAR:**
1. Find the process: `Get-Process java`
2. Stop it: `Stop-Process -Id <PROCESS_ID>`
3. Start: `java -jar target/CampusFind-*.jar`

### 2. RE-RUN TESTS (After restart)

```powershell
.\test-all-features.ps1
```

**Expected results after restart:**
- ✅ Password validation: Still working (no change)
- ✅ Login lockout: 5 failed attempts → 403 Forbidden
- ✅ LOGIN_ATTEMPTS table: Should have records

### 3. TEST ADMIN PAGINATION (Needs admin credentials)

**Option A: Update test script**

Edit `test-all-features.ps1` line 300:
```powershell
$adminLoginBody = @{
    email = "YOUR_REAL_ADMIN_EMAIL"
    password = "YOUR_REAL_ADMIN_PASSWORD"
} | ConvertTo-Json
```

**Option B: Use curl/Postman**

```bash
# 1. Get admin token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@bdu.edu.et","password":"YourRealPassword"}'

# 2. Test pagination
curl "http://localhost:8080/api/admin/users?page=0&size=10" \
  -H "Authorization: Bearer YOUR_TOKEN"
```

**Expected response:**
```json
{
  "content": [ /* array of users */ ],
  "page": 0,
  "size": 10,
  "totalElements": 29,
  "totalPages": 3,
  "first": true,
  "last": false
}
```

## 🧪 Frontend Manual Testing

Open http://localhost:5173

### Test Password Validation
1. Go to /register
2. Enter email: `test@example.com`
3. Enter password: `12345678` → Should show error "Password must contain at least one letter and one number"
4. Enter password: `password` → Should show error "Password must contain at least one letter and one number"
5. Enter password: `short1` → Should show error "Password must be at least 8 characters"
6. Enter password: `password123` → Should succeed ✅

### Test Login Lockout (after backend restart)
1. Register a new account: `locktest@test.com` / `TestPass123`
2. Logout
3. Try to login with WRONG password: `WrongPass123`
4. Repeat 4 more times (total 5 failed attempts)
5. On 5th attempt, should see: **"Account is temporarily locked due to too many failed login attempts. Please try again after 15 minutes."**
6. Try with CORRECT password `TestPass123` → Should still show lockout message ✅
7. Wait 15 minutes (or clear database) → Can login again

### Test Password Change
1. Login as any user
2. Go to Profile → Change Password
3. Try weak passwords → Should show inline validation errors
4. Use strong password → Should succeed

## 📊 Quick Verification Queries

```sql
-- After restarting and testing lockout:
SELECT * FROM LOGIN_ATTEMPTS ORDER BY attempt_time DESC;
-- Should show your failed login attempts

-- After 5 failed attempts:
SELECT email, COUNT(*) as failed_count
FROM LOGIN_ATTEMPTS
WHERE success = 0
  AND attempt_time >= DATEADD(MINUTE, -15, GETUTCDATE())
GROUP BY email;
-- Should show count = 5 for locked accounts

-- View all users (to test pagination makes sense):
SELECT COUNT(*) FROM USERS;
-- Compare with totalElements in pagination response
```

## 📝 Summary Checklist

- [ ] Restart Spring Boot application
- [ ] Run `.\test-all-features.ps1` again
- [ ] Verify LOGIN_ATTEMPTS table has records
- [ ] Test lockout in browser (5 failed logins)
- [ ] Test admin pagination with real credentials
- [ ] Test password validation in browser
- [ ] Review TEST_RESULTS.md for detailed results

## ❓ Troubleshooting

**If lockout still doesn't work after restart:**
```sql
-- Check if table exists
SELECT * FROM sys.tables WHERE name = 'LOGIN_ATTEMPTS';

-- Check application logs for errors
-- Look for: LoginAttemptService, LoginAttemptRepository, AccountLockedException
```

**If you can't find admin credentials:**
```sql
-- List all admin users
SELECT * FROM USERS WHERE user_type = 'ADMIN';

-- Reset admin password (hashed password for "Admin123")
-- You'll need to generate a bcrypt hash or use the forgot password feature
```

**If pagination doesn't work:**
- Check application logs for SQL errors
- Verify UserRepository.findByFilters() query syntax
- Try without pagination first: `GET /api/admin/users` (should work backward compatible)
