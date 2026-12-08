#!/usr/bin/env bash
set -euo pipefail
TASK_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$TASK_ROOT"
if [[ -f .data/db.env ]]; then source .data/db.env; fi
export SEED_DEMO="${SEED_DEMO:-true}"
if [[ ! -f target/caresupply-0.1.0.jar ]]; then
  echo "Build the application first: mvn -Dmaven.repo.local=.m2 -DskipTests package" >&2
  exit 1
fi
exec java -jar target/caresupply-0.1.0.jar
