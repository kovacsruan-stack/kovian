# Documentation index — KOVIAN Finance

Architecture, financial-domain, integration, security, quality, and operations documentation for the product.

## Architecture and domain

- [Architecture](ARCHITECTURE.md)
- [Project status](PROJECT_STATUS.md)
- [MVP audit](MVP_AUDIT.md)
- [Navigation audit](NAVIGATION_AUDIT.md)
- [KOVIAN ecosystem contract](KOVIAN_ECOSYSTEM_CONTRACT.md)
- [KOVIAN integration contract](KOVIAN_INTEGRATION.md)
- [KOVI integration contract](KOVI_INTEGRATION.md)

## Integrations and platform

- [Integrations](INTEGRATIONS.md)
- [Finance module integration](FINANCE_MODULE_INTEGRATION.md)
- [Gestão Finance integration](INTEGRACAO_GESTAO_FINANCE.md)
- [KOVIAN OS domain contract](KOVIAN_OS_DOMAIN_NODE_CONTRACT.md)
- [KOVIAN Finance control plane](KOVIAN_FINANCE_CONTROL_PLANE.md)
- [Production target](KOVIAN_FINANCE_PRODUCTION_TARGET.md)
- [Free-first provider architecture](FREE_FIRST_PROVIDER_ARCHITECTURE.md)

## Security and data

- [Security control matrix](SECURITY_CONTROL_MATRIX.md)
- [LGPD data governance](LGPD_DATA_GOVERNANCE.md)
- [Management data migration](MANAGEMENT_DATA_MIGRATION.md)

## Quality and operations

- [Local QA standard](LOCAL_QA_STANDARD.md)
- [Online QA standard](ONLINE_QA_STANDARD.md)
- [Production readiness](PRODUCTION_READINESS.md)
- [Production runbook](PRODUCTION_RUNBOOK.md)
- [Operations runbook](PRODUCTION_OPERATIONS_RUNBOOK.md)
- [Release plan — block 14](PRODUCTION_RELEASE_BLOCK14.md)
- [Mobile and PWA](MOBILE_PWA.md)

## Roadmap and rebuild

- [Project completion roadmap](PROJECT_COMPLETION_ROADMAP.md)
- [Rebuild blueprint](REBUILD_BLUEPRINT.md)
- [Rebuild foundation](REBUILD_FOUNDATION.md)
- [Rebuild inventory](REBUILD_INVENTORY.md)
- [API and flow rebuild](REBUILD_API_AND_FLOWS.md)
- [Remaining implementation scope](REMAINING_IMPLEMENTATION_SCOPE.md)
- [Open-source accelerator plan](OPEN_SOURCE_ACCELERATOR_PLAN.md)
- [Open-source foundation](OPEN_SOURCE_FOUNDATION.md)
- [Upstream personal finance planner mapping](UPSTREAM_PERSONAL_FINANCE_PLANNER_MAPPING.md)

## Decisions and specifications

- [ADRs](decisions/) — architecture decision records.
- [Superpowers plans](superpowers/plans/) — implementation plans.
- [Superpowers specifications](superpowers/specs/) — technical specifications.

## Maintenance rules

1. Preserve financial integrity: decimal precision for money and auditable operations.
2. Keep idempotency, server-side authorization, and data isolation.
3. Never allow silent financial mutations initiated by AI.
4. Preserve applied migrations and validate every schema change.
5. Do not move directories or applications without reviewing Maven, frontend, Docker, scripts, and deployment.
6. Never commit credentials, real financial data, database dumps, or local databases.
7. Record actual test, build, and QA evidence; implemented code is not the same as production readiness.

## Contributor and agent instructions

Read the repository-specific [AGENTS.md](../AGENTS.md) before changing code, documentation, or infrastructure. It defines the project scope, validation commands, security boundaries, generated-file policy, and safe structural-change criteria.
- [Repository structure map](REPOSITORY_MAP.md) — directory responsibilities and maintenance guidance.
