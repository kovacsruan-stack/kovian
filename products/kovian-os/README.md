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
- `agent/` - minimal KOVIAN OS runtime agent and local control protocol.
- `systemd/` - hardened service units.
- `config/` - default OS configuration.
- `scripts/` - deterministic validation and image build helpers.
- `docs/` - architecture and security decisions.

## Current boundary

The OS foundation is not yet a hardware installer and must not modify the Lenovo Xiaoxin Pad. The supported development target is an x86_64 VM. ARM64 is a later target.

## Control plane

The runtime agent now exposes a local Unix domain socket at `/run/kovian/agent.sock`. The socket is filesystem-protected and the protocol uses explicit versioning plus an allowlisted capability/action model.

Current safe actions:

- `health.read`
- `version.read`
- `checkpoint.read`
- `checkpoint.create`

Checkpoint creation is a logical, atomic state checkpoint. It is not yet a disk snapshot or automatic OS rollback.

The HTTP endpoints remain diagnostic-only and are bound to loopback.

## Build

On Debian/Ubuntu with live-build:

```bash
./products/kovian-os/scripts/validate.sh
./products/kovian-os/scripts/build-image.sh
```

The build script produces a bootable ISO under `products/kovian-os/build/`.

## Security baseline

KOVIAN services run as a dedicated non-root user where possible. systemd units use filesystem, privilege and namespace restrictions. The control socket is local-only, created with restricted permissions, and the service has no ambient or bounding capabilities.

## Status

Foundation plus first local control-plane/checkpoint layer implemented; runtime/image validation is enforced by CI before promotion.
