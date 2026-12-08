#!/usr/bin/env bash
# A separate MySQL instance owned entirely by this project. Never touches existing databases.
set -euo pipefail
TASK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TASK_STATE="$TASK_ROOT/.data"
TASK_MYSQL_BASE="${MYSQL_BASE:-}"
if [[ -z "$TASK_MYSQL_BASE" && -f "$TASK_STATE/mysql-base" ]]; then
  TASK_MYSQL_BASE="$(cat "$TASK_STATE/mysql-base")"
fi
if [[ -z "$TASK_MYSQL_BASE" ]]; then
  for candidate in "$(brew --prefix mysql 2>/dev/null || true)" /usr/local/mysql; do
    if [[ -x "$candidate/bin/mysqld" ]] && "$candidate/bin/mysqld" --version >/dev/null 2>&1; then
      TASK_MYSQL_BASE="$candidate"
      break
    fi
  done
fi
if [[ -z "$TASK_MYSQL_BASE" ]]; then
  echo "A working MySQL server installation is required. Set MYSQL_BASE or use Docker Compose." >&2
  exit 1
fi
TASK_SOCKET="$TASK_STATE/mysql.sock"
TASK_PORT="${MYSQL_PORT:-3317}"
mkdir -p "$TASK_STATE"
chmod 700 "$TASK_STATE"
printf '%s\n' "$TASK_MYSQL_BASE" > "$TASK_STATE/mysql-base"
if [[ ! -f "$TASK_STATE/db.env" ]]; then
  (umask 077; cat > "$TASK_STATE/db.env" <<ENV
export DB_PASSWORD=$(openssl rand -hex 24)
export MYSQL_ROOT_PASSWORD=$(openssl rand -hex 24)
export DEMO_PASSWORD=$(openssl rand -hex 10)
export DB_USER=caresupply
export DB_URL=jdbc:mysql://127.0.0.1:$TASK_PORT/caresupply
ENV
  )
fi
source "$TASK_STATE/db.env"
(umask 077; printf '[client]\nuser=root\npassword=%s\nsocket=%s\n' "$MYSQL_ROOT_PASSWORD" "$TASK_SOCKET" > "$TASK_STATE/root.cnf")
if [[ "${1:-start}" == stop ]]; then
  "$TASK_MYSQL_BASE/bin/mysqladmin" --defaults-extra-file="$TASK_STATE/root.cnf" shutdown
  exit 0
fi
if "$TASK_MYSQL_BASE/bin/mysqladmin" --defaults-extra-file="$TASK_STATE/root.cnf" ping >/dev/null 2>&1; then
  echo "Project MySQL is already running on port $TASK_PORT."
  exit 0
fi
if [[ ! -d "$TASK_STATE/mysql/mysql" ]]; then
  "$TASK_MYSQL_BASE/bin/mysqld" --no-defaults --initialize-insecure --basedir="$TASK_MYSQL_BASE" --datadir="$TASK_STATE/mysql" --log-error="$TASK_STATE/mysql-init.log"
fi
if [[ ! -f "$TASK_STATE/db-initialized" ]]; then
  nohup "$TASK_MYSQL_BASE/bin/mysqld" --no-defaults --basedir="$TASK_MYSQL_BASE" --datadir="$TASK_STATE/mysql" --socket="$TASK_SOCKET" --pid-file="$TASK_STATE/mysql.pid" --skip-networking --mysqlx=OFF --log-error="$TASK_STATE/mysql.log" >/dev/null 2>&1 &
  for n in {1..60}; do
    if "$TASK_MYSQL_BASE/bin/mysqladmin" --no-defaults --socket="$TASK_SOCKET" -u root ping >/dev/null 2>&1; then break; fi
    sleep 1
  done
  "$TASK_MYSQL_BASE/bin/mysql" --no-defaults --socket="$TASK_SOCKET" -u root <<SQL
CREATE DATABASE IF NOT EXISTS caresupply CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS caresupply_test CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER IF NOT EXISTS 'caresupply'@'localhost' IDENTIFIED BY '$DB_PASSWORD';
GRANT ALL PRIVILEGES ON caresupply.* TO 'caresupply'@'localhost';
GRANT ALL PRIVILEGES ON caresupply_test.* TO 'caresupply'@'localhost';
ALTER USER 'root'@'localhost' IDENTIFIED BY '$MYSQL_ROOT_PASSWORD';
SQL
  touch "$TASK_STATE/db-initialized"
  "$TASK_MYSQL_BASE/bin/mysqladmin" --defaults-extra-file="$TASK_STATE/root.cnf" shutdown
fi
nohup "$TASK_MYSQL_BASE/bin/mysqld" --no-defaults --basedir="$TASK_MYSQL_BASE" --datadir="$TASK_STATE/mysql" --socket="$TASK_SOCKET" --pid-file="$TASK_STATE/mysql.pid" --bind-address=127.0.0.1 --port="$TASK_PORT" --mysqlx=OFF --log-error="$TASK_STATE/mysql.log" >/dev/null 2>&1 &
for n in {1..60}; do
  if "$TASK_MYSQL_BASE/bin/mysqladmin" --defaults-extra-file="$TASK_STATE/root.cnf" ping >/dev/null 2>&1; then
    echo "Project MySQL is running on 127.0.0.1:$TASK_PORT. Credentials are in .data/db.env."
    exit 0
  fi
  sleep 1
done
echo "MySQL did not start. Inspect .data/mysql.log." >&2
exit 1
