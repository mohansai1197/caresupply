#!/usr/bin/env bash
set -euo pipefail
TASK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$TASK_ROOT"
if [[ -f .data/db.env ]]; then source .data/db.env; fi
export SEED_DEMO="${SEED_DEMO:-true}"
exec mvn -Dmaven.repo.local="$TASK_ROOT/.m2" spring-boot:run
