# Google Sign-In - Next Steps

## Current Status ✅

### What's Working:
1. **Spring Boot OAuth2 is configured and running**
   - OAuth2 security configuration is active
   - Endpoint `/oauth2/authorization/google` returns HTTP 302 redirect to Google
   - OAuth2LoginSuccessHandler is ready to process successful logins

2. **Frontend Google Sign-In button is ready**
   - Button visible on login page with Google logo
   - Clicking redirects to: `http://localhost:8080/oauth2/authorization/google`

3. **Test compilation successful**
   - All 92 tests passing
   - Backend compiles (206 source files)
   - Frontend compiles successfully

### What's Missing:
Google OAuth2 credentials are using placeholder values:
- `client_id=your-client-id-here`
- `client_secret=your-client-secret-here`

---

## Step-by-Step Setup Guide

### 1. Create Google Cloud Project

1. Go to [Google Cloud Console](https://console.cloud.google.com)
2. Click "Select a project" → "New Project"
3. Project name: `CampusFind` (or any name you prefer)
4. Click "Create"

### 2. Enable Google+ API

1. In the left sidebar, go to **APIs & Services** → **Library**
2. Search for "Google+ API"
3. Click on it and press "Enable"

### 3. Create OAuth 2.0 Credentials

1. Go to **APIs & Services** → **Credentials**
2. Click "**+ CREATE CREDENTIALS**" → "OAuth client ID"
3. If prompted, configure the OAuth consent screen first:
   - User Type: **External**
   - App name: `CampusFind`
   - User support email: Your email
   - Developer contact: Your email
   - Click "Save and Continue"
   - Scopes: Skip (we only need profile and email which are default)
   - Test users: Add your email for testing
   - Click "Save and Continue"

4. Back to "Create OAuth client ID":
   - Application type: **Web application**
   - Name: `CampusFind Web Client`
   - Authorized JavaScript origins:
     - `http://localhost:8080`
     - `http://localhost:5173`
   - Authorized redirect URIs:
     - `http://localhost:8080/login/oauth2/code/google`
   - Click "Create"

5. **Copy your credentials:**
   - Client ID: `1234567890-abcdefghijklmnop.apps.googleusercontent.com` (example)
   - Client Secret: `GOCSPX-abcdefghijklmnopqrst` (example)

### 4. Configure Your Application

You have two options:

#### Option A: Environment Variables (Recommended for Development)

In PowerShell, set these environment variables **before starting Spring Boot**:

```powershell
$env:GOOGLE_CLIENT_ID="your-actual-client-id-here"
$env:GOOGLE_CLIENT_SECRET="your-actual-client-secret-here"
```

Then start Spring Boot:
```powershell
mvn spring-boot:run
```

#### Option B: Update application.properties

Edit `src/main/resources/application.properties` and replace the placeholder values:

```properties
spring.security.oauth2.client.registration.google.client-id=your-actual-client-id-here
spring.security.oauth2.client.registration.google.client-secret=your-actual-client-secret-here
```

**⚠️ Warning:** If you choose Option B, never commit application.properties with real credentials!

### 5. Test Google Sign-In

1. **Start the backend** (if not already running):
   ```powershell
   mvn spring-boot:run
   ```

2. **Start the frontend**:
   ```powershell
   cd frontend
   npm run dev
   ```

3. **Test the flow:**
   - Open http://localhost:5173/login
   - Click "Sign in with Google"
   - You should be redirected to Google's consent screen
   - Sign in with your Google account
   - Grant permissions
   - You'll be redirected back to CampusFind
   - Check if you're logged in (should redirect to dashboard)

---

## How Google Sign-In Works in CampusFind

### Backend Flow:

1. **User clicks button** → Frontend redirects to `/oauth2/authorization/google`
2. **Spring Security OAuth2** → Redirects to Google consent page
3. **User grants permission** → Google redirects to `/login/oauth2/code/google?code=...`
4. **Spring Security** → Exchanges code for tokens, retrieves user info
5. **OAuth2LoginSuccessHandler** → Processes the login:
   - Checks if user exists in database (by Google email)
   - If not, creates new user account with:
     - Email from Google
     - Full name from Google
     - Role: `USER`
     - Type: `EXTERNAL`
     - Random password (not used for OAuth2 users)
   - Generates JWT token
   - Redirects to: `http://localhost:5173/oauth2/callback?token=<jwt>&email=<email>`
6. **Frontend OAuth2CallbackView** → Receives token, saves to localStorage, redirects to dashboard

### Database Records:

OAuth2 users are saved in the `users` table with:
- `email`: From Google profile
- `full_name`: From Google profile
- `user_type`: `EXTERNAL` (distinguishes from local EMAIL registrations)
- `password`: Random bcrypt hash (not used)
- `email_verified`: `true`
- `role`: `USER` (can be promoted to OFFICER/ADMIN later)

---

## Troubleshooting

### "redirect_uri_mismatch" error:
- The redirect URI in Google Cloud Console must **exactly match**: `http://localhost:8080/login/oauth2/code/google`
- Check for trailing slashes, http vs https, port numbers

### "Access blocked: This app's request is invalid"
- Make sure the OAuth consent screen is configured
- Add your email as a test user (for External apps in development)

### Still getting "Authentication required":
- Make sure Spring Boot was restarted **after** setting environment variables
- Check that SecurityConfig.java has: `.requestMatchers("/oauth2/**", "/login/oauth2/**", "/api/oauth2/**").permitAll()`

### User created but can't log in:
- OAuth2 users cannot log in with email/password (they don't have a real password)
- They must always use "Sign in with Google"

---

## Current Test Coverage

✅ **92 tests passing:**
- 15 login attempt tests
- 17 email validator tests  
- 7 auth service tests
- 26 password validator tests
- 24 password strength tests
- 3 password reset controller tests

---

## Security Notes

1. **Never commit credentials** to git
2. In production, use environment variables or secrets management
3. OAuth2 users have role `USER` by default - you can manually promote them to `OFFICER` or `ADMIN` in the database
4. OAuth2 users cannot use the "Forgot Password" flow (they don't have a password)
5. The redirect URI must use HTTPS in production

---

## Files Modified for Google Sign-In

**Backend:**
- `pom.xml` - Added spring-boot-starter-oauth2-client
- `application.properties` - OAuth2 configuration
- `SecurityConfig.java` - OAuth2 login configuration
- `OAuth2LoginSuccessHandler.java` - Custom success handler (created)

**Frontend:**
- `LoginView.vue` - Added Google Sign-In button
- `OAuth2CallbackView.vue` - Token callback handler (created)
- `router/index.js` - Added /oauth2/callback route
- `stores/auth.js` - Added setTokenDirectly() method
- `services/authService.js` - Added setToken() method

**Documentation:**
- `GOOGLE_SIGNIN_SETUP_GUIDE.md` - Detailed setup guide
- `GOOGLE_OAUTH_NEXT_STEPS.md` - This file

---

## Ready to Test!

Once you complete steps 1-4 above, your Google Sign-In will be fully functional. The error "Authentication required" is now fixed - it was caused by Spring Boot not restarting to load the new SecurityConfig changes.
