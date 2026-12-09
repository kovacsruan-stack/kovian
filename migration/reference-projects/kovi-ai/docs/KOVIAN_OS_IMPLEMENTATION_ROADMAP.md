# KOVIAN OS Implementation Roadmap

Current estimated implementation scope: 60%

This percentage measures implementation coverage of the complete OS vision, not testing or production readiness.

## Current implementation

### Kernel-like logical layer — 85%
Identity, workspace, permissions, agents, jobs, memory, tools, approvals, events, evidence, federation and governance exist.

### Agent computer — 45%
Sandbox control plane and provider-neutral runtime contract exist. Real runtime, browser, terminal, filesystem and preview adapters remain.

### Node layer — 25%
Federation provides part of the foundation, but node identity, heartbeat, capabilities and scheduling remain.

### OS experience — 30%
KOVI commercial frontend exists, including project builder and mobile foundations. A unified desktop/application environment remains.

### Application model — 50%
Domain products and governed tools exist. A formal dual human/agent application SDK remains.

## Next implementation blocks

1. Real container sandbox provider.
2. Worktree/repository provisioner.
3. Agent terminal.
4. Agent browser.
5. Agent filesystem/workspace.
6. Node identity and registration.
7. Node heartbeat and health.
8. Capability registry.
9. Node scheduler.
10. Unified OS desktop.
11. Universal command bar.
12. Agent activity center.
13. Voice command surface.
14. Application manifest/SDK.
15. App lifecycle and permissions.
16. Cross-node execution.
17. Node marketplace/trust model.

## Completion rule

Do not mark an OS capability complete merely because a UI exists. It must have:
- domain/service contract;
- persistence where state is durable;
- authorization;
- audit/evidence where relevant;
- runtime implementation;
- failure/rollback behavior;
- validation.

Tests and final runtime verification remain a separate final phase.


## 2026-09-21 implementation checkpoint

New foundations added:
- KOVIAN OS node registry and heartbeat;
- capability discovery;
- application manifest model for human + agent interfaces;
- workload request persistence;
- governed workload scheduler/assignment;
- trusted-node requirement before workload assignment;
- OS platform tools exposed through the KOVI tool registry.

Estimated complete scope: **66%**.

The next largest gap remains actual execution: trusted node runtime adapters, automatic scheduling based on capabilities/resources, browser/terminal/filesystem providers and the unified OS experience.


## Scheduler checkpoint

Added capability-aware trusted-node selection, automatic workload assignment, heartbeat staleness handling and scheduler tools. Estimated OS implementation scope: **69%**.


## Governance lifecycle checkpoint

Added node trust governance, node suspension/revocation, workload lifecycle transitions and persisted workload execution timestamps/results/errors. Implementation scope: **72%**.


## Builder runtime checkpoint

Added governed GitHub branch/worktree provisioning, GitHub Check Runs synchronization into the CI ledger, durable project evidence recording and builder runtime tools. The control plane now has an explicit path from repository branch creation through CI/evidence ingestion. Implementation scope: **75%**.


## Builder runtime checkpoint

Added governed GitHub branch/worktree provisioning, GitHub Check Runs synchronization into the CI ledger, durable project evidence recording and builder runtime tools. The control plane now has an explicit path from repository branch creation through CI/evidence ingestion. Implementation scope: **75%**.


## Runtime and model gateway checkpoint

Implemented the first concrete Docker sandbox provider with governed resource/network/filesystem boundaries and added capability-aware multi-provider AI routing with free-first support. Implementation scope: **~80%** for KOVIAN OS.


## Execution automation checkpoint

Project execution jobs can now provision and execute through the governed sandbox when a command is supplied, persist execution commands/results, capture runtime evidence automatically, and use resource-aware OS node scheduling. Implementation scope: **~83%**.


## Security and execution hardening checkpoint

Hardened project ownership checks, sandbox policy bounds, node registration/heartbeat, workload project scoping, release/project binding, and execution command validation. Implementation scope: **~86%**.
