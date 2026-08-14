# StudentOS-AI Stop Script (PowerShell)
Write-Host "Stopping StudentOS-AI processes on port 8081..." -ForegroundColor Yellow

try {
    $conns = Get-NetTCPConnection -LocalPort 8081 -ErrorAction SilentlyContinue
    if ($conns) {
        $pids = $conns | Select-Object -ExpandProperty OwningProcess -Unique
        foreach ($pidToKill in $pids) {
            Write-Host "Terminating process ID $pidToKill listening on port 8081..." -ForegroundColor Cyan
            Stop-Process -Id $pidToKill -Force -ErrorAction SilentlyContinue
        }
        Write-Host "StudentOS-AI server stopped successfully." -ForegroundColor Green
    } else {
        Write-Host "No active process found listening on port 8081." -ForegroundColor Green
    }
} catch {
    Write-Host "Error while stopping server: $($_.Exception.Message)" -ForegroundColor Red
}
