# Task 3: Login Lockout - Changes Summary

## Overview
Implemented account lockout after 5 failed login attempts for 15 minutes to prevent brute-force attacks.

## Backend Changes (8 files)

### 1. **NEW:** `src/main/java/com/campusfind/security/LoginAttempt.java`
- JPA Entity to track login attempts
- Fields: attempt_id, email, attempt_time, success, ip_address
- Automatically sets attempt_time on creation

### 2. **NEW:** `src/main/java/com/campusfind/security/LoginAttemptRepository.java`
- Repository for managing login attempt records
- Methods:
  - `findFailedAttemptsSince()` - Get failed attempts within time window
  - `countFailedAttemptsSince()` - Count failed attempts
  - `deleteByEmail()` - Clear attempts after successful login
  - `deleteOldAttempts()` - Cleanup old records

### 3. **NEW:** `src/main/java/com/campusfind/security/LoginAttemptService.java`
- Service for account lockout logic
- Constants: MAX_FAILED_ATTEMPTS = 5, LOCKOUT_DURATION_MINUTES = 15
- Key methods:
  - `checkAccountLock()` - Throws AccountLockedException if locked
  - `recordFailedAttempt()` - Track failed login
  - `recordSuccessfulLogin()` - Clear failed attempts
  - `getFailedAttemptCount()` - Check current attempt count
  - `cleanupOldAttempts()` - Remove attempts older than 24 hours

### 4. **NEW:** `src/main/java/com/campusfind/common/exception/AccountLockedException.java`
- Custom exception for account lockout
- Returns user-friendly message about temporary lock duration

### 5. **MODIFIED:** `src/main/java/com/campusfind/common/exception/GlobalExceptionHandler.java`
- Added handler for AccountLockedException
- Returns 403 Forbidden with descriptive message

### 6. **MODIFIED:** `src/main/java/com/campusfind/auth/service/AuthServiceImpl.java`
- Integrated LoginAttemptService into login flow
- **Login Flow:**
  1. Check if account is locked (throws exception if yes)
  2. Attempt authentication
  3. If successful: record success and clear failed attempts
  4. If failed: record failed attempt and re-throw auth exception
- Added LoginAttemptService to constructor

### 7. **NEW:** `src/test/java/com/campusfind/security/LoginAttemptServiceTest.java`
- Comprehensive test suite with 15 tests
- Tests lockout logic, email normalization, cleanup, edge cases

### 8. **MODIFIED:** `src/test/java/com/campusfind/auth/AuthServiceTest.java`
- Updated constructor call to include LoginAttemptService mock

## Database Changes (1 file)

### **NEW:** `database/20_login_attempts.sql`
- Creates LOGIN_ATTEMPTS table if not exists
- Columns:
  - `attempt_id` (BIGINT, PK, IDENTITY)
  - `email` (VARCHAR(254), NOT NULL)
  - `attempt_time` (DATETIME2, NOT NULL, default SYSUTCDATETIME())
  - `success` (BIT, NOT NULL, default 0)
  - `ip_address` (VARCHAR(45), NULL)
- Indexes:
  - `IX_LOGIN_ATTEMPTS_email_time` - For efficient attempt queries
  - `IX_LOGIN_ATTEMPTS_time` - For cleanup operations
- Idempotent: safe to run multiple times

## Frontend Changes
**NO CHANGES NEEDED** - LoginView already displays error messages from the backend through the auth store. The Account locked exception message will be automatically shown.

## Security Features

### Lockout Mechanism
1. **5 failed attempts** within 15 minutes triggers lockout
2. **15-minute lockout duration** before user can try again
3. **Email normalized** to lowercase for consistent tracking
4. **Successful login clears** all failed attempt records
5. **Attempts expire** after 15 minutes (sliding window)

### Attack Prevention
- Prevents brute-force password guessing
- Rate limits login attempts per email
- Transparent to legitimate users (immediate reset on successful login)
- No permanent lockout (auto-expires after 15 minutes)

## Test Results

### Backend Tests
```
✅ LoginAttemptServiceTest: 15 tests passed
  - checkAccountLock scenarios (5 tests)
  - recordFailedAttempt (2 tests)
  - recordSuccessfulLogin (2 tests)
  - getFailedAttemptCount (2 tests)
  - cleanup and configuration (2 tests)
  - integration scenarios (2 tests)

✅ AuthServiceTest: 5 tests passed
✅ ALL TESTS: 167 tests passed, 0 failures
```

## Lockout Behavior

### User Experience
1. **Attempts 1-4:** Normal "Incorrect email or password" message
2. **Attempt 5:** Account locked message: "Account is temporarily locked due to too many failed login attempts. Please try again after 15 minutes."
3. **After 15 minutes:** Lockout automatically expires, user can try again
4. **Successful login:** All failed attempts cleared immediately

### Admin Features
- Failed attempts tracked per email (not per user account)
- IP address optionally recorded for auditing
- Old attempts (24+ hours) can be cleaned up with `cleanupOldAttempts()`
- Lockout duration and max attempts configurable in LoginAttemptService

## Database Migration

**To apply the migration:**
```sql
-- Connect to your SQL Server
sqlcmd -S localhost -d campusfind -i database/20_login_attempts.sql
```

**Or manually in SQL Server Management Studio:**
```
Open and execute: database/20_login_attempts.sql
```

## How to Test

### Manual Testing
1. **Test failed attempts:**
   ```
   Attempt 1: Wrong password → "Incorrect email or password"
   Attempt 2: Wrong password → "Incorrect email or password"
   Attempt 3: Wrong password → "Incorrect email or password"
   Attempt 4: Wrong password → "Incorrect email or password"
   Attempt 5: Wrong password → "Account is temporarily locked..."
   ```

2. **Test lockout:**
   ```
   After 5th attempt → Try correct password → Still locked
   Wait 15 minutes → Try correct password → Success, all attempts cleared
   ```

3. **Test successful login clears attempts:**
   ```
   Attempt 1-3: Wrong password
   Attempt 4: Correct password → Success
   Next attempt: Wrong password → Counter resets (not locked)
   ```

### Automated Testing
```bash
mvn test -Dtest=LoginAttemptServiceTest
mvn test -Dtest=AuthServiceTest
```

## Configuration

To change lockout settings, modify `LoginAttemptService.java`:
```java
private static final int MAX_FAILED_ATTEMPTS = 5;      // Change to desired max
private static final int LOCKOUT_DURATION_MINUTES = 15; // Change to desired duration
```

## Breaking Changes
None - This is additive security. Existing functionality unchanged.

## Notes
- Lockout is per email, not per IP (prevents shared network lockouts)
- Uses UTC timestamps for consistent timing across timezones
- Database migration is idempotent and safe to rerun
- Failed attempts older than 15 minutes don't count toward lockout
- IP address field ready for future geolocation/auditing features
