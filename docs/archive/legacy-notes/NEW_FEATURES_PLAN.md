# New Features Implementation Plan

## Overview
Implementing 5 new security and authentication features for CampusFind.

## Features

### ✅ Task 1: Adjust Login Lockout (4 attempts, 1 hour)
**Current**: 5 attempts, 15 minutes lockout
**New**: 4 attempts, 60 minutes (1 hour) lockout

**Changes needed:**
- `LoginAttemptService.java`: Change MAX_FAILED_ATTEMPTS from 5 to 4
- `LoginAttemptService.java`: Change LOCKOUT_DURATION_MINUTES from 15 to 60
- Update tests in `LoginAttemptServiceTest.java`

**Files to modify:**
- `src/main/java/com/campusfind/security/LoginAttemptService.java`
- `src/test/java/com/campusfind/security/LoginAttemptServiceTest.java`

---

### 🔄 Task 2: Email Validation at Registration
**Requirement**: Verify email is real/known using external service (like Google Gmail API or email verification API)

**Options:**
1. **Email verification API** (Hunter.io, ZeroBounce, etc.) - Requires API key
2. **DNS MX record check** - Free, checks if domain has mail servers
3. **SMTP validation** - Checks if mailbox exists (can be blocked)
4. **Gmail API** - Only works for Gmail addresses, requires OAuth

**Recommended approach**: DNS MX record + basic format validation (no external API needed)
- Fast and free
- No API keys required
- Checks if domain can receive emails
- Won't work for Gmail-specific validation but covers university domains

**Changes needed:**
- Create `EmailValidator.java` service
- Add validation in `AuthServiceImpl.register()` before creating user
- Return 400 with message "Please enter your correct email" if invalid
- Add tests

**Files to create/modify:**
- `src/main/java/com/campusfind/common/validation/EmailValidator.java` (new)
- `src/main/java/com/campusfind/auth/service/AuthServiceImpl.java` (modify)
- `src/test/java/com/campusfind/common/validation/EmailValidatorTest.java` (new)

---

### 🔄 Task 3: Google Sign-In Integration
**Requirement**: Add OAuth2 Google Sign-In authentication

**Changes needed:**
- Add Spring OAuth2 dependencies to `pom.xml`
- Configure Google OAuth2 client credentials
- Create OAuth2 configuration class
- Add `/oauth2/authorization/google` endpoint
- Create OAuth2 success handler to generate JWT token
- Add "Sign in with Google" button to frontend LoginView
- Handle OAuth2 callback and token exchange

**Files to create/modify:**
- `pom.xml` (add spring-boot-starter-oauth2-client)
- `application.properties` (Google OAuth2 credentials)
- `src/main/java/com/campusfind/security/OAuth2Config.java` (new)
- `src/main/java/com/campusfind/security/OAuth2SuccessHandler.java` (new)
- `src/main/java/com/campusfind/security/SecurityConfig.java` (modify)
- `frontend/src/views/LoginView.vue` (add Google button)
- `frontend/src/stores/auth.js` (handle OAuth2 flow)

**Prerequisites**: Need Google Cloud Project credentials (CLIENT_ID and CLIENT_SECRET)

---

### 🔄 Task 4: OTP for Password Reset (50-second countdown, resend option)
**Current**: Token-based link sent via email
**New**: OTP code sent via email with 50-second expiry and resend option

**Changes needed:**
- Create `PasswordResetOTP` entity with 6-digit code, expiry, attemptCount
- Create `PasswordResetOTPRepository`
- Create `PasswordResetOTPService`:
  - `generateOTP()`: Create 6-digit code, expires in 50 seconds
  - `verifyOTP()`: Check code validity, increment attempts, max 3 attempts
  - `resendOTP()`: Rate limit resends (max 3 per hour)
- Modify `PasswordResetController`:
  - `POST /api/password-reset/request-otp` → Send OTP email
  - `POST /api/password-reset/verify-otp` → Verify code, return temp token
  - `POST /api/password-reset/resend-otp` → Resend OTP
  - `POST /api/password-reset/reset-with-otp` → Reset password with verified token
- Update email template for OTP
- Frontend: Create countdown timer component (50 seconds)
- Frontend: Add "Resend OTP" button (enabled after countdown or on failure)

**Files to create/modify:**
- `src/main/java/com/campusfind/entity/PasswordResetOTP.java` (new)
- `src/main/java/com/campusfind/repository/PasswordResetOTPRepository.java` (new)
- `src/main/java/com/campusfind/service/PasswordResetOTPService.java` (new)
- `src/main/java/com/campusfind/controller/PasswordResetController.java` (modify - add OTP endpoints)
- `src/main/java/com/campusfind/service/EmailService.java` (add sendOTPEmail method)
- `database/21_password_reset_otp.sql` (new migration)
- `frontend/src/views/ForgotPassword.vue` (modify - add OTP flow)
- `frontend/src/components/OTPCountdown.vue` (new)
- Tests

---

### 🔄 Task 5: Password Strength Indicator
**Requirement**: Show "weak", "medium", or "strong" during password entry in registration

**Strength criteria:**
- **Weak**: Less than 8 chars OR only lowercase/uppercase OR only letters/numbers
- **Medium**: 8-11 chars with letter+number OR 12+ chars without special chars
- **Strong**: 12+ chars with letter+number+special char OR 15+ chars with mixed case

**Changes needed:**
- Create `frontend/src/utils/passwordStrength.js`:
  - `calculateStrength(password)`: Returns 'weak'/'medium'/'strong'
  - Considers length, character variety, common patterns
- Update `RegisterView.vue`:
  - Add password strength display below password input
  - Color-coded: red (weak), orange (medium), green (strong)
  - Real-time update as user types
- Update `ProfileView.vue` (change password section)
- Add tests

**Files to create/modify:**
- `frontend/src/utils/passwordStrength.js` (new)
- `frontend/src/utils/passwordStrength.test.js` (new)
- `frontend/src/views/RegisterView.vue` (modify)
- `frontend/src/views/ProfileView.vue` (modify)

---

## Implementation Order

1. **Task 1: Adjust lockout settings** (5 mins) - Simple constant change
2. **Task 5: Password strength indicator** (30 mins) - Frontend only, no backend/DB changes
3. **Task 2: Email validation** (45 mins) - Backend validation, no DB changes
4. **Task 4: OTP system** (90 mins) - Requires new DB table, full flow implementation
5. **Task 3: Google Sign-In** (60 mins) - Requires external credentials, OAuth2 setup

## Notes

- **Task 3 (Google Sign-In)**: Requires Google Cloud Project setup:
  1. Create project at https://console.cloud.google.com
  2. Enable Google+ API
  3. Create OAuth 2.0 credentials
  4. Add authorized redirect URI: `http://localhost:8080/login/oauth2/code/google`
  5. Get CLIENT_ID and CLIENT_SECRET
  
- **Task 4 (OTP)**: Consider keeping both OTP and link-based reset for flexibility
  - OTP for quick reset (50 seconds)
  - Link-based for email clients that delay delivery

- All features should be backward compatible where possible
- Add feature flags in application.properties to enable/disable new features
