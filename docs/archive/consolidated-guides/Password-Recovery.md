# Password recovery

The login page links to the password recovery flow. The backend supports a single-use reset link and an email code flow.

## Email reset link

The user enters their email address. The backend sends a link for an active account when mail delivery is configured. Reset links expire after 15 minutes and can be used once. The normal response does not disclose whether the account exists.

Configure `EMAIL_USERNAME`, `EMAIL_PASSWORD`, and optionally `EMAIL_FROM` in the backend environment. The default SMTP host is Gmail on port 587 with STARTTLS. Use an app password where required. Set `FRONTEND_BASE_URL` to the frontend URL. Keep credentials outside source control.

## Local development link

For local testing, `START.bat` enables `PASSWORD_RESET_DEV_LINK_ENABLED`. The backend returns a link only for loopback requests when this option is enabled and an active account matches. Never enable it on a shared or deployed server.

## Email code

The code flow uses the configured email service. `OTP_EXPIRY_SECONDS` controls its lifetime, with a default of 50 seconds. Verification attempts are limited. A verified code can be exchanged for a reset token.

## API routes

| Method | Route |
|---|---|
| POST | `/api/auth/forgot-password` |
| POST | `/api/auth/reset-password` |
| POST | `/api/auth/password-reset/request-otp` |
| POST | `/api/auth/password-reset/verify-otp` |
| POST | `/api/auth/password-reset/resend-otp` |
| POST | `/api/auth/password-reset/reset-with-otp` |

See [Getting Started](Getting-Started.md) for local startup and [Database Setup](Database-Setup.md) for schema instructions.
