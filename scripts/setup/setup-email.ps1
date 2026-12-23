#!/usr/bin/env pwsh
# CampusFind - Email Configuration Setup Script
# This script helps you configure email delivery for OTP verification

Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host "  CampusFind Email Configuration Setup" -ForegroundColor Cyan
Write-Host "============================================" -ForegroundColor Cyan
Write-Host ""

Write-Host "Choose your email provider:" -ForegroundColor Yellow
Write-Host "1) Brevo API (Recommended - Uses HTTPS port 443)" -ForegroundColor Green
Write-Host "2) Resend API (Alternative - Uses HTTPS port 443)" -ForegroundColor Green
Write-Host "3) Gmail SMTP (Traditional - Requires port 587)" -ForegroundColor White
Write-Host "4) Check Current Configuration" -ForegroundColor Cyan
Write-Host "5) Test Email Connection" -ForegroundColor Magenta
Write-Host "6) Exit" -ForegroundColor Gray
Write-Host ""

$choice = Read-Host "Enter your choice (1-6)"

switch ($choice) {
    "1" {
        Write-Host ""
        Write-Host "Setting up Brevo API..." -ForegroundColor Cyan
        Write-Host ""
        Write-Host "Steps to get Brevo API Key:" -ForegroundColor Yellow
        Write-Host "1. Go to https://www.brevo.com" -ForegroundColor White
        Write-Host "2. Create a free account (300 emails/day)" -ForegroundColor White
        Write-Host "3. Navigate to: Settings → API Keys" -ForegroundColor White
        Write-Host "4. Create a new API key" -ForegroundColor White
        Write-Host "5. Copy the key" -ForegroundColor White
        Write-Host ""
        
        $apiKey = $env:BREVO_API_KEY
        if (-not $apiKey) {
            $apiKey = [Environment]::GetEnvironmentVariable("BREVO_API_KEY", "User")
        }
        if ($apiKey) {
            $replaceKey = Read-Host "A Brevo key is already configured. Replace it? (y/N)"
            if ($replaceKey -eq "y") { $apiKey = $null }
        }
        if (-not $apiKey) {
            $secureKey = Read-Host "Enter your Brevo API key" -AsSecureString
            $keyPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureKey)
            try {
                $apiKey = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($keyPointer)
            } finally {
                [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($keyPointer)
            }
        }
        if ($apiKey) { $apiKey = $apiKey.Trim() }
        if ($apiKey) {
            Write-Host "Key length: $($apiKey.Length); standard API prefix present: $($apiKey.StartsWith('xkeysib-'))" -ForegroundColor Cyan
            if ($apiKey.Length -ge 8) {
                Write-Host "Key ending for local comparison with Brevo: $($apiKey.Substring($apiKey.Length - 4))" -ForegroundColor Cyan
            }
            if ($apiKey -match '^\*+$' -or $apiKey -match '\s' -or $apiKey -match '\.\.\.') {
                Write-Host "The pasted value appears masked or incomplete. Copy the full newly generated key." -ForegroundColor Red
                return
            }
        }
        if ($apiKey -and $apiKey.StartsWith("xsmtpsib-")) {
            Write-Host "This is an SMTP key. Create an API key in Brevo and run setup again." -ForegroundColor Red
            return
        }
        if ($apiKey) {
            try {
                $null = Invoke-RestMethod -Uri "https://api.brevo.com/v3/account" -Method Get -Headers @{ "api-key" = $apiKey; "accept" = "application/json" } -TimeoutSec 20 -ErrorAction Stop
                Write-Host "Brevo verified the API key." -ForegroundColor Green
            } catch {
                $status = $null
                if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
                $details = $_.ErrorDetails.Message
                if ($details -match 'Key not found') {
                    Write-Host "Brevo reports Key not found (HTTP $status). Compare the key ending with API Keys & MCP and check its status." -ForegroundColor Red
                    Write-Host "The existing configuration was not changed." -ForegroundColor Yellow
                    return
                } elseif ($details -match 'Access denied for resource') {
                    Write-Host "The key cannot read account details. Ensure it has transactional email permission. Delivery remains unverified." -ForegroundColor Yellow
                } elseif ($status -eq 401) {
                    Write-Host "Brevo returned HTTP 401. Check the key's active status in API Keys & MCP." -ForegroundColor Red
                    Write-Host "The existing configuration was not changed." -ForegroundColor Yellow
                    return
                } elseif ($status -eq 403) {
                    Write-Host "Brevo denied the account check. Check Authorized IPs and key permissions if sending also fails." -ForegroundColor Yellow
                    $continueSetup = Read-Host "Save this key anyway and test email delivery? (y/N)"
                    if ($continueSetup -ne "y") {
                        Write-Host "The existing configuration was not changed." -ForegroundColor Yellow
                        return
                    }
                } else {
                    Write-Host "Could not verify the key with Brevo. Check your internet connection and Brevo account security settings." -ForegroundColor Red
                    Write-Host "The existing configuration was not changed." -ForegroundColor Yellow
                    return
                }
            }
        }

        $sender = (Read-Host "Enter your verified Brevo sender email").Trim()
        $validSender = $false
        try {
            $address = [System.Net.Mail.MailAddress]::new($sender)
            $validSender = $address.Address -eq $sender
        } catch { }

        if ($apiKey -and $validSender) {
            [System.Environment]::SetEnvironmentVariable("BREVO_API_KEY", $apiKey, "User")
            $env:BREVO_API_KEY = $apiKey
            [System.Environment]::SetEnvironmentVariable("EMAIL_FROM", $sender, "User")
            $env:EMAIL_FROM = $sender
            
            Write-Host ""
            Write-Host "✅ Brevo API key saved!" -ForegroundColor Green
            Write-Host ""
            Write-Host "Configuration saved to user environment variables." -ForegroundColor Green
            Write-Host "Restart your terminal or IDE for changes to take effect." -ForegroundColor Yellow
            Write-Host ""
            Write-Host "To start using it now, run:" -ForegroundColor Cyan
            Write-Host "Restart Spring Boot to load the sender configuration." -ForegroundColor White
            Write-Host ""
        } else {
            Write-Host "Setup cancelled. A Brevo key and valid sender email are required." -ForegroundColor Red
        }
    }
    
    "2" {
        Write-Host ""
        Write-Host "Setting up Resend API..." -ForegroundColor Cyan
        Write-Host ""
        Write-Host "Steps to get Resend API Key:" -ForegroundColor Yellow
        Write-Host "1. Go to https://resend.com" -ForegroundColor White
        Write-Host "2. Create a free account (100 emails/day)" -ForegroundColor White
        Write-Host "3. Navigate to API Keys section" -ForegroundColor White
        Write-Host "4. Create a new API key" -ForegroundColor White
        Write-Host "5. Copy the key" -ForegroundColor White
        Write-Host ""
        
        $apiKey = Read-Host "Enter your Resend API key"
        
        if ($apiKey) {
            [System.Environment]::SetEnvironmentVariable("RESEND_API_KEY", $apiKey, "User")
            $env:RESEND_API_KEY = $apiKey
            
            Write-Host ""
            Write-Host "✅ Resend API key saved!" -ForegroundColor Green
            Write-Host ""
            Write-Host "Configuration saved to user environment variables." -ForegroundColor Green
            Write-Host "Restart your terminal or IDE for changes to take effect." -ForegroundColor Yellow
            Write-Host ""
        } else {
            Write-Host "❌ No API key provided. Setup cancelled." -ForegroundColor Red
        }
    }
    
    "3" {
        Write-Host ""
        Write-Host "Setting up Gmail SMTP..." -ForegroundColor Cyan
        Write-Host ""
        Write-Host "Steps to get Gmail App Password:" -ForegroundColor Yellow
        Write-Host "1. Enable 2-Step Verification on your Google account" -ForegroundColor White
        Write-Host "2. Go to https://myaccount.google.com/apppasswords" -ForegroundColor White
        Write-Host "3. Create an app password (select 'Mail' and 'Other')" -ForegroundColor White
        Write-Host "4. Copy the 16-character password" -ForegroundColor White
        Write-Host ""
        
        $email = Read-Host "Enter your Gmail address"
        $password = Read-Host "Enter your App Password (16 characters)" -AsSecureString
        $passwordPlain = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($password))
        
        if ($email -and $passwordPlain) {
            [System.Environment]::SetEnvironmentVariable("EMAIL_USERNAME", $email, "User")
            [System.Environment]::SetEnvironmentVariable("EMAIL_PASSWORD", $passwordPlain, "User")
            $env:EMAIL_USERNAME = $email
            $env:EMAIL_PASSWORD = $passwordPlain
            
            Write-Host ""
            Write-Host "✅ Gmail SMTP credentials saved!" -ForegroundColor Green
            Write-Host ""
            Write-Host "Configuration saved to user environment variables." -ForegroundColor Green
            Write-Host "Restart your terminal or IDE for changes to take effect." -ForegroundColor Yellow
            Write-Host ""
            Write-Host "⚠️  Note: Gmail SMTP requires port 587 to be open." -ForegroundColor Yellow
            Write-Host "   If blocked, use Brevo or Resend instead." -ForegroundColor Yellow
            Write-Host ""
        } else {
            Write-Host "❌ Email or password not provided. Setup cancelled." -ForegroundColor Red
        }
    }
    
    "4" {
        Write-Host ""
        Write-Host "Current Email Configuration:" -ForegroundColor Cyan
        Write-Host "=============================" -ForegroundColor Cyan
        Write-Host ""
        
        $brevo = $env:BREVO_API_KEY
        $resend = $env:RESEND_API_KEY
        $sender = $env:EMAIL_FROM
        $emailUser = $env:EMAIL_USERNAME
        $emailPass = $env:EMAIL_PASSWORD
        
        if ($brevo) {
            Write-Host "✅ Brevo API: Configured" -ForegroundColor Green
        } else {
            Write-Host "❌ Brevo API: Not configured" -ForegroundColor Red
        }
        
        if ($resend) {
            Write-Host "✅ Resend API: Configured" -ForegroundColor Green
        } else {
            Write-Host "❌ Resend API: Not configured" -ForegroundColor Red
        }
        
        if ($emailUser -and $emailPass) {
            Write-Host "✅ Gmail SMTP: Configured" -ForegroundColor Green
            Write-Host "   Email: $emailUser" -ForegroundColor White
            Write-Host "   Password: " -NoNewline
            Write-Host "***************" -ForegroundColor White
        } else {
            Write-Host "❌ Gmail SMTP: Not configured" -ForegroundColor Red
        }
        
        Write-Host ""
        
        if ($brevo -and -not $sender -and -not $emailUser) {
            Write-Host "Brevo requires EMAIL_FROM or EMAIL_USERNAME." -ForegroundColor Yellow
        }
        if (($brevo -and ($sender -or $emailUser)) -or $resend -or ($emailUser -and $emailPass)) {
            Write-Host "✅ Email delivery is CONFIGURED" -ForegroundColor Green
            Write-Host "   The backend can send OTP emails." -ForegroundColor Green
        } else {
            Write-Host "❌ Email delivery is NOT CONFIGURED" -ForegroundColor Red
            Write-Host "   Configure at least one provider to enable OTP emails." -ForegroundColor Yellow
        }
        
        Write-Host ""
    }
    
    "5" {
        Write-Host ""
        Write-Host "Testing Email Connection..." -ForegroundColor Cyan
        Write-Host ""
        
        $brevo = $env:BREVO_API_KEY
        $resend = $env:RESEND_API_KEY
        $emailUser = $env:EMAIL_USERNAME
        $emailPass = $env:EMAIL_PASSWORD
        
        if (-not ($brevo -or $resend -or ($emailUser -and $emailPass))) {
            Write-Host "❌ No email provider configured!" -ForegroundColor Red
            Write-Host "   Please configure a provider first (option 1, 2, or 3)." -ForegroundColor Yellow
            Write-Host ""
            break
        }
        
        Write-Host "Starting backend to test connection..." -ForegroundColor Yellow
        Write-Host ""
        Write-Host "1. Make sure backend is running: mvn spring-boot:run" -ForegroundColor White
        Write-Host "2. Check logs for: 'Email transport active'" -ForegroundColor White
        Write-Host "3. Navigate to: http://localhost:5173/forgot-password" -ForegroundColor White
        Write-Host "4. Try sending an OTP to your email" -ForegroundColor White
        Write-Host ""
        
        Write-Host "Expected log message:" -ForegroundColor Cyan
        if ($brevo) {
            Write-Host "  Email transport active: Brevo HTTPS API (port 443)" -ForegroundColor Green
        } elseif ($resend) {
            Write-Host "  Email transport active: Resend HTTPS API (port 443)" -ForegroundColor Green
        } else {
            Write-Host "  Email transport active: SMTP smtp.gmail.com:587" -ForegroundColor Green
        }
        Write-Host ""
    }
    
    "6" {
        Write-Host ""
        Write-Host "Exiting..." -ForegroundColor Gray
        Write-Host ""
        exit
    }
    
    default {
        Write-Host ""
        Write-Host "❌ Invalid choice. Please run the script again." -ForegroundColor Red
        Write-Host ""
    }
}

Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Next Steps:" -ForegroundColor Yellow
Write-Host "1. Restart your backend: mvn spring-boot:run" -ForegroundColor White
Write-Host "2. Check logs for 'Email transport active'" -ForegroundColor White
Write-Host "3. Test at: http://localhost:5173/forgot-password" -ForegroundColor White
Write-Host ""
Write-Host "Need help? Read: OTP_EMAIL_FUNCTIONALITY_STATUS.md" -ForegroundColor Cyan
Write-Host ""
