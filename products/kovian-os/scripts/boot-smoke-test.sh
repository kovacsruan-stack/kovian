#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ISO="${1:-$ROOT/build/KOVIAN-OS-amd64.iso}"
TIMEOUT="${KOVIAN_OS_BOOT_TIMEOUT:-45}"

test -f "$ISO"

command -v timeout >/dev/null
command -v qemu-system-x86_64 >/dev/null

set +e
timeout "${TIMEOUT}s" qemu-system-x86_64 \
  -machine q35,accel=tcg \
  -m 1024 \
  -smp 2 \
  -cdrom "$ISO" \
  -nographic \
  -serial mon:stdio \
  -no-reboot \
  -display none \
  -boot menu=on,strict=on \
  >"$ROOT/build/boot-smoke.log" 2>&1
status=$?
set -e

if grep -Eq 'KOVIAN OS QA: PASS|KOVIAN OS|kovian-os-agent|login:|systemd|Debian GNU/Linux' "$ROOT/build/boot-smoke.log"; then
  echo "KOVIAN OS boot smoke reached guest initialization."
  exit 0
fi

if [[ $status -eq 124 ]]; then
  echo "QEMU timed out without a recognizable guest marker." >&2
else
  echo "QEMU exited with status $status without a recognizable guest marker." >&2
fi

tail -n 80 "$ROOT/build/boot-smoke.log" >&2 || true
exit 1
