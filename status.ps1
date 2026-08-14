# StudentOS-AI Status Script (PowerShell)

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "       STUDENTOS-AI HEALTH STATUS       " -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. MySQL Port Check
$mysqlStatus = "DOWN"
$mysqlColor = "Red"
try {
    $mysql = Test-NetConnection -ComputerName 127.0.0.1 -Port 3306 -WarningAction SilentlyContinue
    if ($mysql.TcpTestSucceeded) { 
        $mysqlStatus = "ACTIVE (Port 3306)"
        $mysqlColor = "Green"
    }
} catch {}

# 2. Server Port 8081 Check
$serverStatus = "STOPPED"
$serverColor = "Red"
$serverPid = "N/A"
try {
    $conn = Get-NetTCPConnection -LocalPort 8081 -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($conn) {
        $serverStatus = "LISTENING (Port 8081)"
        $serverColor = "Green"
        $serverPid = $conn.OwningProcess
    }
} catch {}

# 3. Health Actuator Check
$healthStatus = "UNREACHABLE"
$healthColor = "Yellow"
try {
    $resp = Invoke-WebRequest -Uri "http://localhost:8081/actuator/health" -UseBasicParsing -TimeoutSec 2 -ErrorAction SilentlyContinue
    if ($resp.StatusCode -eq 200) {
        $healthJson = $resp.Content | ConvertFrom-Json
        $healthStatus = $healthJson.status
        if ($healthStatus -eq "UP") {
            $healthColor = "Green"
        }
    }
} catch {}

Write-Host "MySQL Service:       $mysqlStatus" -ForegroundColor $mysqlColor
Write-Host "Server Port (8081):  $serverStatus (PID: $serverPid)" -ForegroundColor $serverColor
Write-Host "Actuator Health:     $healthStatus" -ForegroundColor $healthColor
Write-Host "Application Root:    http://localhost:8081/login.html" -ForegroundColor White
Write-Host "========================================`n" -ForegroundColor Cyan
