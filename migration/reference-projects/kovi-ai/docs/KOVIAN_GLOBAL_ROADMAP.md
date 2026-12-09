# KOVIAN Global Roadmap

## Strategic tracks

### Foundation
Identity, security, federation, observability, privacy, resilient jobs and governed integrations.

### KOVI Intelligence
Chat, memory, RAG, agents, provider governance and usage/cost telemetry.

### KOVI DEV
Tasks, verification, GitHub governance, approvals, sandboxing and engineering evidence.

### Project Builder
Project lifecycle, requirements, specifications, architecture plans, blueprints, repository/environment provisioning, builds, preview, staging, release, deployment, rollback and delivery.

### Commercial Platform
Multi-tenant isolation, project billing hooks, delivery packages, maintenance lifecycle, component catalog and client-facing project status.

### Domain Products
Fitness and Finance continue independently as authoritative products while exposing versioned governed contracts to KOVI.

## Completion rule

A track reaches production-ready status only when implementation, integration, security, observability, documentation, validation and operational readiness are addressed. Tests are a validation gate and are not counted as implementation scope.

## Execution order

1. Preserve ecosystem contracts and source-of-truth boundaries.
2. Make Project a first-class KOVI resource.
3. Expand KOVI DEV around Project lifecycle.
4. Add blueprint/specification/repository/environment orchestration.
5. Add evidence, preview, staging, release and rollback.
6. Add commercial delivery and maintenance.
7. Harden Fitness/Finance contracts and operational recovery.
8. Perform the final full validation suite only after implementation scope is substantially complete.


## 2026-09-21 — Commercial factory hardening

The commercial builder now treats validation as a reusable product capability rather than a project-specific script.

### Factory acceptance path

BRIEFING → SPEC → PLAN → TASK GRAPH → WORKTREES → AGENTS → BUILD → VERIFY → SECURITY → CI → PREVIEW → REVIEW PACKET → APPROVAL → STAGING → RELEASE → DEPLOY → MONITOR → MAINTAIN

### New engineering gates

- verifier-owned completion;
- durable resumable validation;
- bounded repair cycles;
- evidence-first delivery;
- customer review packet;
- stack-aware validation profiles;
- provider-neutral sandbox runtime;
- resource and cost governance;
- project isolation.

### Research-driven next implementation block

1. Persist validation runs and check results.
2. Connect failed checks to KOVI DEV repair tasks.
3. Add automatic affected-check reruns and full-gate reruns.
4. Generate review packets from project evidence.
5. Add project event correlation across agents, sandbox, CI and releases.
6. Add multi-agent reviewer council behind explicit human approval.
7. Add issue/board-driven dispatch.
8. Add Kubernetes/remote runtime providers behind the existing sandbox interface.

Implementation percentages remain independent from validation execution.
