#!/usr/bin/env pwsh
# CampusFind Quick Fix Script - Fix Critical Issues in 10 Minutes

Write-Host "`n============================================" -ForegroundColor Green
Write-Host "  CAMPUSFIND QUICK FIX - CRITICAL ISSUES" -ForegroundColor Yellow
Write-Host "============================================`n" -ForegroundColor Green

$allFixed = $true

# Check 1: JWT Secret
Write-Host "1. Checking JWT_SECRET..." -ForegroundColor Cyan
if ($env:JWT_SECRET) {
    Write-Host "   ✅ JWT_SECRET is set" -ForegroundColor Green
} else {
    Write-Host "   ⚠️  JWT_SECRET not found, generating..." -ForegroundColor Yellow
    
    # Generate secure secret
    $bytes = New-Object byte[] 64
    [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
    $secret = [Convert]::ToBase64String($bytes)
    
    # Set for session
    $env:JWT_SECRET = $secret
    
    # Set permanently
    [System.Environment]::SetEnvironmentVariable("JWT_SECRET", $secret, "User")
    
    Write-Host "   ✅ JWT_SECRET generated and saved" -ForegroundColor Green
    Write-Host "   Secret: $secret`n" -ForegroundColor Gray
}

# Check 2: Email Configuration
Write-Host "2. Checking Email Configuration..." -ForegroundColor Cyan
$emailConfigured = $false

if ($env:BREVO_API_KEY) {
    Write-Host "   ✅ Brevo API configured" -ForegroundColor Green
    $emailConfigured = $true
} elseif ($env:RESEND_API_KEY) {
    Write-Host "   ✅ Resend API configured" -ForegroundColor Green
    $emailConfigured = $true
} elseif ($env:EMAIL_USERNAME -and $env:EMAIL_PASSWORD) {
    Write-Host "   ✅ Gmail SMTP configured" -ForegroundColor Green
    $emailConfigured = $true
} else {
    Write-Host "   ⚠️  Email NOT configured" -ForegroundColor Red
    Write-Host "   This blocks password reset functionality!" -ForegroundColor Red
    Write-Host "`n   Quick Setup Options:" -ForegroundColor Yellow
    Write-Host "   A) Brevo (Recommended - 5 minutes):" -ForegroundColor White
    Write-Host "      1. Visit: https://www.brevo.com" -ForegroundColor Gray
    Write-Host "      2. Create free account" -ForegroundColor Gray
    Write-Host "      3. Get API key from Settings → API Keys" -ForegroundColor Gray
    Write-Host "      4. Run: `$env:BREVO_API_KEY = 'your-key'" -ForegroundColor Cyan
    Write-Host "`n   B) Gmail (If you have Gmail):" -ForegroundColor White
    Write-Host "      1. Enable 2FA: https://myaccount.google.com/security" -ForegroundColor Gray
    Write-Host "      2. Get App Password: https://myaccount.google.com/apppasswords" -ForegroundColor Gray
    Write-Host "      3. Run: `$env:EMAIL_USERNAME = 'your@gmail.com'" -ForegroundColor Cyan
    Write-Host "      4. Run: `$env:EMAIL_PASSWORD = 'app-password'" -ForegroundColor Cyan
    Write-Host ""
    $allFixed = $false
}

# Check 3: Database Connection
Write-Host "3. Checking Database Connection..." -ForegroundColor Cyan
try {
    # Try to connect to SQL Server
    $testQuery = "sqlcmd -S localhost -d campusfind -Q 'SELECT 1' -h -1 2>&1"
    $result = Invoke-Expression $testQuery
    if ($LASTEXITCODE -eq 0) {
        Write-Host "   ✅ Database connection working" -ForegroundColor Green
    } else {
        Write-Host "   ⚠️  Database connection issue" -ForegroundColor Yellow
        Write-Host "   Make sure SQL Server is running" -ForegroundColor Gray
    }
} catch {
    Write-Host "   ⚠️  Could not test database connection" -ForegroundColor Yellow
}

# Check 4: Frontend Dependencies
Write-Host "4. Checking Frontend Dependencies..." -ForegroundColor Cyan
if (Test-Path "c:\Users\H\campusfind\frontend\node_modules") {
    Write-Host "   ✅ Frontend dependencies installed" -ForegroundColor Green
} else {
    Write-Host "   ⚠️  Frontend dependencies missing" -ForegroundColor Yellow
    Write-Host "   Run: cd frontend && npm install" -ForegroundColor Cyan
}

# Check 5: Backend Dependencies
Write-Host "5. Checking Backend Dependencies..." -ForegroundColor Cyan
if (Test-Path "c:\Users\H\campusfind\target") {
    Write-Host "   ✅ Backend compiled" -ForegroundColor Green
} else {
    Write-Host "   ⚠️  Backend not compiled yet" -ForegroundColor Yellow
    Write-Host "   Will compile on first run" -ForegroundColor Gray
}

# Summary
Write-Host "`n============================================" -ForegroundColor Green
Write-Host "  SUMMARY" -ForegroundColor Yellow
Write-Host "============================================`n" -ForegroundColor Green

if ($allFixed) {
    Write-Host "✅ ALL CRITICAL ISSUES FIXED!" -ForegroundColor Green
    Write-Host "`nYou can now:" -ForegroundColor Cyan
    Write-Host "1. Start Backend:  mvn spring-boot:run" -ForegroundColor White
    Write-Host "2. Start Frontend: cd frontend && npm run dev" -ForegroundColor White
    Write-Host "3. Visit: http://localhost:5173`n" -ForegroundColor White
} else {
    Write-Host "⚠️  Some issues need attention:" -ForegroundColor Yellow
    if (-not $emailConfigured) {
        Write-Host "   • Email configuration required for password reset" -ForegroundColor Red
    }
    Write-Host "`nSystem will work but some features may be limited.`n" -ForegroundColor Gray
}

Write-Host "Next Steps:" -ForegroundColor Cyan
Write-Host "• Test password reset: http://localhost:5173/forgot-password" -ForegroundColor White
Write-Host "• Configure email if skipped above" -ForegroundColor White
Write-Host "• Set up database backups (see docs)" -ForegroundColor White
Write-Host "• Review: CURRENT_DRAWBACKS_AND_ISSUES.md`n" -ForegroundColor White

Write-Host "============================================`n" -ForegroundColor Green
