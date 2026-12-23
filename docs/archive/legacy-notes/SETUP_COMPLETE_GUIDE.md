# CampusFind - Complete Setup & Launch Guide

## 🎯 Project Status

### ✅ **COMPLETED:**
- Backend (Spring Boot + SQL Server) - Running on port 8080
- Database (16 tables including PASSWORD_RESET_TOKENS)
- Frontend (Vue.js) - Running on port 5173
- Authentication (JWT with refresh tokens)
- Password Reset Feature (complete with forgot password flow)
- Responsive Navigation (hamburger menu on mobile only)
- Homepage with BDU branding

### ⏳ **PENDING:**
- Campus images (5 photos needed for homepage)
- Email SMTP configuration (for password reset emails)

---

## 🚀 Quick Start (Development)

### **1. Start Backend (Spring Boot)**
```powershell
cd C:\Users\H\campusfind
mvn spring-boot:run
```

**Expected Output:**
```
Started CampusfindApplication in X.XXX seconds
Tomcat started on port(s): 8080
```

**Backend URL:** http://localhost:8080

---

### **2. Start Frontend (Vue.js)**
```powershell
cd C:\Users\H\campusfind\frontend
npm run dev
```

**Expected Output:**
```
VITE vX.X.X  ready in XXX ms
➜  Local:   http://localhost:5173/
```

**Frontend URL:** http://localhost:5173

---

### **3. Access Application**
Open browser and go to: **http://localhost:5173**

**Default Admin Account:**
- Email: `admin@bdu.edu.et`
- Password: `admin123`

**Test User Account:**
- Email: `user@bdu.edu.et`
- Password: `user123`

---

## 📸 Adding Campus Images

### **What's Needed:**
Place these 5 images in: `C:\Users\H\campusfind\frontend\public\campus\`

1. **aerial-view.jpg** ⭐ (PRIORITY - Hero background)
2. **bdu-gate.jpg**
3. **admin-building.jpg**
4. **campus-grounds.jpg**
5. **academic-building.jpg**

### **Where to Get Images:**
1. Google Maps: "Bahir Dar University Polytechnic Campus" → Photos
2. Official BDU website
3. Your own campus photos

### **File Requirements:**
- Format: `.jpg` (lowercase extension)
- Size: Under 500KB each (compress if needed)
- Resolution: 1920x1080 for aerial-view.jpg, 800x600 for others

### **Verify Images:**
```powershell
Get-ChildItem "C:\Users\H\campusfind\frontend\public\campus\*.jpg"
```

Should show all 5 images.

---

## 🗄️ Database Information

**Server:** `localhost\SQLEXPRESS`  
**Database:** `campusfind`  
**Authentication:** Windows Authentication  
**Tables:** 16 tables (including PASSWORD_RESET_TOKENS)

### **Check Database:**
```powershell
sqlcmd -S localhost -d campusfind -E -Q "SELECT COUNT(*) as TableCount FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE = 'BASE TABLE'"
```

Should return: **16 tables**

---

## 🔐 Features Overview

### **Authentication & Security:**
- ✅ JWT-based authentication
- ✅ Refresh token rotation
- ✅ Password reset with secure tokens
- ✅ Role-based access control (User, Officer, Admin)
- ✅ BCrypt password hashing

### **User Features:**
- ✅ Register account
- ✅ Login/Logout
- ✅ Forgot password flow
- ✅ Dashboard (role-based)
- ✅ Report lost items
- ✅ Report found items
- ✅ Browse items
- ✅ Claim items
- ✅ View notifications

### **Officer/Admin Features:**
- ✅ Claims management
- ✅ Item verification
- ✅ Handover management
- ✅ User management (Admin only)
- ✅ Audit logs (Admin only)

### **UI/UX:**
- ✅ Responsive design (mobile, tablet, desktop)
- ✅ Hamburger menu (mobile only ≤768px)
- ✅ BDU branding (Navy #003366, Gold #ffc107)
- ✅ Bilingual support (Amharic + English)
- ✅ Accessibility features

---

## 📱 Responsive Breakpoints

**Mobile & Tablet (≤768px):**
- Hamburger menu visible
- Stacked layout
- Touch-friendly buttons

**Laptop (769px - 1024px):**
- Horizontal navigation
- Hamburger hidden
- Optimized spacing

**Desktop (>1024px):**
- Full layout
- Hamburger hidden
- Maximum content width: 1200px

---

## 🧪 Testing the System

### **1. Test Registration:**
```
1. Go to http://localhost:5173
2. Click "Report Item" or "Login"
3. Click "Create an account"
4. Fill form with @bdu.edu.et email
5. Register successfully
```

### **2. Test Login:**
```
1. Go to login page
2. Enter credentials
3. Should redirect to dashboard
```

### **3. Test Password Reset:**
```
1. Go to login page
2. Click "Forgot password?"
3. Enter email
4. Check backend console for reset link
5. Copy link and open in browser
6. Enter new password
7. Reset successfully
8. Login with new password
```

### **4. Test Responsive Navigation:**
```
1. Open homepage
2. Resize browser window
3. At ≤768px: Hamburger menu appears
4. At >768px: Hamburger disappears, full nav shows
5. Click hamburger on mobile: Menu slides down
6. Click link: Menu closes
```

### **5. Test API Endpoints:**
```powershell
# Health check
curl http://localhost:8080/actuator/health

# Public endpoints (no auth)
curl http://localhost:8080/api/items/public

# Auth endpoints
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" -d "{\"email\":\"user@bdu.edu.et\",\"password\":\"user123\"}"
```

---

## 📂 Project Structure

```
campusfind/
├── src/main/java/com/campusfind/          # Backend (Spring Boot)
│   ├── controller/                        # REST API controllers
│   ├── service/                           # Business logic
│   ├── entity/                            # JPA entities
│   ├── repository/                        # Data access
│   ├── dto/                               # Data transfer objects
│   ├── security/                          # JWT & security config
│   └── exception/                         # Error handling
│
├── frontend/src/                          # Frontend (Vue.js)
│   ├── views/                             # Page components
│   │   ├── HomePage.vue                   # Landing page ✅
│   │   ├── LoginView.vue                  # Login ✅
│   │   ├── RegisterView.vue               # Registration ✅
│   │   ├── ForgotPassword.vue             # Password reset ✅
│   │   ├── Dashboard.vue                  # User dashboard
│   │   └── ...                            # 15+ other pages
│   │
│   ├── components/                        # Reusable components
│   ├── router/                            # Vue Router config
│   ├── stores/                            # Pinia stores (state)
│   └── services/                          # API services
│
├── frontend/public/                       # Static assets
│   ├── bdu-poly-logo.png                  # BDU logo ✅
│   └── campus/                            # Campus images
│       ├── aerial-view.jpg                # ⏳ NEEDED
│       ├── bdu-gate.jpg                   # ⏳ NEEDED
│       ├── admin-building.jpg             # ⏳ NEEDED
│       ├── campus-grounds.jpg             # ⏳ NEEDED
│       └── academic-building.jpg          # ⏳ NEEDED
│
├── database/                              # SQL scripts
│   ├── 00_COMPLETE_SETUP.sql              # Main DB setup
│   ├── 17_PASSWORD_RESET_TOKENS.sql       # Password reset table
│   └── ...                                # Other migrations
│
├── docs/                                  # Documentation
│   ├── Requirements.md
│   ├── Database-Design.md
│   ├── API-Documentation.md
│   ├── PASSWORD_RESET_FEATURE.md          # ✅ NEW
│   └── PASSWORD_RESET_FLOW.txt            # ✅ NEW
│
├── pom.xml                                # Maven dependencies
├── application.properties                 # Backend config
└── README.md                              # Project overview
```

---

## 🔧 Configuration Files

### **Backend: application.properties**
```properties
# Server
server.port=8080

# Database
spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=campusfind;encrypt=false;trustServerCertificate=true;integratedSecurity=true;
spring.datasource.driver-class-name=com.microsoft.sqlserver.jdbc.SQLServerDriver

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# JWT
app.jwt.secret=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
app.jwt.expiration=86400000
app.jwt.refresh-expiration=604800000
```

### **Frontend: vite.config.js**
```javascript
export default {
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
}
```

---

## 🐛 Troubleshooting

### **Backend won't start:**
```
❌ Port 8080 already in use
   → Check: netstat -ano | findstr :8080
   → Kill process or change port

❌ SQL Server connection failed
   → Verify SQL Server is running
   → Check Windows Authentication is enabled
   → Run: sqlcmd -S localhost -E -Q "SELECT @@VERSION"

❌ JWT secret error
   → Verify app.jwt.secret is 64 characters hex
```

### **Frontend won't start:**
```
❌ Port 5173 already in use
   → Change port in vite.config.js
   → Or kill process using port

❌ npm install fails
   → Delete node_modules and package-lock.json
   → Run: npm install again

❌ API calls fail (CORS)
   → Check backend is running on 8080
   → Verify proxy config in vite.config.js
```

### **Images not showing:**
```
❌ Hero background missing
   → Check aerial-view.jpg exists in public/campus/
   → File name must be exactly: aerial-view.jpg (lowercase)
   → Press Ctrl+F5 to clear browser cache
   → Check browser console (F12) for 404 errors
```

### **Password reset not working:**
```
❌ Token invalid/expired
   → Tokens expire in 24 hours
   → Request new reset link
   → Check backend console for reset link

❌ Email not received
   → Email is not configured yet (development mode)
   → Reset link appears in backend console
   → Copy link manually from console
```

---

## 📧 Email Configuration (TODO)

Currently, password reset links are logged to console. To enable email:

**1. Add dependency to pom.xml:**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-mail</artifactId>
</dependency>
```

**2. Configure application.properties:**
```properties
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-bdu-email@bdu.edu.et
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

**3. See documentation:** `docs/PASSWORD_RESET_FEATURE.md`

---

## 🚢 Deployment (Production)

### **Before Deployment:**
- [ ] Add all 5 campus images
- [ ] Configure email SMTP
- [ ] Change JWT secret (generate new secure key)
- [ ] Enable HTTPS
- [ ] Set strong database passwords
- [ ] Configure CORS for production domain
- [ ] Set up backup strategy
- [ ] Configure logging
- [ ] Add monitoring/analytics

### **Environment Variables (Production):**
```
DB_HOST=production-db-server
DB_NAME=campusfind
DB_USER=campusfind_user
DB_PASSWORD=strong-password-here
JWT_SECRET=new-secure-64-char-hex-key
MAIL_HOST=smtp.production.com
MAIL_USERNAME=noreply@bdu.edu.et
MAIL_PASSWORD=mail-password
```

---

## 📚 Documentation

- **API Documentation:** `docs/API-Documentation.md`
- **Database Schema:** `docs/Database-Design.md`
- **Password Reset:** `docs/PASSWORD_RESET_FEATURE.md`
- **Requirements:** `docs/Requirements.md`
- **Team Info:** `docs/Team-Responsibilities.md`

---

## 🎉 Next Steps

1. **Add Campus Images** (High Priority)
   - Get 5 photos from Google Maps or take photos
   - Save to `frontend/public/campus/`
   - Refresh browser to see images

2. **Test All Features**
   - Register new account
   - Login/Logout
   - Password reset flow
   - Responsive navigation
   - Browse items
   - Report items (after login)

3. **Customize Content**
   - Update homepage text
   - Add BDU-specific information
   - Customize email templates
   - Add more campus photos

4. **Configure Email** (For production)
   - Set up SMTP server
   - Test email sending
   - Customize email templates

5. **Deploy to Production**
   - Set up hosting
   - Configure environment
   - Deploy backend & frontend
   - Set up SSL certificate

---

## 💡 Tips

- **Development:** Use console for password reset links
- **Testing:** Use Ctrl+F5 to hard refresh and clear cache
- **Performance:** Compress images before adding
- **Security:** Never commit JWT secret or passwords to Git
- **Backup:** Regularly backup database
- **Monitoring:** Check logs for errors

---

## 🆘 Support

**Documentation:** Check `docs/` folder  
**Issues:** Review troubleshooting section above  
**Testing:** Follow testing checklist  
**Questions:** Refer to relevant documentation files

---

**🎯 Current Status:** Backend & Frontend running, waiting for campus images!

**🔥 Priority:** Add `aerial-view.jpg` to see hero background!

---

Last Updated: December 2024
