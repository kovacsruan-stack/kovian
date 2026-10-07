#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

required=(
  "$ROOT/README.md"
  "$ROOT/docs/ARCHITECTURE.md"
  "$ROOT/config/kovian-os.env"
  "$ROOT/agent/go.mod"
  "$ROOT/agent/main.go"
  "$ROOT/agent/protocol.go"
  "$ROOT/agent/checkpoint.go"
  "$ROOT/agent/update.go"
  "$ROOT/agent/protocol_test.go"
  "$ROOT/agent/checkpoint_test.go"
  "$ROOT/agent/update_test.go"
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
grep -q 'KOVIAN_OS_SOCKET_PATH=/run/kovian/agent.sock' "$ROOT/config/kovian-os.env"
grep -q 'RuntimeDirectory=kovian' "$ROOT/systemd/kovian-os-agent.service"
grep -q 'RuntimeDirectoryMode=0750' "$ROOT/systemd/kovian-os-agent.service"
grep -q 'NoNewPrivileges=true' "$ROOT/systemd/kovian-os-agent.service"
grep -q 'ProtectSystem=strict' "$ROOT/systemd/kovian-os-agent.service"
grep -q 'CapabilityBoundingSet=' "$ROOT/systemd/kovian-os-agent.service"
grep -q -- '--architectures amd64' "$ROOT/image/auto/config"
test -f "$ROOT/image/config/bootloaders/isolinux/isolinux.cfg"
grep -q 'timeout 50' "$ROOT/image/config/bootloaders/isolinux/isolinux.cfg"
test -f "$ROOT/scripts/boot-smoke-test.sh"

if command -v go >/dev/null 2>&1; then
  (cd "$ROOT/agent" && gofmt -w ./*.go && go test ./...)
else
  echo "go not installed: static OS validation passed; runtime compile deferred."
fi

echo "KOVIAN OS foundation validation: PASS"
