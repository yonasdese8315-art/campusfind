# Test script to verify Google Sign-In OAuth2 configuration
# Run this after setting up Google OAuth2 credentials

Write-Host "`n=== Testing Google Sign-In OAuth2 Configuration ===`n" -ForegroundColor Cyan

# Test 1: Check if Spring Boot is running
Write-Host "Test 1: Checking if Spring Boot is running..." -ForegroundColor Yellow
try {
    $healthCheck = Invoke-WebRequest -Uri "http://localhost:8080/api/public/health" -UseBasicParsing -TimeoutSec 5 -ErrorAction Stop
    Write-Host "PASS: Spring Boot is running" -ForegroundColor Green
} catch {
    Write-Host "FAIL: Spring Boot is not running or not responding" -ForegroundColor Red
    Write-Host "  Start it with: mvn spring-boot:run" -ForegroundColor Yellow
    exit 1
}

# Test 2: Check OAuth2 authorization endpoint
Write-Host "`nTest 2: Checking OAuth2 authorization endpoint..." -ForegroundColor Yellow
try {
    $oauth2Response = Invoke-WebRequest -Uri "http://localhost:8080/oauth2/authorization/google" -UseBasicParsing -MaximumRedirection 0 -ErrorAction SilentlyContinue
    
    if ($oauth2Response.StatusCode -eq 302) {
        $location = $oauth2Response.Headers.Location
        Write-Host "PASS: OAuth2 endpoint returns redirect (302)" -ForegroundColor Green
        
        # Test 3: Check if real credentials are configured
        Write-Host "`nTest 3: Checking Google OAuth2 credentials..." -ForegroundColor Yellow
        if ($location -like "*client_id=your-client-id-here*") {
            Write-Host "FAIL: Still using placeholder credentials" -ForegroundColor Red
            Write-Host "  You need to set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET environment variables" -ForegroundColor Yellow
            Write-Host "  See GOOGLE_OAUTH_NEXT_STEPS.md for instructions" -ForegroundColor Yellow
        } else {
            Write-Host "PASS: Real Google credentials are configured" -ForegroundColor Green
            Write-Host "  Redirect URL: $location" -ForegroundColor Gray
            
            # Extract client_id from URL
            if ($location -match 'client_id=([^&]+)') {
                $clientId = $matches[1]
                Write-Host "  Client ID: $clientId" -ForegroundColor Gray
            }
        }
    } else {
        Write-Host "FAIL: OAuth2 endpoint returned unexpected status: $($oauth2Response.StatusCode)" -ForegroundColor Red
    }
} catch {
    Write-Host "FAIL: OAuth2 endpoint failed: $($_.Exception.Message)" -ForegroundColor Red
}

# Test 4: Check OAuth2 callback route configuration
Write-Host "`nTest 4: Checking OAuth2 callback endpoint..." -ForegroundColor Yellow
try {
    # This should return 400 or 401 (not 404) because the endpoint exists
    $callbackTest = Invoke-WebRequest -Uri "http://localhost:8080/login/oauth2/code/google" -UseBasicParsing -ErrorAction Stop
} catch {
    $statusCode = $_.Exception.Response.StatusCode.Value__
    if (($statusCode -eq 400) -or ($statusCode -eq 401) -or ($statusCode -eq 500)) {
        Write-Host "PASS: OAuth2 callback endpoint exists (returned $statusCode)" -ForegroundColor Green
    } elseif ($statusCode -eq 404) {
        Write-Host "FAIL: OAuth2 callback endpoint not found (404)" -ForegroundColor Red
    } else {
        Write-Host "INFO: OAuth2 callback endpoint returned: $statusCode" -ForegroundColor Yellow
    }
}

# Test 5: Check frontend is running
Write-Host "`nTest 5: Checking if frontend is running..." -ForegroundColor Yellow
try {
    $frontendCheck = Invoke-WebRequest -Uri "http://localhost:5173" -UseBasicParsing -TimeoutSec 5 -ErrorAction Stop
    Write-Host "PASS: Frontend is running on http://localhost:5173" -ForegroundColor Green
} catch {
    Write-Host "FAIL: Frontend is not running" -ForegroundColor Red
    Write-Host "  Start it with: cd frontend; npm run dev" -ForegroundColor Yellow
}

Write-Host "`n=== Test Summary ===" -ForegroundColor Cyan
Write-Host ""
Write-Host "If all tests passed with real credentials:"
Write-Host "  1. Open: http://localhost:5173/login"
Write-Host "  2. Click 'Sign in with Google'"
Write-Host "  3. You should see Google's consent screen"
Write-Host "  4. After signing in, you should be redirected back to CampusFind dashboard"
Write-Host ""
Write-Host "If you see placeholder credentials error:"
Write-Host "  1. Set environment variables:"
Write-Host "     Set GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET"
Write-Host "  2. Restart Spring Boot"
Write-Host ""
Write-Host "For complete setup instructions, see: GOOGLE_OAUTH_NEXT_STEPS.md"
Write-Host ""
