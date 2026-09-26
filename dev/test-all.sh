#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
run() {
  echo "==> $*"
  "$@"
}

run bash -lc "cd '$ROOT/kovi-ai' && npm run check"
run bash -lc "cd '$ROOT/kovian-finance' && ./mvnw test"
run bash -lc "cd '$ROOT/kovian-fitness' && ./mvnw test"
run bash -lc "cd '$ROOT/kovian/dev' && test -f .env || cp .env.example .env"
run bash -lc "cd '$ROOT/kovian/dev' && docker compose --env-file .env -f docker-compose.yml config -q"
run bash -lc "cd '$ROOT/kovian/dev' && docker compose --env-file .env -f docker-compose.yml config --services | grep -E '^(postgres|redis|kovi-ai|finance|fitness|gateway|prometheus|grafana|mailpit)

echo "All local repository checks passed."
 >/dev/null"

echo "All local repository checks passed."
