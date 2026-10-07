#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
IMAGE="$ROOT/image"
BUILD="$ROOT/build"

bash "$ROOT/scripts/validate.sh"

command -v lb >/dev/null 2>&1 || {
  echo "live-build is required. Install it with: sudo apt-get update && sudo apt-get install -y live-build" >&2
  exit 2
}

command -v go >/dev/null 2>&1 || {
  echo "Go is required to compile the KOVIAN OS agent." >&2
  exit 2
}

rm -rf "$BUILD"
mkdir -p "$BUILD"

(cd "$ROOT/agent" && CGO_ENABLED=0 GOOS=linux GOARCH=amd64 go build -trimpath -ldflags="-s -w" -o "$BUILD/kovian-os-agent")

rm -rf "$IMAGE/.build"
chmod +x "$IMAGE/config/hooks/live/0100-kovian-runtime.hook.chroot"
mkdir -p "$IMAGE/config/includes.chroot/usr/lib/kovian"
cp "$BUILD/kovian-os-agent" "$IMAGE/config/includes.chroot/usr/lib/kovian/kovian-os-agent"

(cd "$IMAGE" && sh ./auto/config && sh ./auto/build)

ISO="$(find "$IMAGE" -maxdepth 1 -type f -name '*.iso' -print -quit)"
test -n "$ISO"

cp "$ISO" "$BUILD/KOVIAN-OS-amd64.iso"
sha256sum "$BUILD/KOVIAN-OS-amd64.iso" > "$BUILD/KOVIAN-OS-amd64.iso.sha256"

echo "KOVIAN OS ISO: $BUILD/KOVIAN-OS-amd64.iso"
