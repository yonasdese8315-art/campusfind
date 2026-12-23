# 🚀 Quick Start Guide

## Start Everything (Easy Way)

**Double-click** `START.bat` in the project root folder!

This will start both backend and frontend automatically.

---

## Start Manually

### 1. Start Backend
```powershell
cd c:\Users\H\campusfind
mvn spring-boot:run
```
✅ Backend will run on: `http://localhost:8080`

### 2. Start Frontend
```powershell
cd c:\Users\H\campusfind\frontend
npm run dev
```
✅ Frontend will run on: `http://localhost:5173`

---

## 🌐 Access the Application

**Public Pages:**
- Homepage: http://localhost:5173/
- Login: http://localhost:5173/login
- Register: http://localhost:5173/register
- Browse Items: http://localhost:5173/browse

**After Login:**
- Dashboard: http://localhost:5173/dashboard
- My Reports: http://localhost:5173/dashboard/my-reports
- My Claims: http://localhost:5173/dashboard/my-claims

---

## 📝 First Time Setup

### 1. Add BDU Logo
Save your logo as:
```
c:\Users\H\campusfind\frontend\public\bdu-poly-logo.png
```

### 2. Create First User
1. Go to: http://localhost:5173/register
2. Fill in the form
3. Click "Create Account"
4. You'll be auto-logged in!

### 3. Make User an Admin (Optional)
In SQL Server Management Studio:
```sql
USE campusfind;

-- Find user ID
SELECT user_id, full_name, email FROM USERS;

-- Make user an ADMIN (role_id 3)
INSERT INTO USER_ROLES (user_id, role_id)
VALUES (1, 3);  -- Replace 1 with your user_id
```

---

## 🛠️ Common Commands

### Backend
```powershell
# Start
mvn spring-boot:run

# Clean build
mvn clean install

# Stop (Ctrl+C in the terminal)
```

### Frontend
```powershell
# Start dev server
npm run dev

# Install dependencies
npm install

# Build for production
npm run build

# Stop (Ctrl+C in the terminal)
```

---

## 🔍 Verify Everything Works

### Test Backend
```powershell
curl http://localhost:8080/api/health
```
Should return: Authentication required (this is correct!)

### Test Database
```sql
USE campusfind;
SELECT * FROM ROLES;
SELECT * FROM CATEGORIES;
```
Should show 3 roles and 6 categories.

### Test Frontend
Open: http://localhost:5173
You should see the BDU homepage!

---

## 🐛 Quick Troubleshooting

### Backend won't start
```powershell
# Check if port 8080 is in use
netstat -ano | findstr :8080

# Kill the process
taskkill /PID <process_id> /F
```

### Frontend won't start
```powershell
# Check if port 5173 is in use
netstat -ano | findstr :5173

# Kill the process
taskkill /PID <process_id> /F
```

### Database connection error
1. Make sure SQL Server is running
2. Verify "campusfind" database exists
3. Check Windows Authentication is enabled

---

## 📊 Default Data

**Roles:**
- USER
- OFFICER
- ADMIN

**Categories:**
- Electronics
- Documents
- Bags
- Keys
- Clothing
- Other

---

## 🎯 Test Features

1. ✅ Register new user
2. ✅ Login to dashboard
3. ✅ Browse items
4. ✅ Report lost item
5. ✅ Report found item
6. ✅ View notifications
7. ✅ Update profile

---

## 📚 More Info

- Full guide: `COMPLETE_SETUP_GUIDE.md`
- Project summary: `PROJECT_SUMMARY.md`
- Database guide: `DATABASE_SETUP_GUIDE.md`

---

## ⚡ That's it!

You're ready to use the **BDU Lost and Found System**!

**ባህር ዳር ዩኒቨርስቲ** - Bahir Dar University

*Wisdom at the Source of the Blue Nile* 🎓
