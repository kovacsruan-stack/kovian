# Ecosystem Completion Roadmap

## Control plane
- [x] Central KOVIAN repository
- [x] Product registry
- [x] Repository registry
- [x] Integration registry
- [x] Capability ownership
- [x] Canonical contract registry
- [x] Automated repository health sync
- [x] Cross-repo CI health snapshot
- [x] Release matrix validator and artifact gate
- [x] Release matrix requires successful CI for the exact current validation-branch head
- [x] Release evidence artifact retention and SHA-256 manifest
- [x] Signed release attestation implementation (HMAC-SHA256)

## KOVI execution
- [x] Real isolated execution
- [x] Durable agent loop
- [x] GitHub operator
- [ ] Self-development proof
  - [x] Current-branch CI evidence gate
  - [x] Bounded execution, repair resume, and governed verification evidence
  - [x] Bounded end-to-end commit/PR/CI evidence loop
- [x] Bounded CI repair iterations and draft PR gate

## KOVIAN Factory
- [x] Client/project foundation
- [x] Pricing engine
- [x] Fitness/Finance templates
- [x] Template composition/versioning contract
- [x] Component registry
- [x] Proposal/contract lifecycle definition
- [x] Project delivery evidence contract
- [x] Maintenance/subscription lifecycle definition
- [x] Governed learning promotion policy
- [x] Factory runtime implementation in a product service
  - [x] Template composition runtime and validation smoke test
  - [x] Template composition runtime and validation smoke test

## Product ecosystem
- [ ] Fitness production gate
- [x] KOVI integration governance catalog
- [ ] Finance production gate
- [x] Finance KOVI context contract
- [ ] Business
- [ ] Analytics product runtime
- [ ] Marketplace
- [x] Cross-domain analytics governance contract
- [x] Unified account/identity governance contract
- [x] Unified identity runtime primitives (datastore-neutral governance runtime)
  - [x] Canonical identity governance contract
- [x] Cross-domain analytics runtime primitives (validation/signing)
  - [x] Governed event store, validation and retention lifecycle in Fitness and Finance

## Operations
- [x] Deployments/environments policy
- [x] Backups/DR policy and RTO/RPO targets
- [x] Security posture baseline
- [x] Observability baseline
- [x] LGPD governance baseline
- [ ] Production implementation and evidence
  - [x] Security governance registry
  - [x] AI cost governance registry
  - [x] Feature flag governance registry
  - [x] Billing governance registry
  - [x] Chaos/resilience governance registry
  - [x] KOVIAN Constitution enforcement in release readiness
- [ ] Release management
  - [x] Release matrix blocks stale CI evidence
  - [x] Validation branch is explicit for feature-isolated KOVI work
  - [x] Rollback runbook and evidence contract
  - [x] Release attestation implementation

## 2026-09-20 control-plane hardening
- Repository health synchronization is automated and artifact-backed.
- Cross-repository CI health is now queried from GitHub Actions and stored as a bounded artifact.
- Missing workflow runs remain explicit as `latest: null`; they are never interpreted as passing.
- Release matrix remains a separate gate requiring observed workflow evidence and integration verification.

## 2026-09-20 execution/security hardening
- KOVI execution now validates workspace boundaries before sandbox creation.
- KOVI execution bounds verification output explicitly.
- GitHub operator validates commit message and repository path limits.
- Control-plane release evidence tracks the registered validation branch separately from the canonical branch.
- Finance and Fitness CI checkout credentials are disabled after checkout.

## KOVI Intelligence Expansion

- [x] Core intelligence governance registry
- [x] Multi-agent governance registry
- [x] Knowledge graph and memory governance registry
- [x] Research/evidence governance registry
- [x] AI evaluation and regression governance registry
- [x] Simulation governance registry
- [x] Proactive intelligence governance registry
- [x] Computer-use governance registry
- [x] KOVIAN digital-twin governance registry
- [x] Intelligence, agent, knowledge and evaluation contracts
- [ ] Runtime implementation and production evidence for each capability


## Expanded KOVI Capability Matrix

- [x] Core intelligence governance and bounded planning primitives
- [x] Multi-agent governance
- [x] Knowledge graph governance
- [x] Research/evidence governance
- [x] Evaluation and regression governance
- [x] Simulation governance
- [x] Proactive intelligence governance
- [x] Computer-use governance
- [x] Digital twin governance
- [x] Self-improvement governance
- [x] Voice governance
- [x] Mobile governance
- [x] Forecasting governance
- [x] Skills lifecycle governance
- [ ] Production adapters, live providers, end-to-end homologation and operational evidence
