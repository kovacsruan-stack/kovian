# Documentation index — KOVIAN Fitness

This directory contains product specifications, architecture, domain rules, AI, security, operations, and project evolution. Use this index before starting changes to avoid duplicating decisions or creating a second source of truth.

## Architecture and domain

- [Application architecture](ARCHITECTURE.md)
- [Domain rules](DOMAIN_RULES.md)
- [Management domain map](MANAGEMENT_DOMAIN_MAP.md)
- [KOVIAN ecosystem contract](KOVIAN_ECOSYSTEM_CONTRACT.md)
- [KOVIAN integration contract](KOVIAN_INTEGRATION.md)
- [KOVI integration contract](KOVI_INTEGRATION.md)
- [KOVIAN OS domain contract](KOVIAN_OS_DOMAIN_NODE_CONTRACT.md)

## Backend, data, and frontend

- [Database](DATABASE.md)
- [Production database cutover](DB_PRODUCTION_CUTOVER.md)
- [Frontend](FRONTEND.md)
- [Mobile and PWA](MOBILE_PWA.md)
- [Form Builder](FORM_BUILDER.md)
- [Integrations](INTEGRATIONS.md)
- [Infrastructure](INFRASTRUCTURE.md)

## AI and knowledge

- [AI knowledge base](AI_KNOWLEDGE_BASE.md)
- [AI Knowledge Engine](AI_KNOWLEDGE_ENGINE.md)
- [KOVI intelligence](KOVI_INTELLIGENCE.md)
- [KOVI intelligence operations](KOVI_INTELLIGENCE_OPERATIONS.md)
- [Free-first provider architecture](FREE_FIRST_PROVIDER_ARCHITECTURE.md)
- [Controlled retrieval and RAG plan](MACROBLOCK_10_CONTROLLED_RETRIEVAL_RAG.md)
- [Movement intelligence specification](MOVEMENT_INTELLIGENCE_SPEC.md)

## Security, privacy, and governance

- [Security rules](SECURITY_RULES.md)
- [Security control matrix](SECURITY_CONTROL_MATRIX.md)
- [LGPD data governance](LGPD_DATA_GOVERNANCE.md)
- [Fitness privacy and AI execution](KOVIAN_FITNESS_PRIVACY_AI_EXECUTION.md)
- [AI-assisted actions contract](AI_ASSISTED_ACTIONS_20260916.md)

## Quality, operations, and production

- [Production checklist](PRODUCTION_CHECKLIST.md)
- [Production readiness](PRODUCTION_READINESS.md)
- [Production operations runbook](PRODUCTION_OPERATIONS_RUNBOOK.md)
- [Local QA standard](LOCAL_QA_STANDARD.md)
- [Online QA standard](ONLINE_QA_STANDARD.md)
- [Exercise library audit](EXERCISE_LIBRARY_AUDIT.md)
- [MVP audit](MVP_AUDIT.md)

## Roadmap, implementation, and continuity

- [Master roadmap](MASTER_ROADMAP.md) — primary reference for functional and architectural direction.
- [Implementation roadmap](IMPLEMENTATION_ROADMAP.md)
- [Next large blocks](NEXT_LARGE_BLOCKS.md)
- [Remaining implementation scope](REMAINING_IMPLEMENTATION_SCOPE.md)
- [Rebuild blueprint](REBUILD_BLUEPRINT.md)
- [Rebuild inventory](REBUILD_INVENTORY.md)
- [Legacy migration audit](LEGACY_MIGRATION_AUDIT_20260916.md)

## Technical decisions

- [ADRs](decisions/) — recorded architecture decisions.

## Execution history and work blocks

The `BLOCK_*` and `MACROBLOCK_*` documents record staged deliveries, audits, and specifications. Treat them as implementation history; the master roadmap and domain contracts take precedence when information conflicts.

- [Archived legacy documentation](archive/README_LEGACY.md)

## Maintenance rules

1. Audit existing code and contracts before implementation.
2. Update documentation in the same logical change block.
3. Preserve applied Flyway migrations; never rewrite an executed migration.
4. Do not move Java modules, frontend, backend, infrastructure, or scripts without mapping imports, builds, Docker, deployment, and workflows.
5. Never commit credentials, real student data, database dumps, or local databases.
6. Record actual lint, test, build, and QA commands and results; never claim success without execution.
7. Keep domain ownership explicit: Fitness owns fitness facts; KOVI AI operates only through authorized contracts.
8. Describe Vibecoding transparently, with human review and accountability.

## Contributor and agent instructions

Read the repository-specific [AGENTS.md](../AGENTS.md) before changing code, documentation, or infrastructure. It defines the project scope, validation commands, security boundaries, generated-file policy, and safe structural-change criteria.
- [Repository structure map](REPOSITORY_MAP.md) — directory responsibilities and maintenance guidance.
