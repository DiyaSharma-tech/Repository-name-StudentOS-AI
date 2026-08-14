param(
    [Parameter(Mandatory = $true)][string]$BackupFile,
    [Parameter(Mandatory = $true)][string]$TargetDatabase,
    [switch]$ConfirmRestore
)
$ErrorActionPreference = "Stop"
if (-not $ConfirmRestore) { throw "Restore changes the target database. Re-run with -ConfirmRestore." }
if (-not (Test-Path -LiteralPath $BackupFile)) { throw "Backup file not found" }
foreach ($name in @("DB_HOST", "DB_PORT", "DB_USERNAME", "DB_PASSWORD")) {
    if (-not [Environment]::GetEnvironmentVariable($name)) { throw "$name is required" }
}
$env:MYSQL_PWD = $env:DB_PASSWORD
try {
    Get-Content -Raw -LiteralPath $BackupFile | & mysql --host=$env:DB_HOST --port=$env:DB_PORT `
        --user=$env:DB_USERNAME $TargetDatabase
    if ($LASTEXITCODE -ne 0) { throw "mysql restore failed with exit code $LASTEXITCODE" }
    Write-Output "Restore completed into $TargetDatabase. Run integrity checks before use."
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
