@echo off
echo ========================================
echo CAMPUSFIND - Get Latest Password Reset Link
echo ========================================
echo.

sqlcmd -S localhost -d campusfind -E -Q "SELECT TOP 1 'COPY THIS LINK:' as '', 'http://localhost:5173/forgot-password?token=' + token as ResetLink, 'Created:' as '', CONVERT(VARCHAR, created_at, 120) as Time FROM PASSWORD_RESET_TOKENS ORDER BY created_at DESC" -W -s" "

echo.
echo ========================================
echo Copy the link above and paste in browser
echo ========================================
pause
