@echo off
echo ========================================
echo BDU Lost and Found Management System
echo ========================================
echo.
echo Starting Backend (Spring Boot)...
echo Backend will run on http://localhost:8080
echo.s

start "CampusFind Backend" cmd /k "cd /d %~dp0 && set PASSWORD_RESET_DEV_LINK_ENABLED=true && mvn spring-boot:run"

timeout /t 5 /nobreak >nul

echo.
echo Starting Frontend (Vue.js)...
echo Frontend will run on http://localhost:5173
echo.

start "CampusFind Frontend" cmd /k "cd /d %~dp0frontend && npm run dev"

echo.
echo ========================================
echo Both servers are starting!
echo ========================================
echo.
echo Backend:  http://localhost:8080
echo Frontend: http://localhost:5173
echo.
echo Press any key to exit this window...
pause >nul
