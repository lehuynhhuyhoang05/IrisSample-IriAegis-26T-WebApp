#!/usr/bin/env bash
# Restore a dump into the compose database, replacing existing objects.
# Stop the backend first: docker compose -f infra/compose.yaml stop backend
# Usage: bash infra/scripts/restore-db.sh backups/iriaegis-YYYYMMDD-HHmmss.dump
set -euo pipefail

file="${1:?Usage: restore-db.sh <dump-file>}"
if [ ! -f "$file" ]; then
  echo "Dump not found: $file" >&2
  exit 1
fi

script_dir="$(cd "$(dirname "$0")" && pwd)"
compose="${script_dir}/../compose.yaml"
db="$(docker compose -f "$compose" ps -q db)"
if [ -z "$db" ]; then
  echo "Database container is not running." >&2
  exit 1
fi

remote="/tmp/iriaegis-restore.dump"
trap 'docker compose -f "$compose" exec -T db rm -f "$remote" >/dev/null 2>&1 || true' EXIT

docker cp "$file" "${db}:${remote}"
docker compose -f "$compose" exec -T db pg_restore -U iriaegis -d iriaegis --clean --if-exists --no-owner "$remote"
echo "Restore finished. Start the backend again."
