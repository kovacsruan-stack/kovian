# KOVIAN Ecosystem Roadmap

## Portfolio model

KOVIAN is managed as one ecosystem with **16 products** plus a central control-plane repository. Work proceeds in parallel across products, coordinated through shared contracts, dependency gates and release evidence. A product marked planned in the registry is a product definition, not proof that its dedicated repository or runtime already exists.

### Product portfolio

| Product | Current registry status | Delivery boundary |
|---|---|---|
| KOVIAN Gestão | Active | Existing product in `products/kovian-gestao/`; preserve production and data |
| KOVIAN Fitness | Active | Fitness domain; reconstruction continues on its feature branch |
| KOVIAN Finance | Active | Finance domain; reconstruction continues on its feature branch |
| KOVI AI | Active | Intelligence, orchestration and governed tools |
| KOVIAN CRM | Planned | Customer and relationship management |
| KOVIAN Agenda | Planned | Scheduling and availability |
| KOVIAN Marketing | Planned | Marketing workflows and measurement |
| KOVIAN Academy | Planned | Learning content and progress |
| KOVIAN Store | Planned | Product catalog and commerce |
| KOVIAN People | Planned | People, roles and team lifecycle |
| KOVIAN Business | Planned | Business operations and workspace |
| KOVIAN Analytics / Insights | Planned | Permission-aware analytics and reporting |
| KOVIAN Marketplace | Planned | Marketplace and partner surface |
| KOVI Codex | Planned | Governed software-development workspace |
| KOVIAN Social Media | Planned | Organic and paid-media analytics |
| KOVIAN OS | Planned | Unified shell and navigation |

The central `kovian` repository is the ecosystem control plane and is not counted as one of the 16 product experiences. The machine-readable catalogs in `registry/products.yaml` and `registry/products.json` must stay aligned.

## Parallel delivery tracks

1. **Portfolio inventory:** verify repository existence, default branch, work branches, open PRs, implementation evidence and deployment status. Never infer repository existence from a planned registry URL.
2. **Shared foundation:** identity contracts, workspace/tenant isolation, design tokens, navigation conventions, API error format, audit events and release evidence.
3. **Active product reconstruction:** continue Fitness, Finance and KOVI AI from their existing reconstruction branches. Inspect current branch state before editing; do not restart or discard progress.
4. **KOVIAN Gestão protection:** preserve the currently deployed product. No production edits, data changes, migrations or deployments without explicit authorization.
5. **Planned product definition and scaffolding:** work in parallel where dependencies permit; create dedicated repositories only after confirming the intended repository layout and ownership.
6. **Integration and quality:** contract compatibility, security review, tests, browser QA, accessibility, migration/rollback planning and release evidence.

## Shared platform capabilities

1. **KOVIAN Core:** identity, organizations, permissions, notifications, audit, configuration and feature flags.
2. **KOVIAN Event Platform:** versioned events, outbox, consumers, idempotency and retries.
3. **KOVIAN Automation:** trigger → condition → action workflows with explicit authorization.
4. **KOVIAN Gateway:** consistent entry point for local and deployed environments.
5. **KOVIAN Observability:** logs, metrics, traces, health and operational dashboards.
6. **KOVIAN Search:** permission-aware global search.
7. **KOVIAN Files:** secure object/file abstraction.
8. **KOVIAN Developer Platform:** local orchestration, seed data, backup/restore, migrations and test commands.

Shared capabilities must have explicit owners and versioned contracts. A shared visual system does not imply shared data access.

## Domain boundaries

- **Fitness** owns clients, trainers, training plans, attendance, assessments and progress.
- **Finance** owns accounts, transactions, balances and financial planning.
- **KOVI AI** coordinates models and explicitly authorized tools; it does not own Fitness or Finance domain facts.
- **KOVIAN Gestão** remains an independently protected product surface while its relationship to shared identity and services is documented.
- Other products consume domain APIs or approved events, never another product's database directly.

## KOVI AI

- Controlled domain tools for Fitness, Finance and Business.
- Permission-bounded context and memory.
- Multi-agent orchestration with cost and usage limits.
- Evaluation and regression suite.
- Human confirmation for sensitive mutations.
- No unrestricted database access or unapproved production actions.

## Finance

- Validate account, transaction, currency and balance invariants.
- Financial rules and cash-flow calculations.
- Import/reconciliation workflow.
- Card, debt and installment accounting validation.
- Explicit authorization and user-level data isolation.
- Production observability and complete frontend journeys.

## Fitness

- Client lifecycle and CRM.
- Training planning and progression.
- Attendance and adherence.
- Assessments and evolution.
- Billing and renewals.
- Fitness-to-Finance events through versioned contracts.
- KOVI AI assistant with domain authorization.

## Business products

- CRM, pipeline, tasks/projects, KPIs and team operations.
- Agenda availability and conflict handling.
- Marketing campaign planning and measurement.
- Academy learning lifecycle.
- Store and Marketplace catalog/commerce boundaries.
- People roles and lifecycle.
- Analytics with source provenance and row-level permission checks.
- Social Media imports and official read-only provider integrations.
- KOVI Codex branch-first changes, visible diffs and explicit approval.
- KOVIAN OS unified navigation without bypassing product permissions.

## Local development

The central repository contains local orchestration assets. Before adding services, inspect their current runtime and resource requirements. Prefer free/local-first tooling, keep secrets out of source control, and do not introduce GitHub Actions as a required workflow.

## Release gates

- Build, type checks and relevant unit/integration tests.
- Local browser QA for critical journeys.
- Security and dependency review.
- Tenant/workspace isolation verification.
- Financial invariants and event idempotency.
- Migration and rollback verification.
- Container/build artifact checks where applicable.
- Backup/restore validation for stateful services.
- End-to-end smoke tests.
- Production observability and runbooks.
- Explicit release approval.

## Working rules

- GitHub is the source of truth.
- Never commit directly to `main`; work in feature/reconstruction branches and integrate only after review and validation.
- Keep working branches synchronized with `main`, without replacing branch-specific progress.
- Do not deploy or publish without explicit authorization.
- Do not modify production data or services during reconstruction.
- Report only changes actually made and checks actually run. A commit or successful file read is not a passing test.
- Reuse open-source code only after checking license, maintenance, compatibility and security.
