#!/usr/bin/env bash
# Stops services started by run-all.sh
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
RUN_DIR="$ROOT/run"

for pidfile in "$RUN_DIR"/*.pid; do
  [[ -e "$pidfile" ]] || continue
  pid="$(cat "$pidfile")"
  if kill -0 "$pid" 2>/dev/null; then
    echo "Stopping $(basename "$pidfile" .pid) (pid $pid)"
    kill "$pid" || true
  fi
  rm -f "$pidfile"
done
echo "Done."
