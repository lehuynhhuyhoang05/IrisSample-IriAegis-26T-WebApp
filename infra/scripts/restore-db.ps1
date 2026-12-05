# Restore a dump into the compose database, replacing existing objects.
# Stop the backend first: docker compose -f infra/compose.yaml stop backend
# Usage: pwsh infra/scripts/restore-db.ps1 -File backups/iriaegis-YYYYMMDD-HHmmss.dump
param([Parameter(Mandatory)][string]$File)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path $File)) { throw "Dump not found: $File" }
$compose = "$PSScriptRoot/../compose.yaml"
$db = (docker compose -f $compose ps -q db).Trim()
if (-not $db) { throw 'Database container is not running.' }

$remote = '/tmp/iriaegis-restore.dump'
try {
    docker cp $File "${db}:${remote}"
    if ($LASTEXITCODE -ne 0) { throw 'Failed to copy dump into db container' }
    docker compose -f $compose exec -T db pg_restore -U iriaegis -d iriaegis --clean --if-exists --no-owner $remote
    if ($LASTEXITCODE -ne 0) { throw 'pg_restore failed' }
    Write-Host 'Restore finished. Start the backend again.'
} finally {
    docker compose -f $compose exec -T db rm -f $remote 2>$null | Out-Null
}
