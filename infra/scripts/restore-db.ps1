# Restore a dump into the compose database, replacing existing objects.
# Stop the backend first: docker compose -f infra/compose.yaml stop backend
# Usage: pwsh infra/scripts/restore-db.ps1 -File backups/iriaegis-YYYYMMDD-HHmmss.dump
param([Parameter(Mandatory)][string]$File)

$ErrorActionPreference = 'Stop'
if (-not (Test-Path $File)) { throw "Dump not found: $File" }
$compose = "$PSScriptRoot/../compose.yaml"
$db = docker compose -f $compose ps -q db
docker cp $File "${db}:/tmp/restore.dump"
docker compose -f $compose exec -T db pg_restore -U iriaegis -d iriaegis --clean --if-exists --no-owner /tmp/restore.dump
if ($LASTEXITCODE -ne 0) { throw 'pg_restore failed' }
docker compose -f $compose exec -T db rm /tmp/restore.dump
Write-Host 'Restore finished. Start the backend again.'
