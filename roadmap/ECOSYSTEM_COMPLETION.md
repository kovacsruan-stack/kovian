# Ecosystem Completion Roadmap

## Control plane
- [x] Central KOVIAN repository
- [x] Product registry
- [x] Repository registry
- [x] Integration registry
- [x] Capability ownership
- [ ] Automated repository health sync
- [ ] Cross-repo CI dashboard
- [ ] Release matrix

## KOVI execution
- [x] Real isolated execution
- [x] Durable agent loop
- [x] GitHub operator
- [ ] Self-development proof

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


## 2026-09-20 integration-control checkpoint
KOVI now has a canonical integration catalog and capability governance surface. Fitness and Finance expose bounded domain contracts. External integrations are explicitly separated into active, ready-for-credentials and planned states; registry presence never implies production connectivity.


### 2026-09-20 continuation checkpoint — governed operation metadata
- KOVI integration definitions now support operation-level policy metadata, including read/write/destructive classification, idempotency and confirmation requirements.
- GitHub operations are explicitly allowlisted as governed examples.
- Finance KOVI capability discovery explicitly reports a read-only mutation surface.
- Fitness federated action catalog is versioned and explicitly read-only at the catalog boundary.
