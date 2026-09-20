#!/usr/bin/env bash
set -euo pipefail

check() {
  local name="$1" url="$2"
  echo "==> ${name}: ${url}"
  for attempt in $(seq 1 30); do
    if curl --fail --silent --show-error --max-time 3 "$url" >/dev/null; then
      return 0
    fi
    sleep 2
  done
  echo "FAILED: ${name} did not become healthy within 60s" >&2
  return 1
}

check "KOVI AI" "http://localhost:3000/health"
check "n8n" "http://localhost:5678/healthz"
check "Finance" "http://localhost:8080/actuator/health"
check "Fitness" "http://localhost:8081/actuator/health"
check "Gateway" "http://localhost:8090/health"
echo "Local KOVIAN smoke checks passed."
