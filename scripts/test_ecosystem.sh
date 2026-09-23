#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORKSPACE_DIR="${KOVIAN_WORKSPACE_DIR:-$(cd "${ROOT_DIR}/.." && pwd)}"
KOVI_AI_DIR="${KOVI_AI_DIR:-${WORKSPACE_DIR}/kovi-ai}"
FITNESS_DIR="${KOVIAN_FITNESS_DIR:-${WORKSPACE_DIR}/kovian-fitness}"
FINANCE_DIR="${KOVIAN_FINANCE_DIR:-${WORKSPACE_DIR}/kovian-finance}"
RUN_INFRA=1
KEEP_INFRA=0
SKIP_KOVI=0
SKIP_FITNESS=0
SKIP_FINANCE=0

usage() {
  cat <<'EOF'
Usage: ./scripts/test_ecosystem.sh [options]

Runs the local KOVIAN homologation gates without Render.
The repositories are expected as sibling directories by default.

Options:
  --no-infra       Do not start the Docker homologation infrastructure.
  --keep-infra    Keep PostgreSQL/Redis running after the test.
  --skip-kovi     Skip KOVI AI.
  --skip-fitness  Skip KOVIAN Fitness.
  --skip-finance  Skip KOVIAN Finance.
  --help           Show this help.

Environment overrides:
  KOVIAN_WORKSPACE_DIR
  KOVI_AI_DIR
  KOVIAN_FITNESS_DIR
  KOVIAN_FINANCE_DIR
  MAVEN_BIN        Maven executable (default: mvn)
EOF
}

for arg in "$@"; do
  case "$arg" in
    --no-infra) RUN_INFRA=0 ;;
    --keep-infra) KEEP_INFRA=1 ;;
    --skip-kovi) SKIP_KOVI=1 ;;
    --skip-fitness) SKIP_FITNESS=1 ;;
    --skip-finance) SKIP_FINANCE=1 ;;
    --help) usage; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; usage >&2; exit 2 ;;
  esac
done

MAVEN_BIN="${MAVEN_BIN:-mvn}"
COMPOSE_FILE="${ROOT_DIR}/docker-compose.homologation.yml"
COMPOSE=(docker compose -f "${COMPOSE_FILE}")

cleanup() {
  local code=$?
  if [[ "$RUN_INFRA" -eq 1 && "$KEEP_INFRA" -eq 0 ]]; then
    "${COMPOSE[@]}" down >/dev/null 2>&1 || true
  fi
  exit "$code"
}
trap cleanup EXIT

need_cmd() {
  command -v "$1" >/dev/null 2>&1 || {
    echo "Missing required command: $1" >&2
    exit 10
  }
}

run_step() {
  local name="$1"; shift
  echo
  echo "==> $name"
  "$@"
}

need_cmd git
need_cmd ruby
need_cmd python3
if [[ "$SKIP_FINANCE" -eq 0 ]]; then
  need_cmd "$MAVEN_BIN"
fi

if [[ "$RUN_INFRA" -eq 1 ]]; then
  need_cmd docker
  run_step "Start homologation infrastructure" "${COMPOSE[@]}" up -d
  run_step "Wait for PostgreSQL" "${COMPOSE[@]}" exec -T postgres pg_isready -U kovian -d kovian
  run_step "Wait for Redis" "${COMPOSE[@]}" exec -T redis redis-cli ping
fi

run_step "Control Plane registry validation" ruby "${ROOT_DIR}/scripts/validate_registry.rb"
run_step "Control Plane platform validation" ruby "${ROOT_DIR}/scripts/validate_platform_foundations.rb"
run_step "Control Plane release readiness" ruby "${ROOT_DIR}/scripts/release_readiness.rb"
run_step "Control Plane governance tests" python3 -m unittest discover -s "${ROOT_DIR}/tests" -p "test_*.py"

if [[ "$SKIP_FINANCE" -eq 0 ]]; then
  [[ -d "$FINANCE_DIR" ]] || { echo "Finance repository not found: $FINANCE_DIR" >&2; exit 11; }
  run_step "Finance clean verify" bash -lc "cd \"${FINANCE_DIR}\" && DATABASE_URL=jdbc:postgresql://localhost:55432/kovian_finance DATABASE_USERNAME=kovian DATABASE_PASSWORD=kovian REDIS_URL=redis://localhost:56379 \"${MAVEN_BIN}\" -B -ntp clean verify"
fi

if [[ "$SKIP_FITNESS" -eq 0 ]]; then
  [[ -d "$FITNESS_DIR" ]] || { echo "Fitness repository not found: $FITNESS_DIR" >&2; exit 12; }
  run_step "Fitness clean verify" bash -lc "cd \"${FITNESS_DIR}\" && DB_URL=jdbc:postgresql://localhost:55432/fithub_db DB_USERNAME=kovian DB_PASSWORD=kovian REDIS_URL=redis://localhost:56379 ./mvnw -B -ntp clean verify -Dspring.profiles.active=test"
fi

if [[ "$SKIP_KOVI" -eq 0 ]]; then
  [[ -d "$KOVI_AI_DIR" ]] || { echo "KOVI AI repository not found: $KOVI_AI_DIR" >&2; exit 13; }
  need_cmd npm
  run_step "KOVI AI dependency installation" bash -lc "cd \"${KOVI_AI_DIR}\" && npm install --no-audit --no-fund"
  run_step "KOVI AI typecheck" bash -lc "cd \"${KOVI_AI_DIR}\" && npm run typecheck"
  run_step "KOVI AI lint" bash -lc "cd \"${KOVI_AI_DIR}\" && npm run lint"
  run_step "KOVI AI tests" bash -lc "cd \"${KOVI_AI_DIR}\" && npm test"
  run_step "KOVI AI build" bash -lc "cd \"${KOVI_AI_DIR}\" && npm run build"
fi

echo
echo "KOVIAN ecosystem homologation gates completed successfully."
echo "This validates build/test/contract gates; live federation requires configured credentials and running application processes."
