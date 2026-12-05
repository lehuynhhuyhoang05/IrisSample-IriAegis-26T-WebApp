# Dump the compose database to a timestamped custom-format file.
# Uses docker cp instead of shell stdout redirection so Windows PowerShell 5.1 never corrupts binary bytes.
# Usage: pwsh infra/scripts/backup-db.ps1 [-OutDir backups]
param([string]$OutDir = 'backups')

$ErrorActionPreference = 'Stop'
$compose = "$PSScriptRoot/../compose.yaml"
$db = (docker compose -f $compose ps -q db).Trim()
if (-not $db) { throw 'Database container is not running.' }

New-Item -ItemType Directory -Force $OutDir | Out-Null
$file = Join-Path $OutDir ("iriaegis-{0:yyyyMMdd-HHmmss}.dump" -f (Get-Date))
$remote = '/tmp/iriaegis-backup.dump'

try {
    docker compose -f $compose exec -T db pg_dump -U iriaegis -d iriaegis -Fc -f $remote
    if ($LASTEXITCODE -ne 0) { throw 'pg_dump failed' }
    docker cp "${db}:${remote}" $file
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $file) -or (Get-Item $file).Length -eq 0) {
        throw 'Failed to copy dump file from db container'
    }
    Write-Host "Backup written to $file"
} finally {
    docker compose -f $compose exec -T db rm -f $remote 2>$null | Out-Null
}
