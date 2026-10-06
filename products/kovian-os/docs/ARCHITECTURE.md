# KOVIAN OS Linux Architecture

## 1. Layering

```
Hardware / VM
    |
Linux kernel + systemd
    |
KOVIAN OS adapters
    |
KOVIAN OS Control Plane
    |
KOVIAN Core
    |
KOVI AI / Mission Engine / Agents
    |
Domain products: Fitness / Finance / Forge 3D
```

KOVIAN Core remains platform-neutral. Linux-specific code belongs in the OS adapter/control-plane boundary.

## 2. Runtime directories

- `/usr/lib/kovian` - installed executables.
- `/etc/kovian` - immutable-by-default configuration.
- `/var/lib/kovian` - runtime state and checkpoints.
- `/var/log/kovian` - service-owned logs when journald is insufficient.

## 3. Services

### kovian-os-agent.service

Small health and runtime service. It exposes a loopback-only HTTP endpoint:

- `GET /healthz` - process health.
- `GET /readyz` - readiness of the OS foundation.
- `GET /version` - build metadata.

This endpoint is intentionally not the future KOVI control API.

### Future control plane

The next boundary will use a Unix domain socket with explicit capabilities and authenticated local callers. Network exposure is not part of the initial trust model.

## 4. Security

The service is isolated with:

- dedicated `kovian` user/group;
- `NoNewPrivileges`;
- `ProtectSystem=strict`;
- `ProtectHome=true`;
- private temporary directory;
- restricted address families;
- minimal writable paths;
- no ambient capabilities.

AI tools must never inherit root simply because the OS service is privileged.

## 5. Update model

The intended update lifecycle is:

1. Fetch signed release manifest.
2. Verify artifact and policy.
3. Stage new version.
4. Run health checks.
5. Activate transactionally.
6. Persist checkpoint.
7. Roll back automatically if health checks fail.

The first image does not implement OTA updates yet. It establishes the filesystem and service boundaries required for them.

## 6. Hardware strategy

x86_64 VM is the reference platform.

ARM64 support will be added as a separate image target after x86_64 boot and rollback validation. The Lenovo TB128FU remains untouched during this phase.
