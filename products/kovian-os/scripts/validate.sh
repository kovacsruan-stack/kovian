#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

required=(
  "$ROOT/README.md"
  "$ROOT/docs/ARCHITECTURE.md"
  "$ROOT/config/kovian-os.env"
  "$ROOT/agent/go.mod"
  "$ROOT/agent/main.go"
  "$ROOT/systemd/kovian-os-agent.service"
  "$ROOT/image/auto/config"
  "$ROOT/image/auto/build"
  "$ROOT/image/config/package-lists/kovian.list.chroot"
  "$ROOT/image/config/hooks/live/0100-kovian-runtime.hook.chroot"
)

for file in "${required[@]}"; do
  test -f "$file"
done

grep -q '127.0.0.1:8787' "$ROOT/config/kovian-os.env"
grep -q 'NoNewPrivileges=true' "$ROOT/systemd/kovian-os-agent.service"
grep -q 'ProtectSystem=strict' "$ROOT/systemd/kovian-os-agent.service"
grep -q 'CapabilityBoundingSet=' "$ROOT/systemd/kovian-os-agent.service"
grep -q -- '--architectures amd64' "$ROOT/image/auto/config"
grep -q -- 'bookworm-security' "$ROOT/image/config/hooks/live/0100-kovian-runtime.hook.chroot"
test -f "$ROOT/scripts/boot-smoke-test.sh"

if command -v go >/dev/null 2>&1; then
  (cd "$ROOT/agent" && gofmt -w main.go && go test ./...)
else
  echo "go not installed: static OS validation passed; runtime compile deferred."
fi

echo "KOVIAN OS foundation validation: PASS"
