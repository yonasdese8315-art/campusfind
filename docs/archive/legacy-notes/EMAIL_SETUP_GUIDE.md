# 📧 Email Setup Guide - Password Reset for Real Users

## ⚠️ Current Issue

Right now, password reset links appear in the **backend console** only. Regular users can't access this!

**Solution:** Send reset links via **EMAIL** to users.

---

## 🚀 Quick Email Setup (Choose One)

### **Option 1: Gmail (Easiest for Testing)**

#### **Step 1: Add Email Dependency**

Add this to your `pom.xml` inside the `<dependencies>` section:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

#### **Step 2: Configure Gmail**

Add this to `application.properties`:

```properties
# Email Configuration
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
spring.mail.properties.mail.smtp.starttls.required=true
```

#### **Step 3: Get Gmail App Password**

1. Go to: https://myaccount.google.com/apppasswords
2. Sign in to your Gmail account
3. Click "Create App Password"
4. Select "Mail" and "Windows Computer"
5. Click "Generate"
6. Copy the 16-character password
7. Use this in `spring.mail.password` (NOT your regular Gmail password!)

---

### **Option 2: BDU Email Server (For Production)**

If BDU has an SMTP server, use:

```properties
# BDU Email Configuration
spring.mail.host=smtp.bdu.edu.et
spring.mail.port=587
spring.mail.username=campusfind@bdu.edu.et
spring.mail.password=your-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

**Contact BDU IT department for:**
- SMTP server address
- Port number
- Email account credentials

---

### **Option 3: Outlook/Office365 (Alternative)**

```properties
# Outlook Email Configuration
spring.mail.host=smtp.office365.com
spring.mail.port=587
spring.mail.username=your-email@outlook.com
spring.mail.password=your-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

---

## 📝 Create Email Service

Create: `src/main/java/com/campusfind/service/EmailService.java`

```java
package com.campusfind.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    
    private final JavaMailSender mailSender;
    
    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }
    
    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("noreply@bdu.edu.et");
            message.setTo(toEmail);
            message.setSubject("CampusFind - Password Reset Request");
            message.setText(buildEmailContent(resetLink));
            
            mailSender.send(message);
            log.info("Password reset email sent to: {}", toEmail);
            
        } catch (Exception e) {
            log.error("Failed to send email to: {}", toEmail, e);
            // Don't throw exception - we still want to show success message to user
        }
    }
    
    private String buildEmailContent(String resetLink) {
        return "Hello,\n\n" +
               "You requested to reset your password for CampusFind.\n\n" +
               "Click the link below to reset your password:\n" +
               resetLink + "\n\n" +
               "This link will expire in 24 hours.\n\n" +
               "If you didn't request this, please ignore this email.\n\n" +
               "Best regards,\n" +
               "CampusFind Team\n" +
               "Bahir Dar University - Polytechnic Campus";
    }
}
```

---

## 🔧 Update PasswordResetService

Update the `PasswordResetService.java` to use `EmailService`:

**Find this section:**
```java
// TODO: Send actual email
// emailService.sendPasswordResetEmail(user.getEmail(), resetLink);

// For development, just log it
System.out.println("========================================");
System.out.println("PASSWORD RESET LINK");
System.out.println("User: " + user.getEmail());
System.out.println("Link: " + resetLink);
System.out.println("========================================");
```

**Replace with:**
```java
// Send email
try {
    emailService.sendPasswordResetEmail(user.getEmail(), resetLink);
} catch (Exception e) {
    log.error("Failed to send password reset email", e);
}

// Also log to console (for debugging)
log.info("Password reset requested for: {}", email);
```

**Add EmailService to constructor:**
```java
private final EmailService emailService;

public PasswordResetService(PasswordResetTokenRepository tokenRepository,
                            UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            EmailService emailService) {
    this.tokenRepository = tokenRepository;
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.emailService = emailService;
}
```

---

## ✅ Testing Email Setup

### **Test 1: Check Email Configuration**
```powershell
cd C:\Users\H\campusfind
mvn spring-boot:run
```

Look for startup log:
```
Using JavaMailSender: JavaMailSenderImpl
```

### **Test 2: Request Password Reset**
1. Go to: http://localhost:5173/forgot-password
2. Enter: your-real-email@gmail.com (use YOUR email!)
3. Click "Send Reset Link"
4. **Check your email inbox** (might be in spam folder)

### **Test 3: Verify Email Received**
- Subject: "CampusFind - Password Reset Request"
- Contains reset link
- Link works when clicked

---

## 🐛 Troubleshooting

### **Email Not Received?**

**Check 1: Spam Folder**
- Reset emails often go to spam
- Mark as "Not Spam"

**Check 2: Backend Logs**
```
ERROR: Failed to send email
```
- Check SMTP settings
- Verify email/password correct

**Check 3: Gmail App Password**
- Must use App Password, NOT regular password
- Enable 2-Step Verification first

**Check 4: Firewall**
- Port 587 must be open
- Some networks block SMTP

---

## 🎯 For Development vs Production

### **Development (Current):**
✅ Log to console (what you have now)
- Fast for testing
- No email setup needed
- Developers can see link immediately

### **Production (Real Users):**
✅ Send via email
- Users receive link in their inbox
- Professional and secure
- No access to backend needed

---

## 📋 Complete Setup Checklist

For **real users** (not developers), you need:

- [ ] Add `spring-boot-starter-mail` dependency to pom.xml
- [ ] Configure SMTP settings in application.properties
- [ ] Get email credentials (Gmail App Password or BDU email)
- [ ] Create `EmailService.java`
- [ ] Update `PasswordResetService.java` to use EmailService
- [ ] Test with real email
- [ ] Check spam folder
- [ ] Verify link works

---

## 💡 Recommendation

**For Now (Development):**
Keep console logging - it's faster for testing

**Before Production:**
Set up email - required for real users

**Best of Both:**
Do BOTH - send email AND log to console (for debugging)

---

## 🆘 Need Help?

**Option 1: Use Gmail (Simplest)**
1. Add dependency to pom.xml
2. Get Gmail App Password
3. Add config to application.properties
4. Create EmailService.java
5. Update PasswordResetService.java

**Option 2: Wait for BDU IT**
Contact BDU IT department for:
- SMTP server details
- Email account for campusfind@bdu.edu.et

**Option 3: Use Development Mode**
Keep current setup (console logging) until ready for production

---

## ✨ What Real Users See (After Email Setup)

1. User clicks "Forgot password?"
2. User enters email: john@bdu.edu.et
3. User clicks "Send Reset Link"
4. User sees: "If an account exists, reset link has been sent"
5. **User checks email inbox** ✉️
6. User clicks link in email
7. User enters new password
8. User logs in successfully!

**No database access needed!**  
**No backend console needed!**  
**Just email!** 📧

---

Last Updated: December 2024
