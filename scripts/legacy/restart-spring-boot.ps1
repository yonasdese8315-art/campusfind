# Restart Spring Boot Application
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Spring Boot Restart Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Find process on port 8080
Write-Host "Checking for Spring Boot on port 8080..." -ForegroundColor Yellow

$connections = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue

if ($connections) {
    $processId = $connections[0].OwningProcess
    $process = Get-Process -Id $processId -ErrorAction SilentlyContinue
    
    if ($process) {
        Write-Host "Found Spring Boot process: PID $processId" -ForegroundColor Green
        Write-Host "Process: $($process.ProcessName)" -ForegroundColor Gray
        Write-Host ""
        Write-Host "Stopping Spring Boot..." -ForegroundColor Yellow
        
        Stop-Process -Id $processId -Force
        Start-Sleep -Seconds 2
        
        Write-Host "Process stopped successfully!" -ForegroundColor Green
    }
} else {
    Write-Host "No process found on port 8080" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "To start Spring Boot, run:" -ForegroundColor Cyan
Write-Host "  mvn spring-boot:run" -ForegroundColor White
Write-Host ""
Write-Host "Or if using IDE:" -ForegroundColor Cyan
Write-Host "  Click the green Run button" -ForegroundColor White
Write-Host "========================================" -ForegroundColor Cyan
