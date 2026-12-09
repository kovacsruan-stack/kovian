# KOVIAN OS Runtime Provider Plan

The runtime provider layer is the bridge between KOVIAN OS control plane and actual execution.

## Provider contract

All providers implement:
- health;
- provision;
- execute;
- stop;
- destroy;
- capability discovery;
- evidence output;
- resource usage.

## Provider priority

### P0 — Container runtime
Use for development/preview workloads. Must enforce:
- isolated filesystem;
- bounded CPU/memory/disk;
- process limits;
- network deny-by-default;
- command allowlist;
- timeout;
- output limits;
- ephemeral cleanup.

### P1 — Kubernetes
Use for scalable multi-tenant execution once container provider contracts are proven.

### P1 — VM provider
Use for stronger isolation and full agent-computer workloads.

### P2 — Desktop/Node runtime
Use for trusted user-owned nodes.

## Security

No provider becomes authoritative over KOVIAN policy. The control plane supplies:
- environment;
- permissions;
- resource limits;
- network policy;
- filesystem policy;
- approval state.

Provider defaults may only reduce authority, never increase it.

## Agent computer progression

Sandbox → Terminal → Files → Browser → Full agent workspace.

Each capability must be independently permissioned and observable.
