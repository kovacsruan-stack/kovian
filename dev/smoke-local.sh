#!/usr/bin/env bash
set -euo pipefail

check() {
  local name="$1" url="$2"
  echo "==> ${name}: ${url}"
  curl --fail --silent --show-error --max-time 10 "$url" >/dev/null
}

check "KOVI AI" "http://localhost:3000/health"
check "Finance" "http://localhost:8080/actuator/health"
check "Fitness" "http://localhost:8081/actuator/health"
check "Gateway" "http://localhost:8090/health"
echo "Local KOVIAN smoke checks passed."
