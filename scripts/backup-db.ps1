param([string]$OutputDirectory = "backups")
$ErrorActionPreference = "Stop"
$required = @("DB_HOST", "DB_PORT", "DB_NAME", "DB_USERNAME", "DB_PASSWORD")
foreach ($name in $required) {
    if (-not [Environment]::GetEnvironmentVariable($name)) { throw "$name is required" }
}
New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$target = Join-Path $OutputDirectory "$($env:DB_NAME)-$stamp.sql"
$env:MYSQL_PWD = $env:DB_PASSWORD
try {
    & mysqldump --host=$env:DB_HOST --port=$env:DB_PORT --user=$env:DB_USERNAME `
        --single-transaction --routines --triggers --set-gtid-purged=OFF $env:DB_NAME --result-file=$target
    if ($LASTEXITCODE -ne 0) { throw "mysqldump failed with exit code $LASTEXITCODE" }
    Write-Output (Resolve-Path $target)
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
