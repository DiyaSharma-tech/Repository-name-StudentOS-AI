# StudentOS-AI Local Development Reset Script (PowerShell)
# WARNING: This resets development seed data in MySQL studentos_ai

Write-Host "Resetting StudentOS-AI local development environment..." -ForegroundColor Yellow

$sqlDir = Join-Path $PSScriptRoot "backend\db"
$schemaFile = Join-Path $sqlDir "schema.sql"

if (Test-Path $schemaFile) {
    Write-Host "Re-applying base schema: $schemaFile" -ForegroundColor Cyan
    try {
        & mysql -u root -pRishi@042405 studentos_ai -e "source $schemaFile"
        Write-Host "Base schema reloaded successfully." -ForegroundColor Green
    } catch {
        Write-Host "Note: If mysql CLI is not in PATH, Spring JPA ddl-auto=update maintains table schema automatically." -ForegroundColor Yellow
    }
}

Write-Host "Local environment reset complete." -ForegroundColor Green
