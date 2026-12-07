#!/usr/bin/env bash
# Back up the Stream PostgreSQL database to a timestamped plain-SQL file.
#
# Usage:
#   bash scripts/backup.sh
#
# Optional overrides (env vars):
#   DB_NAME     (default stream)   — database to dump
#   DB_USER     (default stream)   — superuser inside the db container
#   BACKUP_DIR  (default backups)  — output directory (git-ignored)
#   KEEP        (default 7)        — how many recent backups to keep

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${PROJECT_DIR}"

DB_NAME="${DB_NAME:-stream}"
DB_USER="${DB_USER:-stream}"
BACKUP_DIR="${BACKUP_DIR:-backups}"
KEEP="${KEEP:-7}"

mkdir -p "${BACKUP_DIR}"

STAMP="$(date +%Y%m%d-%H%M%S)"
OUTFILE="${BACKUP_DIR}/${DB_NAME}-${STAMP}.sql"

# pg_dump runs inside the db container and connects over the local socket,
# where the official postgres image uses trust auth, so no password is needed.
docker compose exec -T db pg_dump -U "${DB_USER}" -d "${DB_NAME}" > "${OUTFILE}"

# Rotate: keep only the KEEP most recent backups.
count=$(find "${BACKUP_DIR}" -maxdepth 1 -name '*.sql' -print | wc -l)
if [ "${count}" -gt "${KEEP}" ]; then
    ls -1t "${BACKUP_DIR}"/*.sql | tail -n "+$((KEEP + 1))" | xargs -r rm -f
fi

echo "Backup written to ${OUTFILE}"
