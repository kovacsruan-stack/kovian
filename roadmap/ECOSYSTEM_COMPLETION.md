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
- [ ] Immutable release evidence retention
- [ ] Signed release attestations

## KOVI execution
- [x] Real isolated execution
- [x] Durable agent loop
- [x] GitHub operator
- [ ] Self-development proof
  - [x] Current-branch CI evidence gate
  - [x] Bounded execution, repair resume, and governed verification evidence
  - [ ] End-to-end commit/PR/CI evidence proof

## KOVIAN Factory
- [x] Client/project foundation
- [x] Pricing engine
- [x] Fitness/Finance templates
- [ ] Template composition/versioning
- [ ] Component registry
- [ ] Proposal/contract engine
- [ ] Project delivery engine
- [ ] Maintenance/subscription engine
- [ ] Governed learning promotion

## Product ecosystem
- [ ] Fitness production gate
- [x] KOVI integration governance catalog
- [ ] Finance production gate
- [x] Finance KOVI context contract
- [ ] Business
- [ ] Analytics
- [ ] Marketplace
- [ ] Cross-domain analytics
- [ ] Unified account/identity

## Operations
- [ ] Deployments/environments
- [ ] Backups/DR
- [ ] Security posture
- [ ] Observability
- [ ] LGPD governance
- [ ] Release management
  - [x] Release matrix blocks stale CI evidence
  - [x] Validation branch is explicit for feature-isolated KOVI work
  - [ ] Rollback runbook and evidence
  - [ ] Release attestation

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
