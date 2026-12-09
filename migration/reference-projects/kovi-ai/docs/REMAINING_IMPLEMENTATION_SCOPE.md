# KOVI AI — Remaining Implementation Scope

## Active implementation before final validation

### Product/runtime
- Complete governed agent lifecycle and approval boundaries.
- Complete controlled self-development workflow with evidence and rollback.
- Complete sandbox resource policies and production execution guardrails.
- Complete provider observability and operational dashboards.
- Complete cross-domain integration contracts with Fitness and Finance.
- Complete production secrets/configuration separation.

### Product surfaces
- Complete user/session/RBAC lifecycle where KOVI owns platform identity.
- Complete privacy export/correction/deletion workflows for KOVI-owned data.
- Complete ecosystem analytics and cross-domain intelligence without crossing domain ownership boundaries.

### Operations
- Complete staging configuration.
- Complete deployment/rollback automation.
- Complete backup/restore automation.
- Complete alerting and incident automation.
- Complete dependency/security supply-chain hardening.

## Explicitly deferred
Unit, integration, E2E, performance, penetration and release smoke testing are intentionally deferred until the implementation scope is closed.


## Commercial Project Builder remaining scope — 2026-09-21

The first Project Builder control-plane foundation is implemented. Remaining work includes:
- durable requirements-to-task orchestration;
- real isolated sandbox binding to project execution policies;
- repository provisioning/branch/worktree lifecycle;
- project-aware agent execution loop;
- preview/staging deployment adapters;
- production release/deployment/rollback runtime;
- client-facing delivery workspace;
- project-level cost dashboards and commercial billing integrations;
- reusable component/marketplace registry;
- cross-project concurrency quotas and queue fairness;
- evidence signing/retention policies;
- final end-to-end validation.

These items are distinct from the already implemented Project resource, lifecycle, requirements, artifacts, environments, releases, blueprints, usage/billing hooks and delivery package assembly.
