#!/usr/bin/env bash
# Dump the compose database to a timestamped custom-format file.
# Usage: bash infra/scripts/backup-db.sh [backups]
set -euo pipefail

out_dir="${1:-backups}"
script_dir="$(cd "$(dirname "$0")" && pwd)"
compose="${script_dir}/../compose.yaml"
db="$(docker compose -f "$compose" ps -q db)"
if [ -z "$db" ]; then
  echo "Database container is not running." >&2
  exit 1
fi

mkdir -p "$out_dir"
file="${out_dir}/iriaegis-$(date +%Y%m%d-%H%M%S).dump"
remote="/tmp/iriaegis-backup.dump"
trap 'docker compose -f "$compose" exec -T db rm -f "$remote" >/dev/null 2>&1 || true' EXIT

docker compose -f "$compose" exec -T db pg_dump -U iriaegis -d iriaegis -Fc -f "$remote"
docker cp "${db}:${remote}" "$file"
if [ ! -s "$file" ]; then
  echo "Backup file is empty." >&2
  exit 1
fi
echo "$file"
