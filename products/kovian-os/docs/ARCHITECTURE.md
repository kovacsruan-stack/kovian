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
- `/run/kovian` - ephemeral local control socket.

## 3. Services

### kovian-os-agent.service

Small health and runtime service. It exposes a loopback-only HTTP endpoint:

- `GET /healthz` - process health.
- `GET /readyz` - readiness of the OS foundation.
- `GET /version` - build metadata.

This endpoint is intentionally not the KOVI control API.

### Local Control Plane

The control plane uses a Unix domain socket at `/run/kovian/agent.sock`.

Security boundary:

1. systemd creates the dedicated `kovian` runtime identity and directory.
2. The socket is explicitly set to mode `0660`.
3. The protocol is versioned.
4. Every request has a bounded ID and an allowlisted action.
5. Payloads are size-limited and validated before execution.
6. No shell or arbitrary command action is exposed.

Current actions:

- `health.read`
- `version.read`
- `checkpoint.read`
- `checkpoint.create`

## 4. Checkpoint model

Logical checkpoints live under:

`/var/lib/kovian/checkpoints/current.json`

Checkpoint writes use a temporary file, restrictive permissions, fsync and atomic rename. This gives the control plane a durable transaction boundary without pretending that it is already a full disk snapshot.

A future rollback manager will operate above this boundary and must verify:

- release identity;
- artifact integrity;
- policy compatibility;
- checkpoint compatibility;
- post-activation health.

No destructive rollback operation is exposed yet.

## 5. Security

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

## 6. Update model

The intended update lifecycle is:

1. Fetch signed release manifest.
2. Verify artifact and policy.
3. Stage new version.
4. Run health checks.
5. Activate transactionally.
6. Persist checkpoint.
7. Roll back automatically if health checks fail.

The first image does not implement OTA updates yet. It establishes the filesystem, control and checkpoint boundaries required for them.

## 7. Hardware strategy

x86_64 VM is the reference platform.

ARM64 support will be added as a separate image target after x86_64 boot and rollback validation. The Lenovo TB128FU remains untouched during this phase.
