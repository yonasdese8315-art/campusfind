# Force Stop and Restart Spring Boot
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Force Restart Spring Boot" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# Stop all Java processes that might be Spring Boot
Write-Host "Stopping all Java processes..." -ForegroundColor Yellow

$javaProcesses = Get-Process java -ErrorAction SilentlyContinue
if ($javaProcesses) {
    foreach ($proc in $javaProcesses) {
        Write-Host "Stopping Java process PID: $($proc.Id)" -ForegroundColor Gray
        Stop-Process -Id $proc.Id -Force -ErrorAction SilentlyContinue
    }
    Start-Sleep -Seconds 3
    Write-Host "All Java processes stopped" -ForegroundColor Green
} else {
    Write-Host "No Java processes found" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Waiting 3 seconds for ports to release..." -ForegroundColor Gray
Start-Sleep -Seconds 3

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "Ready to start Spring Boot!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""
Write-Host "Now run:" -ForegroundColor Cyan
Write-Host "  mvn spring-boot:run" -ForegroundColor White
Write-Host ""
Write-Host "Or press Ctrl+C and start manually in your IDE" -ForegroundColor Gray
Write-Host ""

# Ask if user wants to start automatically
$response = Read-Host "Do you want to start Spring Boot now? (y/n)"
if ($response -eq 'y' -or $response -eq 'Y') {
    Write-Host ""
    Write-Host "Starting Spring Boot..." -ForegroundColor Cyan
    Write-Host "Press Ctrl+C to stop" -ForegroundColor Gray
    Write-Host ""
    mvn spring-boot:run
}
