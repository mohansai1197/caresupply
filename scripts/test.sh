#!/usr/bin/env bash
set -euo pipefail
TASK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$TASK_ROOT"
if [[ -f .data/db.env ]]; then source .data/db.env; fi
export TEST_DB_URL="${TEST_DB_URL:-jdbc:mysql://127.0.0.1:3317/caresupply_test}"
exec mvn -Dmaven.repo.local="$TASK_ROOT/.m2" test "$@"
