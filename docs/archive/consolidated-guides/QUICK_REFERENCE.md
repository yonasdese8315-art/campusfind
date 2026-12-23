# ⚡ CampusFind Quick Reference

## 🌐 Access URLs

| Service | URL |
|---------|-----|
| **Frontend** | http://localhost:5173 |
| **Backend API** | http://localhost:8080 |
| **H2 Console** | (If enabled) http://localhost:8080/h2-console |

---

## ✅ Current Status

Your system is **RUNNING** right now! ✅

- **Backend:** Port 8080 ✅
- **Frontend:** Port 5173 ✅
- **Database:** SQL Server connected ✅
- **Email:** ⚠️ Placeholder (needs real API key)

---

## 🎮 What Works Now

### ✅ Fully Functional
- User Registration
- Login/Logout
- User Dashboard (modern design!)
- Browse Lost/Found Items
- Report Lost/Found Items
- Submit Claims
- Officer Review
- Admin Dashboard with Charts
- Notifications
- Profile Management

### ⚠️ Needs Real Email Config
- Password Reset (OTP)
- Google Sign-In (needs OAuth setup)

---

## 🔑 Email Configuration

You set a **placeholder** API key. To actually send emails:

### Get Real Brevo API Key (5 minutes)

1. **Visit:** https://www.brevo.com
2. **Sign up** for free account
3. **Go to:** Settings → API Keys
4. **Click:** "Generate a new API key"
5. **Copy** the key

### Configure

```powershell
# Set the REAL API key
$env:BREVO_API_KEY = "xkeysib-YOUR-REAL-KEY-HERE"

# Make it permanent
[System.Environment]::SetEnvironmentVariable("BREVO_API_KEY", "xkeysib-YOUR-REAL-KEY-HERE", "User")
```

### Restart Backend

```powershell
# 1. Find backend process
netstat -ano | findstr :8080

# 2. Kill it (replace 12345 with actual PID)
taskkill /F /PID 12345

# 3. Start again
cd c:\Users\H\campusfind
mvn spring-boot:run
```

**Wait for:** `Email transport active: Brevo HTTPS API (port 443)`

---

## 🧪 Test Account

Create your first account:

1. Go to: http://localhost:5173/register
2. Fill in details
3. Register
4. Login

**First user gets ADMIN role automatically!**

---

## 🎨 Modern Pages

These pages have the new professional design:

1. **Home** - http://localhost:5173
2. **Dashboard** - http://localhost:5173/dashboard
3. **Forgot Password** - http://localhost:5173/forgot-password

**19 other pages** still use the old design (but work perfectly!)

---

## 🛠️ Common Commands

### Check Status
```powershell
.\quick-fix.ps1
```

### Restart Backend
```powershell
# Kill existing
netstat -ano | findstr :8080
taskkill /F /PID <PID>

# Start
mvn spring-boot:run
```

### Restart Frontend
```powershell
# Kill existing
netstat -ano | findstr :5173
taskkill /F /PID <PID>

# Start
cd frontend
npm run dev
```

### View Logs
Backend logs show in the terminal where you ran `mvn spring-boot:run`

---

## 🆘 Troubleshooting

### "Port already in use"
```powershell
# Find and kill the process
netstat -ano | findstr :8080
taskkill /F /PID <PID>
```

### "Email not configured" error
You're using the placeholder. Get real Brevo API key (see above).

### "Cannot connect to database"
```powershell
# Check SQL Server
Get-Service MSSQLSERVER
Start-Service MSSQLSERVER
```

### Browser shows blank page
- Clear cache: `Ctrl + Shift + Delete`
- Or use Incognito: `Ctrl + Shift + N`

---

## 📊 Admin Panel

After logging in with admin account:

**Visit:** http://localhost:5173/admin

**Features:**
- Dashboard with charts
- User management
- Item management
- Claims review
- Handover tracking
- Category management
- Audit logs

---

## 🔐 Default Credentials

**No defaults!** You create the first account.

First registered user = Admin + Officer

Additional users = Regular users

---

## 📄 Documentation

| File | Purpose |
|------|---------|
| `START_HERE.md` | Complete setup guide |
| `QUICK_REFERENCE.md` | ← This file |
| `QUICK_FIX_COMPLETE.md` | What was fixed |
| `CURRENT_DRAWBACKS_AND_ISSUES.md` | Known issues |

---

## 🎯 Next Steps

### Today
1. ✅ ~~System is running~~
2. ✅ Test registration and login
3. ⚠️ Get real Brevo API key (optional but recommended)

### This Week
1. Configure real email
2. Test password reset
3. Add some test data
4. Explore all features

### This Month
1. Redesign remaining pages
2. Configure Google OAuth
3. Set up monitoring
4. Deploy to production

---

## 💡 Quick Tips

**Speed up development:**
- Use Incognito for clean tests
- Keep both terminals visible
- Watch backend logs for API calls
- Use browser DevTools (F12)

**Admin shortcuts:**
- First user = auto admin
- Or update database manually
- Admin can access `/admin` routes
- Can manage all items and users

**Testing features:**
- Create multiple test accounts
- Report various item types
- Test claim workflow
- Try different user roles

---

## 🎉 You're All Set!

Your CampusFind system is running at:
**http://localhost:5173**

**Everything works except:**
- Password reset (needs real email config)
- Google Sign-In (optional OAuth setup)

**Ready to use:**
✅ User registration & login
✅ Report lost/found items  
✅ Browse and search
✅ Submit claims
✅ Officer workflows
✅ Admin management
✅ Modern design on 3 pages

**Enjoy!** 🚀
