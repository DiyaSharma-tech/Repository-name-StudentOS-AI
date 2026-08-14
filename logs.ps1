# StudentOS-AI Log Viewer (PowerShell)
param([int]$Lines = 100)

Write-Host "Showing last $Lines log entries..." -ForegroundColor Cyan

# Check for Spring Boot log files or recent process logs
$logDirs = @(
    Join-Path $PSScriptRoot "backend\logs",
    Join-Path $PSScriptRoot "logs"
)

$found = $false
foreach ($dir in $logDirs) {
    if (Test-Path $dir) {
        $logFile = Get-ChildItem -Path $dir -Filter "*.log" | Sort-Object LastWriteTime -Descending | Select-Object -First 1
        if ($logFile) {
            Write-Host "Reading log file: $($logFile.FullName)" -ForegroundColor Yellow
            Get-Content -Path $logFile.FullName -Tail $Lines
            $found = $true
            break
        }
    }
}

if (-not $found) {
    Write-Host "Application logs are streaming in active console. To view background task logs, check standard output." -ForegroundColor Yellow
}
