# KOVIAN Ecosystem Roadmap

> Portfolio inventory and status semantics: [16 Product Tracks](./PRODUCT_PORTFOLIO_16.md). The registry is the source of product IDs and status; a scaffold is not production readiness.

## Products
- KOVIAN: ecosystem control plane
- KOVI AI: intelligence, orchestration, agents and developer automation
- KOVIAN Fitness: fitness domain
- KOVIAN Finance: finance domain
- KOVIAN Business: CRM and operations
- KOVIAN Analytics: cross-domain analytics
- KOVIAN Marketplace: ecosystem commerce

## Portfolio-wide delivery guardrails
- Preserve existing production records and immutable IDs; prefer additive, backward-compatible migrations.
- Verify a recoverable backup before a production migration and record restore evidence afterward.
- Keep domain facts in their owning services; use authorized contracts/projections for cross-product access.
- Treat missing, stale or failed CI as a blocked gate, never as a pass.
- Promote a product only with test, security, data, backup/restore, observability and rollback evidence.

## Shared platform
1. KOVIAN Core: identity, organizations, permissions, notifications, audit, configuration and feature flags.
2. KOVIAN Event Platform: versioned events, outbox, consumers, idempotency and retries.
3. KOVIAN Automation: trigger -> condition -> action workflows.
4. KOVIAN Gateway: one entry point for local and production environments.
5. KOVIAN Observability: logs, metrics, traces, health and operational dashboards.
6. KOVIAN Search: permission-aware global search.
7. KOVIAN Files: secure object/file abstraction.
8. KOVIAN Developer Platform: local orchestration, seed, backup, restore, migrations and test commands.

## KOVI AI
- Controlled domain tools for Finance, Fitness and Business.
- Memory/context with permission boundaries.
- Multi-agent orchestration.
- Evaluation and regression suite.
- Human confirmation for sensitive mutations.
- No unrestricted database access.

## Finance
- Financial rules engine
- Cash-flow risk and anomaly detection
- Advanced import/reconciliation
- Banking/Open Finance adapters
- Complete card/debt/installment accounting validation
- AI finance tools
- Production observability
- Full frontend

## Fitness
- Client lifecycle and CRM
- Training planning and progression
- Attendance and adherence
- Assessments and evolution
- Billing/renewals
- Fitness-to-Finance events
- KOVI AI assistant

## Business
- CRM
- Pipeline
- Tasks/projects
- KPIs
- Team operations
- Business finance integration
- AI assistant

## Local development
The current KOVIAN control plane contains dev/docker-compose.yml, a Makefile and a CLI wrapper. Expected sibling checkout layout: kovian/, kovian-finance/, kovian-fitness/.
Services currently orchestrated locally: PostgreSQL, Redis, Finance and Fitness.
Planned additions: KOVI AI, Business, Gateway and Observability as their runtimes become available.

## Release gates
- Automated tests
- Security and dependency checks
- Tenant isolation verification
- Financial invariants
- Event idempotency
- Migration verification
- Container builds
- Backup/restore validation
- End-to-end smoke tests
- Production observability and runbooks

## KOVI operational runtime expansion
The next runtime layer is implemented around KOVI AI rather than KOVIAN domain services:
1. Agent registry and routing foundation
2. Durable jobs and event persistence
3. Durable approval and one-time approval consumption
4. Governed integration registry and operation allowlists
5. n8n execution adapter
6. Local n8n runtime and smoke checks
7. Domain event boundaries for Fitness and Finance
8. Future provider adapters for WhatsApp, Telegram, Google Workspace, Microsoft 365 and generic signed webhooks
