# Documentation — KOVIAN Google AI Studio

Central index for the KOVIAN prototype/platform, organized by architecture, products, contracts, governance, integrations, runtime, validation, and operations.

## Start here

| Goal | Document |
|---|---|
| Understand ecosystem architecture | [Ecosystem architecture](ECOSYSTEM_ARCHITECTURE.md) |
| Understand target architecture | [Target architecture](../ECOSYSTEM_TARGET_ARCHITECTURE.md) |
| Review documented status | [Project status](PROJECT_STATUS.md) · [Implementation status](IMPLEMENTATION_STATUS.md) |
| Understand products and contracts | [Unified blueprint](KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md) · [Core contracts](CORE_CONTRACTS.md) |
| Review engineering rules | [Master engineering rules](KOVIAN_MASTER_ENGINEERING_RULES.md) |
| Run and homologate locally | [Local development](LOCAL_DEVELOPMENT.md) · [Local homologation](LOCAL_HOMOLOGATION.md) |
| Review security | [Security baseline](SECURITY_BASELINE.md) · [Repository policy](../SECURITY.md) |

## Topic index

### 1. Strategy, product, and roadmap
- [Unified product blueprint](KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md)
- [Universal platform specification](KOVIAN_UNIVERSAL_PLATFORM_SPEC.md)
- [Product platform architecture](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md)
- [Platform](PLATFORM.md)
- [Ecosystem roadmap](ECOSYSTEM_ROADMAP.md)
- [Free-first MVP launch plan](MVP_FREE_FIRST_LAUNCH_PLAN.md)
- [Kovian Forge 3D product](PRODUCT_KOVIAN_FORGE_3D.md)
- [Using KOVI today](USING_KOVI_NOW.md)
- [Project evolution](../PROJECT_EVOLUTION.md)

### 2. Architecture, domains, and runtime
- [Ecosystem architecture](ECOSYSTEM_ARCHITECTURE.md)
- [Target architecture](../ECOSYSTEM_TARGET_ARCHITECTURE.md)
- [KOVI runtime](KOVI_RUNTIME.md)
- [KOVI runtime architecture](KOVI_RUNTIME_ARCHITECTURE.md)
- [KOVI self-development](KOVI_SELF_DEVELOPMENT.md)
- [Feature ownership and navigation](FEATURE_OWNERSHIP_AND_NAVIGATION.md)
- [Controlled integration plan](KOVIAN_CONTROLLED_INTEGRATION_PLAN.md)
- [Continuity and fallback policy](CONTINUITY_FALLBACK_POLICY.md)
- [Disaster recovery runbook](DR_RUNBOOK.md)

### 3. Contracts, events, and integrations
- [Core contracts](CORE_CONTRACTS.md)
- [Integrations](INTEGRATIONS.md)
- [Public booking API](PUBLIC_BOOKING_API.md)
- [KOVI tool approvals API](KOVI_TOOL_APPROVALS_API.md)
- [Contract catalog](../contracts/README.md)
- [Event contracts](../contracts/events/README.md)
- [Integration catalog](../integrations/catalog.json)
- [Team RK reference matrix](../TEAM_RK_REFERENCE_MATRIX.md)

### 4. Products and ecosystem registries
- [KOVI AI](../products/kovi-ai/README.md)
- [KOVIAN Business](../products/kovian-business/README.md)
- [KOVIAN Analytics](../products/kovian-analytics/README.md)
- [KOVIAN Marketplace](../products/kovian-marketplace/README.md)
- [Product manifests](../products)
- [Product registry](../registry/products.yaml) · [JSON](../registry/products.json)
- [Product definitions](../registry/product-definitions.yaml)
- [Agent registry](../registry/agents.yaml)
- [Tool registry](../registry/tools.yaml)
- [Integration registry](../registry/integrations.yaml)
- [Capability registry](../registry/capabilities.yaml)

### 5. Security, identity, and governance
- [Security baseline](SECURITY_BASELINE.md)
- [Project delivery governance](PROJECT_DELIVERY_GOVERNANCE.md)
- [Governance decisions](../governance/DECISIONS.md)
- [Ecosystem constitution](../registry/constitution.yaml)
- [AI governance](../registry/ai-governance.yaml)
- [Identity registry](../registry/identity.yaml)
- [Security registry](../registry/security.yaml)
- [FitHub/Kovian gap audit](FITHUB_KOVIAN_GAP_AUDIT_20261014.md)

### 6. Development, QA, and homologation
- [Local development](LOCAL_DEVELOPMENT.md)
- [Local QA standard](LOCAL_QA_STANDARD.md)
- [Local homologation](LOCAL_HOMOLOGATION.md)
- [Local PostgreSQL integration](LOCAL_POSTGRES_INTEGRATION.md)
- [Local OIDC E2E](LOCAL_OIDC_E2E.md)
- [Mobile QA checklist](MOBILE_QA_CHECKLIST.md)
- [UI visual and functional audit](UI_VISUAL_FUNCTIONAL_AUDIT_20261014.md)
- [UI/UX system](UI_UX_SYSTEM.md)
- [Contract validator](../scripts/validate-platform-contracts.mjs)
- [Test suite](../tests)

### 7. Operations, releases, and continuity
- [Release checklist](RELEASE_CHECKLIST.md)
- [Release gates](RELEASE_GATES.md)
- [Release operations](RELEASE_OPERATIONS.md)
- [SaaS billing foundation](SAAS_BILLING_FOUNDATION.md)
- [SaaS customer journey](SAAS_CUSTOMER_JOURNEY.md)
- [SaaS plan packaging](SAAS_PLAN_PACKAGING_PROPOSAL.md)
- [Tenant audit API](TENANT_AUDIT_API.md)
- [Tenant team API](TENANT_TEAM_API.md)
- [Continuous implementation checkpoint](CONTINUOUS_IMPLEMENTATION_CHECKPOINT_20260923.md)
- [Engineering continuation](ENGINEERING_CONTINUATION_20261014.md)

### 8. Status, audits, and records
- [Project status](PROJECT_STATUS.md)
- [Implementation status](IMPLEMENTATION_STATUS.md)
- [Project task register](PROJECT_TASK_REGISTER.md) · [CSV](PROJECT_TASK_REGISTER.csv)
- [Project progress baseline](PROJECT_PROGRESS_BASELINE_20261014.md)
- [Local consolidation audit](LOCAL_CONSOLIDATION_AUDIT.md)
- [Local integration status](LOCAL_INTEGRATION_STATUS_20261013.md)
- [FitHub/Kovian gap audit](FITHUB_KOVIAN_GAP_AUDIT_20261014.md)
- [Ecosystem completion roadmap](../roadmap/ECOSYSTEM_COMPLETION.md)
- [Ecosystem capability blueprint](../roadmap/ECOSYSTEM_CAPABILITY_BLUEPRINT.md)

## Code structure

- `src/` — web application and booking experience.
- `apps/web/` — additional web application/product area; verify actual scripts before assuming independent buildability.
- `contracts/` — JSON contracts and event schemas.
- `registry/` — declarative product, agent, capability, tool, policy, and contract registries.
- `products/` — product manifests and documentation.
- `integrations/` — integration catalog and data.
- `governance/` — governance decisions and policies.
- `roadmap/` — blueprints and completion criteria.
- `scripts/` and `tests/` — validation, homologation, and automated tests.

## How to interpret status

- This repository contains specifications, contracts, registries, and code; a manifest or contract does not prove a service is deployed.
- Target architecture and roadmaps describe intent, not completed implementation.
- Contract tests do not replace integration tests with real providers and environments.
- Check current status, commits, and evidence before claiming production readiness.

## Maintenance conventions

1. Update this index when documents, products, or contracts are added.
2. Preserve contract and registry paths consumed by code and CI.
3. Breaking contract changes require versioning and a migration strategy.
4. Never publish secrets, real data, or credentials.
5. Keep Vibecoding transparent; review, decisions, testing, and accountability remain human responsibilities.

## Contributor and agent instructions

Read the repository-specific [AGENTS.md](../AGENTS.md) before changing code, documentation, or infrastructure. It defines the project scope, validation commands, security boundaries, generated-file policy, and safe structural-change criteria.
