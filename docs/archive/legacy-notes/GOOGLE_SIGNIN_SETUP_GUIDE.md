# Google Sign-In Implementation Guide

## ✅ IMPLEMENTATION COMPLETE

All code for Google Sign-In has been implemented! You just need to configure Google OAuth2 credentials.

## What's Been Implemented

### Backend (100% Complete):
1. ✅ OAuth2 dependency added to `pom.xml`
2. ✅ OAuth2 configuration in `application.properties`
3. ✅ `OAuth2LoginSuccessHandler.java` - Handles successful Google login
4. ✅ `SecurityConfig.java` - OAuth2 endpoints enabled
5. ✅ Auto-create user accounts from Google login
6. ✅ JWT token generation for OAuth2 users
7. ✅ Email verification status from Google

### Frontend (100% Complete):
1. ✅ "Sign in with Google" button on login page
2. ✅ Google logo SVG
3. ✅ Styled button with hover effects
4. ✅ OAuth2 callback view (`OAuth2CallbackView.vue`)
5. ✅ Token handling in auth store
6. ✅ Router configuration for OAuth2 callback

## 🔧 Setup Instructions

### Step 1: Create Google Cloud Project

1. Go to [Google Cloud Console](https://console.cloud.google.com)
2. Click "Select a Project" → "New Project"
3. Enter project name: "CampusFind" or similar
4. Click "Create"

### Step 2: Enable Google+ API

1. In your project, go to "APIs & Services" → "Library"
2. Search for "Google+ API"
3. Click on it and click "Enable"

### Step 3: Create OAuth 2.0 Credentials

1. Go to "APIs & Services" → "Credentials"
2. Click "Create Credentials" → "OAuth client ID"
3. If prompted, configure OAuth consent screen:
   - User Type: External
   - App name: CampusFind
   - User support email: your-email@example.com
   - Developer contact: your-email@example.com
   - Scopes: Add `email` and `profile`
   - Test users: Add your email for testing
4. Application type: **Web application**
5. Name: "CampusFind Web"
6. Authorized redirect URIs:
   ```
   http://localhost:8080/login/oauth2/code/google
   http://localhost:8080/oauth2/authorization/google
   ```
7. Click "Create"
8. **Copy the Client ID and Client Secret** (you'll need these!)

### Step 4: Configure Your Application

#### Option A: Environment Variables (Recommended)

**Windows (PowerShell):**
```powershell
$env:GOOGLE_CLIENT_ID="your-client-id-here"
$env:GOOGLE_CLIENT_SECRET="your-client-secret-here"
```

**Linux/Mac:**
```bash
export GOOGLE_CLIENT_ID="your-client-id-here"
export GOOGLE_CLIENT_SECRET="your-client-secret-here"
```

#### Option B: Update application.properties

Edit `src/main/resources/application.properties`:

```properties
spring.security.oauth2.client.registration.google.client-id=your-actual-client-id-here
spring.security.oauth2.client.registration.google.client-secret=your-actual-client-secret-here
```

⚠️ **Never commit real credentials to Git!** Add to .gitignore if using this method.

### Step 5: Restart Application

```bash
mvn spring-boot:run
```

### Step 6: Test Google Sign-In

1. Open http://localhost:5173/login
2. You should see "Sign in with Google" button below the regular login form
3. Click the button
4. Google login page should open
5. Sign in with your Google account
6. You'll be redirected back to CampusFind dashboard
7. Your account is automatically created!

## 🎯 How It Works

### User Flow:
```
1. User clicks "Sign in with Google"
   ↓
2. Redirected to Google login page
   ↓
3. User signs in with Google
   ↓
4. Google redirects to: /login/oauth2/code/google
   ↓
5. OAuth2LoginSuccessHandler processes:
   - Extracts email, name from Google
   - Finds or creates user in database
   - Generates JWT token
   ↓
6. Redirects to frontend: /oauth2/callback?token=JWT_TOKEN
   ↓
7. OAuth2CallbackView receives token:
   - Stores token in localStorage
   - Fetches user info
   - Redirects to dashboard
```

### Backend Processing:

```java
// If user exists → Login
// If user doesn't exist → Auto-create account:
User newUser = {
    email: from Google,
    fullName: from Google,
    emailVerified: from Google,
    userType: EXTERNAL,
    accountStatus: ACTIVE,
    roles: [USER]
}
```

### Security Features:
- ✅ Email verified by Google automatically
- ✅ No password needed (OAuth2 managed)
- ✅ Account created on first sign-in
- ✅ JWT token for API authentication
- ✅ Same authorization as regular users
- ✅ Can be promoted to OFFICER/ADMIN by admin

## 🧪 Testing

### Manual Testing:

1. **First Sign-In (New User)**:
   - Click "Sign in with Google"
   - Sign in with Google account
   - Should redirect to dashboard
   - Check database: `SELECT * FROM USERS WHERE email = 'your-google-email@gmail.com'`
   - Should see new user with `USER` role

2. **Subsequent Sign-Ins (Existing User)**:
   - Click "Sign in with Google"
   - Should login immediately
   - Should redirect to dashboard

3. **Error Handling**:
   - Try with invalid/missing credentials
   - Should redirect to login with error message

### Database Verification:

```sql
-- Check OAuth2 users
SELECT user_id, full_name, email, email_verified, user_type, account_status
FROM USERS
WHERE email_verified = 1 AND password_hash = '';

-- Check user roles
SELECT u.email, r.role_name
FROM USERS u
JOIN USER_ROLES ur ON u.user_id = ur.user_id
JOIN ROLES r ON ur.role_id = r.role_id
WHERE u.email = 'your-google-email@gmail.com';
```

## 🔒 Security Considerations

### What's Protected:
- ✅ Only active accounts can sign in
- ✅ Email verification from Google trusted
- ✅ CSRF protection disabled (using JWT)
- ✅ Session management: Stateless
- ✅ Token expiry: 24 hours (configurable)

### OAuth2 User Identification:
- Google users have **empty password_hash** in database
- Cannot use regular password login
- Must use Google Sign-In to access account
- If user exists with same email, links to existing account

## 🎨 UI Appearance

The login page now shows:

```
┌─────────────────────────────┐
│   Email: [____________]     │
│   Password: [__________]    │
│   [Forgot password?]        │
│   [ Log in → ]              │
│                             │
│   ──────── OR ────────      │
│                             │
│   [🔵 Sign in with Google]  │
│                             │
│   New to CampusFind?        │
│   Create an account         │
└─────────────────────────────┘
```

## 📋 Troubleshooting

### "redirect_uri_mismatch" error:
- Check Google Console → Credentials → Your OAuth client
- Verify redirect URI exactly matches: `http://localhost:8080/login/oauth2/code/google`
- No trailing slash, correct port number

### "Client ID not found" error:
- Environment variables not set properly
- Restart terminal/IDE after setting environment variables
- Check application.properties has correct placeholder

### "Authentication failed" error:
- Check application logs for detailed error
- Verify Google API is enabled
- Check OAuth consent screen is configured

### User not created:
- Check if email is provided by Google
- Check database connection
- Check application logs for errors

### Token not received in frontend:
- Check Network tab in browser DevTools
- Verify redirect from backend has `?token=...` parameter
- Check OAuth2LoginSuccessHandler logs

## 🚀 Production Deployment

### Additional Configuration Needed:

1. **Update Redirect URIs** in Google Console:
   ```
   https://your-domain.com/login/oauth2/code/google
   https://your-domain.com/oauth2/authorization/google
   ```

2. **Update Frontend Base URL**:
   ```properties
   app.frontend.base-url=https://your-frontend-domain.com
   ```

3. **Use Secure Credentials Storage**:
   - Use environment variables or secrets manager
   - Never hardcode in application.properties for production

4. **Configure OAuth Consent Screen**:
   - Complete all required fields
   - Add privacy policy URL
   - Add terms of service URL
   - Submit for verification (if publishing publicly)

## 📊 Monitoring

### Logs to Watch:

```
INFO  OAuth2LoginSuccessHandler - OAuth2 login successful for user: example@gmail.com
INFO  OAuth2LoginSuccessHandler - Creating new user from OAuth2: example@gmail.com
ERROR OAuth2LoginSuccessHandler - Error processing OAuth2 login
```

### Metrics to Track:
- Number of OAuth2 sign-ins vs regular logins
- OAuth2 user creation rate
- Failed OAuth2 attempts
- Average OAuth2 login time

## 🎉 Summary

**Status**: ✅ FULLY IMPLEMENTED

All you need to do:
1. Create Google Cloud Project (5 minutes)
2. Get Client ID and Secret (2 minutes)
3. Set environment variables (1 minute)
4. Restart application (1 minute)
5. Test! (2 minutes)

**Total Setup Time**: ~11 minutes

The "Sign in with Google" button is now visible on your login page and ready to use once you configure the credentials!
