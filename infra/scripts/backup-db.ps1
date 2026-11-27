# Dump the compose database to a timestamped custom-format file.
# Usage: pwsh infra/scripts/backup-db.ps1 [-OutDir backups]
param([string]$OutDir = 'backups')

$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force $OutDir | Out-Null
$file = Join-Path $OutDir ("iriaegis-{0:yyyyMMdd-HHmmss}.dump" -f (Get-Date))
docker compose -f "$PSScriptRoot/../compose.yaml" exec -T db pg_dump -U iriaegis -d iriaegis -Fc > $file
if ($LASTEXITCODE -ne 0 -or (Get-Item $file).Length -eq 0) { throw 'pg_dump failed' }
Write-Host "Backup written to $file"
