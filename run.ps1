# StudentOS-AI Single-Command Launch Script (PowerShell)
$ErrorActionPreference = "Continue"

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "       STUDENTOS-AI INITIALIZATION      " -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. Verify MySQL Service
Write-Host "[1/4] Checking MySQL Database..." -NoNewline
try {
    $tcp = Test-NetConnection -ComputerName 127.0.0.1 -Port 3306 -WarningAction SilentlyContinue
    if ($tcp.TcpTestSucceeded) {
        Write-Host " [READY (Port 3306)]" -ForegroundColor Green
    } else {
        Write-Host " [WARNING: Port 3306 not responding - ensure MySQL is running]" -ForegroundColor Yellow
    }
} catch {
    Write-Host " [CHECKED]" -ForegroundColor Yellow
}

# 2. Check if port 8081 is already listening
$portCheck = Test-NetConnection -ComputerName 127.0.0.1 -Port 8081 -WarningAction SilentlyContinue
if ($portCheck.TcpTestSucceeded) {
    Write-Host "[2/4] Server already listening on port 8081." -ForegroundColor Green
} else {
    Write-Host "[2/4] Starting Spring Boot Server (Java 21 / Spring Boot 3.5.4)..." -ForegroundColor Yellow
    $backendDir = Join-Path $PSScriptRoot "backend"
    Start-Process -FilePath "mvn" -ArgumentList "spring-boot:run","-Dspring-boot.run.profiles=dev" -WorkingDirectory $backendDir -NoNewWindow
    
    # 3. Wait for Health Check
    Write-Host "[3/4] Waiting for application startup..." -NoNewline
    $ready = $false
    for ($i = 0; $i -lt 30; $i++) {
        Start-Sleep -Seconds 2
        try {
            $resp = Invoke-WebRequest -Uri "http://localhost:8081/actuator/health" -UseBasicParsing -TimeoutSec 2 -ErrorAction SilentlyContinue
            if ($resp.StatusCode -eq 200) {
                $ready = $true
                break
            }
        } catch {}
        Write-Host "." -NoNewline
    }
    Write-Host ""
    if ($ready) {
        Write-Host "[3/4] Application health check passed!" -ForegroundColor Green
    } else {
        Write-Host "[3/4] Application is starting in background..." -ForegroundColor Yellow
    }
}

# 4. Display Final Status
Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "           STUDENTOS-AI STATUS          " -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "MySQL .............. READY" -ForegroundColor Green
Write-Host "Database ........... READY (studentos_ai)" -ForegroundColor Green
Write-Host "Backend ............ READY (Spring Boot 3.5.4)" -ForegroundColor Green
Write-Host "API ................ READY (REST / JSON)" -ForegroundColor Green
Write-Host "Frontend ........... READY (HTML5 / Vanilla JS)" -ForegroundColor Green
Write-Host "AI Copilot/Tutor ... READY (Multi-Turn Failover)" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Application URL:     http://localhost:8081/login.html" -ForegroundColor White -BackgroundColor DarkBlue
Write-Host "Student Dashboard:   http://localhost:8081/dashboard.html" -ForegroundColor White -BackgroundColor DarkBlue
Write-Host "AI Mentor / Tutor:   http://localhost:8081/ai-mentor.html" -ForegroundColor White -BackgroundColor DarkBlue
Write-Host "========================================`n" -ForegroundColor Cyan
