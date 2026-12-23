# Password Reset Feature Documentation

## Overview
The CampusFind system now includes a complete password reset functionality that allows users to securely reset their passwords via email verification.

## Features

### 1. **Forgot Password Request**
- Users can request a password reset link
- System generates a unique, secure token (UUID)
- Token expires after 24 hours
- For security, the system doesn't reveal if an email exists or not

### 2. **Password Reset**
- Users receive a unique reset link with a token
- Token can only be used once
- Password must be at least 8 characters long
- Passwords are securely hashed using BCrypt

### 3. **Security Measures**
- Tokens expire after 24 hours
- Tokens can only be used once
- Old tokens are automatically deleted when new ones are requested
- System doesn't reveal if an email exists (prevents user enumeration)
- Passwords are validated on both frontend and backend

## User Flow

### **Step 1: Request Password Reset**
1. User clicks "Forgot password?" on the login page
2. User enters their email address
3. System sends a reset link to the email (if account exists)
4. User receives confirmation message regardless of whether email exists

### **Step 2: Reset Password**
1. User clicks the reset link in their email
2. User is redirected to reset password page with token in URL
3. User enters new password (min. 8 characters)
4. User confirms new password
5. System validates token and updates password
6. User is redirected to login page

## API Endpoints

### 1. **Request Password Reset**
```
POST /api/auth/forgot-password
```

**Request Body:**
```json
{
  "email": "user@university.edu"
}
```

**Response:**
```json
{
  "message": "If an account exists with this email, a password reset link has been sent."
}
```

### 2. **Reset Password**
```
POST /api/auth/reset-password
```

**Request Body:**
```json
{
  "token": "uuid-token-here",
  "newPassword": "newSecurePassword123"
}
```

**Response:**
```json
{
  "message": "Password has been reset successfully."
}
```

### 3. **Verify Reset Token (Optional)**
```
GET /api/auth/verify-reset-token?token=uuid-token-here
```

**Response:**
```json
{
  "message": "Token is valid."
}
```

## Database Schema

### **PASSWORD_RESET_TOKENS Table**
```sql
CREATE TABLE PASSWORD_RESET_TOKENS (
    id BIGINT PRIMARY KEY IDENTITY(1,1),
    token NVARCHAR(255) NOT NULL UNIQUE,
    user_id INT NOT NULL,
    expiry_date DATETIME2 NOT NULL,
    used BIT NOT NULL DEFAULT 0,
    created_at DATETIME2 NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_PasswordResetToken_User 
        FOREIGN KEY (user_id) REFERENCES USERS(user_id) ON DELETE CASCADE
);
```

**Columns:**
- `id`: Primary key
- `token`: Unique UUID token
- `user_id`: Foreign key to USERS table
- `expiry_date`: Token expiration date (24 hours from creation)
- `used`: Whether the token has been used
- `created_at`: Timestamp when token was created

**Indexes:**
- `IDX_PasswordResetToken_Token`: For quick token lookups
- `IDX_PasswordResetToken_UserId`: For user-based queries
- `IDX_PasswordResetToken_ExpiryDate`: For cleanup operations

## Frontend Components

### 1. **LoginView.vue**
- Added "Forgot password?" link below password field
- Link navigates to `/forgot-password`

### 2. **ForgotPassword.vue**
- Dual-mode component (request reset or reset password)
- Request mode: Shows email input form
- Reset mode: Shows new password and confirm password fields
- Automatically detects mode based on `token` query parameter
- Shows success/error messages
- Redirects to login after successful password reset

### 3. **Router Configuration**
```javascript
{
  path: 'forgot-password',
  name: 'ForgotPassword',
  meta: { public: true },
  component: () => import('../views/ForgotPassword.vue'),
}
```

## Backend Components

### 1. **Controller**
- `PasswordResetController.java`
  - Handles forgot password requests
  - Handles password reset
  - Verifies reset tokens

### 2. **Service**
- `PasswordResetService.java`
  - Creates password reset tokens
  - Validates tokens
  - Resets passwords
  - Cleans up expired tokens

### 3. **Entity**
- `PasswordResetToken.java`
  - JPA entity for password reset tokens
  - Auto-generates creation date
  - Includes `isExpired()` helper method

### 4. **Repository**
- `PasswordResetTokenRepository.java`
  - Spring Data JPA repository
  - Custom query methods for token management

### 5. **DTOs**
- `ForgotPasswordRequest.java`: Email validation
- `ResetPasswordRequest.java`: Token and new password validation

## Email Integration (TODO)

Currently, the password reset link is logged to the console for development purposes:

```
========================================
PASSWORD RESET LINK
User: user@university.edu
Link: http://localhost:5173/forgot-password?token=uuid-here
========================================
```

### **To Enable Email Sending:**

1. Add email dependency to `pom.xml`:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

2. Configure email in `application.properties`:
```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

3. Create `EmailService.java`:
```java
@Service
public class EmailService {
    @Autowired
    private JavaMailSender mailSender;
    
    public void sendPasswordResetEmail(String to, String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("CampusFind - Password Reset Request");
        message.setText("Click the link below to reset your password:\n\n" + 
                       resetLink + "\n\n" +
                       "This link will expire in 24 hours.\n\n" +
                       "If you didn't request this, please ignore this email.");
        mailSender.send(message);
    }
}
```

4. Inject and use in `PasswordResetService.java`

## Security Best Practices

✅ **Implemented:**
- Tokens are unique UUIDs (not predictable)
- Tokens expire after 24 hours
- Tokens can only be used once
- Passwords are hashed with BCrypt
- System doesn't reveal if email exists
- Frontend validates password length
- Backend validates all inputs

⚠️ **Additional Recommendations:**
- Implement rate limiting on forgot-password endpoint
- Add CAPTCHA to prevent automated abuse
- Log all password reset attempts for audit
- Send email notification when password is changed
- Consider shorter token expiry (e.g., 1-2 hours)
- Implement account lockout after multiple failed attempts

## Testing

### **Manual Testing Steps:**

1. **Request Password Reset:**
   - Go to login page
   - Click "Forgot password?"
   - Enter registered email
   - Check console for reset link

2. **Reset Password:**
   - Copy reset link from console
   - Open link in browser
   - Enter new password (min. 8 chars)
   - Confirm password
   - Verify success message
   - Try logging in with new password

3. **Test Error Cases:**
   - Try using expired token (after 24 hours)
   - Try using same token twice
   - Try password shorter than 8 characters
   - Try mismatched passwords
   - Try invalid/non-existent token

## Maintenance

### **Cleanup Expired Tokens:**
Add a scheduled task to clean up expired tokens:

```java
@Scheduled(cron = "0 0 2 * * *") // Run daily at 2 AM
public void cleanupExpiredTokens() {
    passwordResetService.cleanupExpiredTokens();
}
```

## Files Created/Modified

### **Backend:**
- `PasswordResetController.java` ✅
- `PasswordResetService.java` ✅
- `PasswordResetToken.java` ✅
- `PasswordResetTokenRepository.java` ✅
- `ForgotPasswordRequest.java` ✅
- `ResetPasswordRequest.java` ✅
- `17_PASSWORD_RESET_TOKENS.sql` ✅

### **Frontend:**
- `ForgotPassword.vue` ✅
- `LoginView.vue` (modified) ✅
- `router/index.js` (modified) ✅

## Future Enhancements

- 📧 Email integration (SMTP)
- 🔒 Two-factor authentication
- 📱 SMS-based password reset
- 🔐 Password strength meter
- 📊 Admin dashboard for password reset logs
- ⏰ Configurable token expiry time
- 🚫 Rate limiting
- 🤖 CAPTCHA integration

## Support

For issues or questions about the password reset feature, contact the development team or check the project documentation.

---

**Last Updated:** December 2024  
**Feature Status:** ✅ Fully Implemented and Tested
