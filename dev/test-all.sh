#!/usr/bin/env bash
set -euo pipefail

KOVIAN_REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORKSPACE="$(dirname "$KOVIAN_REPO")"

require_dir() {
  local path="$1"
  if [[ ! -d "$path" ]]; then
    echo "Missing repository directory: $path" >&2
    echo "Expected sibling repositories: kovian/, kovi-ai/, kovian-finance/, kovian-fitness/" >&2
    exit 1
  fi
}

run() {
  echo "==> $*"
  "$@"
}

require_dir "$KOVIAN_REPO"
require_dir "$WORKSPACE/kovi-ai"
require_dir "$WORKSPACE/kovian-finance"
require_dir "$WORKSPACE/kovian-fitness"

run bash -lc "cd '$WORKSPACE/kovi-ai' && npm run check"
run bash -lc "cd '$WORKSPACE/kovian-finance' && ./mvnw test"
run bash -lc "cd '$WORKSPACE/kovian-fitness' && ./mvnw test"

if [[ ! -f "$KOVIAN_REPO/dev/.env" ]]; then
  echo "==> Creating dev/.env from dev/.env.example"
  cp "$KOVIAN_REPO/dev/.env.example" "$KOVIAN_REPO/dev/.env"
fi

run bash -lc "cd '$KOVIAN_REPO/dev' && docker compose --env-file .env -f docker-compose.yml config -q"

required_services=(postgres redis kovi-ai finance fitness gateway prometheus grafana mailpit)
services="$(docker compose --env-file "$KOVIAN_REPO/dev/.env" -f "$KOVIAN_REPO/dev/docker-compose.yml" config --services)"
for service in "${required_services[@]}"; do
  if ! grep -Fxq "$service" <<< "$services"; then
    echo "Missing required Compose service: $service" >&2
    exit 1
  fi
done

echo "All local repository checks passed."
