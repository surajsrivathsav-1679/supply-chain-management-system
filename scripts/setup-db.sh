#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$PROJECT_DIR"

MYSQL_BIN="mysql"
if ! command -v mysql >/dev/null 2>&1 && [ -x "/usr/local/mysql/bin/mysql" ]; then
    MYSQL_BIN="/usr/local/mysql/bin/mysql"
fi

DB_USER="${1:-root}"
echo "Setting up supply_chain_db using MySQL user '$DB_USER'..."
echo "Enter MySQL password when prompted (press Enter if blank):"
"$MYSQL_BIN" -u "$DB_USER" -p < sql/schema.sql
echo "Loading sample seed data..."
"$MYSQL_BIN" -u "$DB_USER" -p < sql/seed.sql
echo "Database setup complete!"
