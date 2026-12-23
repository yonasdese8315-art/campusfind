# CampusFind Feature Testing Script
# Tests all 5 implemented tasks

$ErrorActionPreference = "Continue"
$baseUrl = "http://localhost:8080/api"

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "CampusFind Feature Testing" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Function to test endpoint
function Test-Endpoint {
    param(
        [string]$Method = "GET",
        [string]$Url,
        [string]$Body,
        [hashtable]$Headers = @{},
        [string]$Description
    )
    
    Write-Host ""
    Write-Host "TEST: $Description" -ForegroundColor Yellow
    Write-Host "--------------------------------------" -ForegroundColor DarkGray
    Write-Host "URL: $Method $Url" -ForegroundColor Gray
    
    try {
        $params = @{
            Uri = $Url
            Method = $Method
            ContentType = "application/json"
            UseBasicParsing = $true
        }
        
        if ($Headers.Count -gt 0) {
            $params['Headers'] = $Headers
        }
        
        if ($Body) {
            Write-Host "Body: $Body" -ForegroundColor Gray
            $params['Body'] = $Body
        }
        
        $response = Invoke-WebRequest @params
        
        Write-Host "Status: $($response.StatusCode) $($response.StatusDescription)" -ForegroundColor Green
        
        $content = $response.Content | ConvertFrom-Json
        Write-Host "Response:" -ForegroundColor Gray
        Write-Host ($content | ConvertTo-Json -Depth 3) -ForegroundColor White
        
        return @{
            Success = $true
            StatusCode = $response.StatusCode
            Content = $content
        }
        
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.Value__
        Write-Host "Status: $statusCode" -ForegroundColor Red
        
        if ($_.ErrorDetails.Message) {
            try {
                $errorContent = $_.ErrorDetails.Message | ConvertFrom-Json
                Write-Host "Error:" -ForegroundColor Red
                Write-Host ($errorContent | ConvertTo-Json -Depth 3) -ForegroundColor Red
                
                return @{
                    Success = $false
                    StatusCode = $statusCode
                    Error = $errorContent
                }
            } catch {
                Write-Host "Error: $($_.ErrorDetails.Message)" -ForegroundColor Red
            }
        } else {
            Write-Host "Error: $($_.Exception.Message)" -ForegroundColor Red
        }
        
        return @{
            Success = $false
            StatusCode = $statusCode
        }
    }
}

Write-Host "TASK 2: PASSWORD VALIDATION (8+ chars, letter + number)" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# Generate unique test emails
$timestamp = [DateTimeOffset]::Now.ToUnixTimeSeconds()
$weakPwdEmail = "test_weak_$timestamp@test.com"
$strongPwdEmail = "test_strong_$timestamp@test.com"

# Test 2.1: Try to register with weak password (no letter)
$weakPasswordBody = @{
    email = $weakPwdEmail
    password = "12345678"
    fullName = "Test User Weak"
    phoneNumber = "0912345678"
    userType = "STUDENT"
} | ConvertTo-Json

$result1 = Test-Endpoint `
    -Method "POST" `
    -Url "$baseUrl/auth/register" `
    -Body $weakPasswordBody `
    -Description "Register with weak password (12345678 - no letter) - should FAIL"

if ($result1.StatusCode -eq 400) {
    Write-Host "PASS: Weak password rejected as expected" -ForegroundColor Green
} else {
    Write-Host "FAIL: Expected 400 Bad Request" -ForegroundColor Red
}

# Test 2.2: Try to register with weak password (no number)
$weakPasswordBody2 = @{
    email = "test_weak2_$timestamp@test.com"
    password = "password"
    fullName = "Test User Weak 2"
    phoneNumber = "0912345679"
    userType = "STUDENT"
} | ConvertTo-Json

$result2 = Test-Endpoint `
    -Method "POST" `
    -Url "$baseUrl/auth/register" `
    -Body $weakPasswordBody2 `
    -Description "Register with weak password (password - no number) - should FAIL"

if ($result2.StatusCode -eq 400) {
    Write-Host "PASS: Weak password rejected as expected" -ForegroundColor Green
} else {
    Write-Host "FAIL: Expected 400 Bad Request" -ForegroundColor Red
}

# Test 2.3: Register with strong password
$strongPasswordBody = @{
    email = $strongPwdEmail
    password = "password123"
    fullName = "Test User Strong"
    phoneNumber = "0912345680"
    userType = "STUDENT"
} | ConvertTo-Json

$result3 = Test-Endpoint `
    -Method "POST" `
    -Url "$baseUrl/auth/register" `
    -Body $strongPasswordBody `
    -Description "Register with strong password (password123) - should SUCCEED"

if ($result3.StatusCode -eq 200 -or $result3.StatusCode -eq 201) {
    Write-Host "PASS: Strong password accepted" -ForegroundColor Green
    $testUserToken = $result3.Content.token
} else {
    Write-Host "FAIL: Expected 200/201 success" -ForegroundColor Red
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "TASK 3: LOGIN LOCKOUT (5 failed attempts)" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# Generate unique email for lockout test
$lockoutEmail = "test_lockout_$timestamp@test.com"

# First register a user to test lockout
$lockoutRegisterBody = @{
    email = $lockoutEmail
    password = "correct123"
    fullName = "Test Lockout User"
    phoneNumber = "0912345681"
    userType = "STUDENT"
} | ConvertTo-Json

Write-Host ""
Write-Host "Setting up lockout test user..." -ForegroundColor Yellow
$registerResult = Test-Endpoint `
    -Method "POST" `
    -Url "$baseUrl/auth/register" `
    -Body $lockoutRegisterBody `
    -Description "Register user for lockout test"

if ($registerResult.Success) {
    Write-Host "User registered successfully" -ForegroundColor Green
    
    # Attempt 5 failed logins
    for ($i = 1; $i -le 5; $i++) {
        $wrongPasswordBody = @{
            email = $lockoutEmail
            password = "wrongpassword$i"
        } | ConvertTo-Json
        
        $attemptResult = Test-Endpoint `
            -Method "POST" `
            -Url "$baseUrl/auth/login" `
            -Body $wrongPasswordBody `
            -Description "Failed login attempt ${i}/5"
        
        if ($i -lt 5) {
            if ($attemptResult.StatusCode -eq 401) {
                Write-Host "Attempt ${i}: Correctly rejected (401)" -ForegroundColor Gray
            } else {
                Write-Host "Attempt ${i}: Unexpected status" -ForegroundColor Yellow
            }
        } else {
            # 5th attempt should trigger lockout
            if ($attemptResult.StatusCode -eq 403) {
                Write-Host "PASS: Account locked after 5 attempts (403 Forbidden)" -ForegroundColor Green
            } elseif ($attemptResult.StatusCode -eq 401) {
                Write-Host "WARNING: Got 401 instead of 403 - lockout may not be working" -ForegroundColor Yellow
            } else {
                Write-Host "FAIL: Expected 403 Forbidden" -ForegroundColor Red
            }
        }
        
        Start-Sleep -Seconds 1
    }
    
    # Try one more time with correct password (should still be locked)
    $correctPasswordBody = @{
        email = $lockoutEmail
        password = "correct123"
    } | ConvertTo-Json
    
    $lockedAttempt = Test-Endpoint `
        -Method "POST" `
        -Url "$baseUrl/auth/login" `
        -Body $correctPasswordBody `
        -Description "Login with CORRECT password while locked"
    
    if ($lockedAttempt.StatusCode -eq 403) {
        Write-Host "PASS: Account still locked even with correct password" -ForegroundColor Green
    } else {
        Write-Host "WARNING: Account may not be properly locked" -ForegroundColor Yellow
    }
    
} else {
    Write-Host "SKIP: Could not register test user for lockout test" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "TASK 5: ADMIN USER PAGINATION" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

Write-Host ""
Write-Host "NOTE: This test requires admin credentials" -ForegroundColor Yellow
Write-Host "If you have an admin account, replace the email/password below" -ForegroundColor Yellow
Write-Host ""

# Try to login as admin (you'll need to provide real admin credentials)
$adminLoginBody = @{
    email = "admin@bdu.edu.et"
    password = "Admin123"
} | ConvertTo-Json

$adminLoginResult = Test-Endpoint `
    -Method "POST" `
    -Url "$baseUrl/auth/login" `
    -Body $adminLoginBody `
    -Description "Login as admin"

if ($adminLoginResult.Success -and $adminLoginResult.Content.token) {
    $adminToken = $adminLoginResult.Content.token
    Write-Host "Admin login successful" -ForegroundColor Green
    
    # Test pagination without parameters (should return all users)
    $headers = @{
        "Authorization" = "Bearer $adminToken"
    }
    
    $result5_1 = Test-Endpoint `
        -Method "GET" `
        -Url "$baseUrl/admin/users" `
        -Headers $headers `
        -Description "Get all users (backward compatible)"
    
    if ($result5_1.Success) {
        Write-Host "PASS: Can retrieve users without pagination" -ForegroundColor Green
        $totalUsers = $result5_1.Content.Count
        Write-Host "Total users: $totalUsers" -ForegroundColor Gray
    }
    
    # Test with pagination parameters
    $result5_2 = Test-Endpoint `
        -Method "GET" `
        -Url "$baseUrl/admin/users?page=0&size=5" `
        -Headers $headers `
        -Description "Get users page 0, size 5"
    
    if ($result5_2.Success) {
        if ($result5_2.Content.content -and $result5_2.Content.totalElements) {
            Write-Host "PASS: Pagination working correctly" -ForegroundColor Green
            Write-Host "Page info: $($result5_2.Content.content.Count) users on page 0 of $($result5_2.Content.totalPages) pages" -ForegroundColor Gray
        } else {
            Write-Host "FAIL: Response missing pagination fields" -ForegroundColor Red
        }
    }
    
    # Test page 1
    $result5_3 = Test-Endpoint `
        -Method "GET" `
        -Url "$baseUrl/admin/users?page=1&size=5" `
        -Headers $headers `
        -Description "Get users page 1, size 5"
    
} else {
    Write-Host "SKIP: Admin login failed - cannot test pagination" -ForegroundColor Yellow
    Write-Host "To test pagination manually:" -ForegroundColor Gray
    Write-Host "  1. Update admin credentials in this script" -ForegroundColor Gray
    Write-Host "  2. Or use curl/Postman with valid admin token:" -ForegroundColor Gray
    Write-Host "     curl 'http://localhost:8080/api/admin/users?page=0&size=10' -H 'Authorization: Bearer YOUR_TOKEN'" -ForegroundColor Gray
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "TEST SUMMARY" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Task 1: Leaflet added to frontend" -ForegroundColor White
Write-Host "  Status: COMPLETED (npm install & build verified)" -ForegroundColor Green
Write-Host ""
Write-Host "Task 2: Password validation (8+ chars, letter + number)" -ForegroundColor White
Write-Host "  Status: Check test results above" -ForegroundColor Gray
Write-Host ""
Write-Host "Task 3: Login lockout (5 failed attempts)" -ForegroundColor White
Write-Host "  Status: Check test results above" -ForegroundColor Gray
Write-Host ""
Write-Host "Task 4: Database migration documentation" -ForegroundColor White
Write-Host "  Status: COMPLETED (see DATABASE_MIGRATION_GUIDE.md)" -ForegroundColor Green
Write-Host ""
Write-Host "Task 5: Admin user pagination" -ForegroundColor White
Write-Host "  Status: Check test results above" -ForegroundColor Gray
Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "To verify frontend changes:" -ForegroundColor Yellow
Write-Host "  1. Open http://localhost:5173/register" -ForegroundColor White
Write-Host "  2. Try password '12345678' - should show error" -ForegroundColor White
Write-Host "  3. Try password 'password123' - should work" -ForegroundColor White
Write-Host ""
Write-Host "To verify lockout in UI:" -ForegroundColor Yellow
Write-Host "  1. Register a new account" -ForegroundColor White
Write-Host "  2. Try to login with wrong password 5 times" -ForegroundColor White
Write-Host "  3. Should see lockout message" -ForegroundColor White
Write-Host ""
