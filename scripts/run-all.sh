#!/usr/bin/env bash
# Runs all services locally from their built jars.
# Usage:
#   mvn clean package
#   ./scripts/run-all.sh
# Logs go to run/<service>.log; PIDs to run/<service>.pid. Stop with ./scripts/stop-all.sh
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUN_DIR="$ROOT/run"
mkdir -p "$RUN_DIR"

start() {
  local name="$1"
  local jar
  jar="$(ls "$ROOT/$name/target/"*.jar 2>/dev/null | head -n1 || true)"
  if [[ -z "$jar" ]]; then
    echo "ERROR: no jar for $name; run 'mvn clean package' first" >&2
    exit 1
  fi
  echo "Starting $name ..."
  java -jar "$jar" >"$RUN_DIR/$name.log" 2>&1 &
  echo $! >"$RUN_DIR/$name.pid"
}

start movie-service
start seat-service
start payment-service
start booking-service
# Standalone; defaults to the in-memory backend so no Redis is required.
start rate-limiter-service

echo "All services starting. Tail logs with: tail -f run/*.log"
