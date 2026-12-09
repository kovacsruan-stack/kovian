# KOVIAN Capability Matrix

This matrix is the canonical implementation inventory. Percentages must represent implementation scope, not test status.

## Lifecycle dimensions

Each capability should be tracked as:
- SPECIFIED
- DESIGNED
- IMPLEMENTED
- INTEGRATED
- SECURED
- OBSERVABLE
- DOCUMENTED
- VALIDATED
- PRODUCTION_READY

## KOVI AI

- Chat/orchestration: implemented
- Memory governance: implemented
- RAG/knowledge: implemented
- Durable jobs: implemented
- Approvals: implemented and hardened
- Integrations: implemented
- Usage/cost telemetry: foundational
- Federation: implemented and governed
- Project resource model: planned/expanding
- Commercial Project Builder: partial
- Requirements/specification engine: planned
- Blueprint engine: planned
- Repository provisioning lifecycle: partial
- Sandbox/resource quotas: partial
- Preview/staging lifecycle: planned
- Deployment/release/rollback: partial/planned
- Client delivery lifecycle: planned
- Project-level billing hooks: planned
- Evidence artifact system: partial/planned
- Multi-project concurrency: partial

## KOVIAN Fitness

- Core fitness domain: implemented
- Student 360: implemented
- Safety/AI governance: implemented
- Trainer/professional workflows: implemented
- Communications/scheduling: implemented
- Federation: implemented
- Finance integration contracts: continuing
- Privacy lifecycle: continuing
- Operational dashboards/alerts: continuing
- Production delivery/rollback: continuing

## KOVIAN Finance

- Core financial domain: implemented
- Accounts/transactions: implemented
- Transfer/idempotency: implemented
- Forecasting: implemented
- Reconciliation: implemented/further hardening
- Outbox: implemented/further transport hardening
- KOVI read-only federation: implemented
- Advanced payment/debt/installment lifecycle: continuing
- External financial connectors: planned
- Privacy/export lifecycle: continuing
- Production recovery/rollback: continuing

## Rule

No project status document may redefine architectural ownership or the meaning of completion. This matrix is the inventory; repository-specific roadmaps provide detailed execution order.


## Commercial Project Builder — 2026-09-21 foundation

### KOVI AI / KOVI DEV

- First-class Project resource: **implemented**
- Project lifecycle state machine: **implemented**
- Workspace/project isolation: **implemented**
- Project requirements persistence: **implemented**
- Project evidence/artifacts: **implemented**
- Environment model: **implemented**
- Release records: **implemented**
- Lifecycle audit events: **implemented**
- Blueprint catalog: **implemented**
- DevTask -> Project binding: **implemented**
- Project HTTP API: **implemented**
- Project tool surface: **implemented**
- Requirements/specification engine: **partial**
- Architecture generation: **partial**
- Repository provisioning: **partial**
- Sandbox/resource quotas: **partial**
- Verification/repair loop: **implemented/further hardening**
- Preview/staging deployment lifecycle: **partial**
- Production deployment/rollback: **planned/partially modeled**
- Client delivery package: **partial**
- Project-level usage/cost accounting: **partial**
- Commercial billing: **planned**
- Marketplace/components catalog: **planned**
- Multi-project concurrency: **partial**

The implementation percentage must continue to distinguish implementation scope from validation evidence.


## 2026-09-21 commercial controls continuation

- Specification generation: **implemented foundation**
- Architecture baseline generation: **implemented foundation**
- Implementation-plan generation: **implemented foundation**
- Project execution policy model: **implemented foundation**
- Project usage accounting hooks: **implemented foundation**
- Project billing profile hooks: **implemented foundation**
- Delivery package assembly: **implemented foundation**

These controls intentionally stop short of payment processing, arbitrary sandbox execution and production deployment. Those remain separately governed capabilities.

- Reusable component catalog foundation: **implemented**
- Project component binding: **implemented**
- Marketplace distribution/payment layer: **planned**


## KOVIAN Platform Expansion

- KOVIAN OS: specified
- Central identity model: specified
- Project Engine: foundational domain models implemented
- Integration Center: manifest/registry/policy contracts implemented; runtime adapters/UI continue
- Specialist Agent model: foundational contract implemented
- Voice platform: session/provider contract implemented
- Creative/multimodal platform: specified
- Sandbox: specified; runtime hardening continues
- Evidence model: specified
- Incident response: foundational model implemented
- Cost intelligence: specified; dashboards/billing integration continue
- Client Portal: specified
- Desktop/Remote Development: specified
- Marketplace: specified
- Evolution Engine: foundational proposal model implemented; execution loop continues
- Product Factory: specified
- Self-development: governed architecture established

These entries intentionally distinguish architecture/foundations from production-ready functionality.


## Commercial Pricing Engine

- Pricing calculation: implemented
- Persistent quotes: implemented
- Minimum/target/premium scenarios: implemented
- Proposal generation: implemented
- KOVI tool integration: implemented
- Historical estimate-vs-actual learning: specified; runtime learning pipeline remains
- Billing/provider cost integration: partially implemented
