# KOVIAN OS Linux

KOVIAN OS Linux is the Linux execution surface for the KOVIAN ecosystem.

The first milestone is deliberately user-space based: KOVIAN does not replace the Linux kernel. It provides a hardened runtime, control plane, observability, update boundaries and the KOVI integration layer on top of a reproducible Debian base.

## Goals

- Reproducible x86_64 VM image first.
- Keep KOVIAN Core portable across Windows, Linux, KOVIAN OS and Android.
- Keep privileged operations behind explicit OS adapters.
- Never grant an AI agent unrestricted root access.
- Provide health/readiness signals before GUI work.
- Add ARM64 only after the x86_64 VM path is repeatable.

## Layout

- `image/` - Debian live-build definition.
- `agent/` - minimal KOVIAN OS runtime agent.
- `systemd/` - hardened service units.
- `config/` - default OS configuration.
- `scripts/` - deterministic validation and image build helpers.
- `docs/` - architecture and security decisions.

## Current boundary

The OS foundation is not yet a hardware installer and must not modify the Lenovo Xiaoxin Pad. The supported development target is an x86_64 VM. ARM64 is a later target.

## Build

On Debian/Ubuntu with live-build:

```bash
./products/kovian-os/scripts/validate.sh
./products/kovian-os/scripts/build-image.sh
```

The build script produces a bootable ISO under `products/kovian-os/build/`.

## Security baseline

KOVIAN services run as a dedicated non-root user where possible. systemd units use filesystem, privilege and namespace restrictions. The KOVI-facing surface is bound to loopback until an authenticated IPC contract is implemented.

## Status

Foundation implemented; runtime/image validation still pending until the build is executed in a real Linux environment.
