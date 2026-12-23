# Drawbacks Remediation & Test Report

**Date:** 2026-12-23
**Status:** Code fixes complete and verified via automated unit/slice tests and production build.

## Fixes Completed

### 1. OTP Security Hardening & Legacy Endpoint Removal
- **Removed vulnerable `POST /api/auth/password-reset/reset-with-otp`** (`PasswordResetController.java`, deleted `ResetPasswordWithOTPRequest.java`, removed unused `resetPasswordWithOTP` client call in `frontend/src/services/authService.js`). Password resets now strictly require the single-use SHA-256-backed `resetToken` via `POST /api/auth/reset-password`.
- **Hashed OTP storage (`OtpHasher.java`):** OTPs are now stored as domain-separated HMAC-SHA256 hex digests (`userId:purpose:code`) instead of plaintext 6-digit strings.
- **SQL Server migration (`docs/archive/database/22_harden_otp_and_email_verification.sql`):** Idempotent migration widens `PASSWORD_RESET_OTP.otp_code` to `VARCHAR(64)`, invalidates legacy plaintext unused rows, adds `purpose VARCHAR(32)`, and creates `IDX_OTP_USER_PURPOSE`. Wired into `apply-migrations.ps1`.
- **Enumeration resistance & IP rate limiting:** `PasswordResetOTPService` now enforces `PasswordResetRateLimiter` (IP + email) *before* database lookups and returns the generic accepted response when the per-user hourly DB limit is reached instead of leaking account existence via `429`.
- **Realistic expiry default:** Raised `OTP_EXPIRY_SECONDS` default from `50` to `300` (5 minutes) in `application.properties`, `PasswordResetOTPService`, `EmailVerificationService`, and `authService.js`.

### 2. Real Email Verification OTP, Welcome Email & Notification Emails
- **Scoped OTP & background delivery (`EmailService.java`):**
  - Added `sendEmailVerificationOTPWithDeadline(...)` reusing the resilient Brevo / Resend / SMTP multi-provider pipeline with deadline-bounded retries.
  - Added `sendWelcomeEmailAsync(...)` and `sendNotificationEmailAsync(...)` on a dedicated daemon executor so transactions never block on email I/O.
  - Added startup warnings when `BREVO_API_KEY` lacks a sender email or when Resend falls back to the sandbox sender `onboarding@resend.dev`.
- **Email verification flow (`EmailVerificationService.java`, `VerifyEmailOTPRequest.java`, `UserController.java`):**
  - Added `POST /api/users/me/email-verification/request-otp` and `POST /api/users/me/email-verification/verify-otp` (authenticated users only; writes `EMAIL_VERIFIED` audit log).
  - Updated `frontend/src/services/userService.js` and `frontend/src/views/ProfileView.vue` with an inline 6-digit OTP verification card for unverified users.
- **Welcome & notification emails:** Wired `sendWelcomeEmailAsync` after commit in `AuthServiceImpl.register(...)` and `sendNotificationEmailAsync` after commit in `NotificationServiceImpl.createNotification(...)`.

### 3. Scheduling, API Rate Limits, Email Validation, Caching & Config
- **Automated cleanup (`CampusFindApplication.java`, `MaintenanceScheduler.java`):** Enabled `@EnableScheduling` and added hourly cleanup for expired OTPs, expired password reset tokens, old login attempts, and expired revoked JWTs.
- **Endpoint rate limiting (`EndpointRateLimiter.java`):** Added per-IP sliding-window throttling to `POST /api/auth/login` (25 / 15 min), `POST /api/auth/register` (10 / hr), and `POST /api/support-messages` (10 / hr).
- **Offline campus domain support (`EmailValidator.java`):** Added `bdu.edu.et`, `.edu.et`, and `.edu` fallback when DNS MX lookups fail offline.
- **Reference data caching (`CategoryServiceImpl.java`, `LocationServiceImpl.java`):** Enabled `@EnableCaching` with `@Cacheable` on public category/location reads and `@CacheEvict(allEntries = true)` on admin mutations.
- **Configuration defaults (`application.properties`):** Added `app.otp.hash-secret`, `app.maintenance.cleanup-interval-ms`, HikariCP pool defaults (`DB_POOL_MAX_SIZE=20`, `DB_POOL_MIN_IDLE=5`), configurable upload limits, and documented optional SQL auth keys.

### 4. Frontend Animation & Test Fixes
- Fixed broken legacy animation tokens/names (`var(--transition-ease-out)` → `var(--ease-out)`, `fade-in`/`slide-up`/`scale-in`/`slide-down` → `fadeIn`/`slideUp`/`scaleIn`/`slideDown`) in `HomeView.vue`, `DashboardView.vue`, `LoginView.vue`, `RegisterView.vue`, and `ForgotPassword.vue` (`0` remaining matches).
- Switched static `src="/bdu-poly-logo.png"` to `:src="'/bdu-poly-logo.png'"` in `Navbar.vue`, `AdminLayout.vue`, and `HomePage.vue`, resolving all 5 Vitest failures in `src/router/index.test.js`.

### 5. Backend Test Updates & New Coverage
- Added `OtpHasherTest`, `EmailVerificationServiceTest`, and `EndpointRateLimiterTest`.
- Updated `AuthServiceTest`, `NotificationServiceImplTest`, `PasswordResetControllerTest`, `PasswordResetOTPServiceTest`, and `SecurityWebMvcTest`.
- Fixed pre-existing missing OAuth2 `@MockitoBean` declarations in `CategoryControllerTest` and `ItemControllerTest`.

## Verification Results
- **Frontend tests (`npm test`):** `9/9` test files, `65/65` tests passed (`6.15s`).
- **Frontend build (`npm run build`):** Passed in `2.21s` (`194` modules transformed).
- **Backend tests (`mvn test -o -Dmaven.repo.local=.m2-test-repo`):**
  - Full run: `202` passed, `0` failures, `13` errors (all in `CategoryControllerTest` & `ItemControllerTest` from pre-existing missing OAuth2 mocks).
  - Re-run after adding mocks (`-Dtest=CategoryControllerTest,ItemControllerTest`): `13/13` passed, `0` failures, `0` errors.
  - Combined verified status: **`215/215` passing**.

## Remaining External / Infrastructure Items (Manual Action)
1. **Apply DB migration:** Run `.\apply-migrations.ps1` (after backing up your SQL Server database) to apply `22_harden_otp_and_email_verification.sql`.
2. **Configure real email credentials in `.env`:** Uncomment and set `BREVO_API_KEY` + verified `EMAIL_FROM` (recommended over HTTPS port 443), or `RESEND_API_KEY` + verified domain `EMAIL_FROM`, or Gmail SMTP (`EMAIL_USERNAME` + 16-char App Password `EMAIL_PASSWORD`).
3. **Optional Google OAuth2:** Set `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in `.env` to enable Google Sign-In.
4. **Future roadmap items (not modified here):** Redesign remaining 20 views, automated SQL Server backups, Flyway/Liquibase, Spring Boot Actuator/monitoring, image resizing/CDN, distributed rate limiting (Redis) for multi-instance hosting, optional login TOTP 2FA, HttpOnly cookie JWT option, and Playwright/MailHog E2E tests.
