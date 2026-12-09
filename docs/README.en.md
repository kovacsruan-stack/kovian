# KOVIAN Documentation

Central index for the KOVIAN ecosystem's technical, operational, and product documentation. Existing documents remain in their current locations; this index improves discoverability without changing runtime structure.

## Start here

| Goal | Document |
|---|---|
| Monorepo centralization | [Index](../migration/README.md) · [Centralization plan](MONOREPO_MIGRATION_PLAN.md) · [Import audit](../migration/IMPORT_AUDIT_2026-12-09.md) |
| Understand the product and platform | [Product platform architecture](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md) |
| Understand the ecosystem | [Ecosystem architecture](ECOSYSTEM_ARCHITECTURE.md) |
| Check the actual project status | [Project status](PROJECT_STATUS.md) · [Implementation status](IMPLEMENTATION_STATUS.md) |
| Review engineering constraints | [Master engineering rules](KOVIAN_MASTER_ENGINEERING_RULES.md) |
| Run the project locally | [Local development](LOCAL_DEVELOPMENT.md) |
| Understand API contracts | [Booking API](BOOKING_API.md) · [Core contracts](CORE_CONTRACTS.md) |
| Review security | [Security baseline](SECURITY_BASELINE.md) |
| Assess releases | [Release gates](RELEASE_GATES.md) · [Release checklist](RELEASE_CHECKLIST.md) |

## Topic index

### 1. Product vision and strategy
- [Unified product blueprint](KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md)
- [Universal platform specification](KOVIAN_UNIVERSAL_PLATFORM_SPEC.md)
- [Product verticals](PRODUCT_VISION_VERTICALS.md)
- [Product roadmap](PRODUCT_ROADMAP.md)
- [Ecosystem roadmap](ECOSYSTEM_ROADMAP.md)
- [Free-first MVP launch plan](MVP_FREE_FIRST_LAUNCH_PLAN.md)
- [Kovian Forge 3D product](PRODUCT_KOVIAN_FORGE_3D.md)
- [Using KOVI today](USING_KOVI_NOW.md)

### 2. Architecture, domains, and contracts
- [Ecosystem architecture](ECOSYSTEM_ARCHITECTURE.md)
- [KOVIAN product platform architecture](KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md)
- [KOVI runtime architecture](KOVI_RUNTIME_ARCHITECTURE.md)
- [KOVI runtime](KOVI_RUNTIME.md)
- [Multi-agent architecture](architecture/KOVIAN_MULTI_AGENT_ARCHITECTURE.md)
- [Core contracts](CORE_CONTRACTS.md)
- [Feature ownership and navigation](FEATURE_OWNERSHIP_AND_NAVIGATION.md)
- [Controlled integration plan](KOVIAN_CONTROLLED_INTEGRATION_PLAN.md)
- [Integrations](INTEGRATIONS.md)

### 3. API, booking, customers, and operations
- [Booking API](BOOKING_API.md)
- [Public booking API](PUBLIC_BOOKING_API.md)
- [SaaS customer journey](SAAS_CUSTOMER_JOURNEY.md)
- [Customer payment ledger](CUSTOMER_PAYMENT_LEDGER.md)
- [Tenant audit API](TENANT_AUDIT_API.md)
- [Tenant team API](TENANT_TEAM_API.md)
- [Team invitations](TEAM_INVITATIONS.md)
- [Platform](PLATFORM.md)
- [OpenAPI setup](OPENAPI_SETUP.md)

### 4. Finance, billing, and pricing
- [SaaS billing foundation](SAAS_BILLING_FOUNDATION.md)
- [Stripe billing](STRIPE_BILLING.md)
- [Payment providers](PAYMENT_PROVIDERS.md)
- [SaaS plan packaging proposal](SAAS_PLAN_PACKAGING_PROPOSAL.md)
- [International pricing](INTERNATIONAL_PRICING.md)
- [Regional pricing](REGIONAL_PRICING.md)

### 5. Security, identity, and privacy
- [Security baseline](SECURITY_BASELINE.md)
- [Tenant RLS rollout status](TENANT_RLS_ROLLOUT_STATUS.md)
- [Backend-only RLS plan](security/BACKEND_ONLY_RLS_PLAN.md)
- [KOVI tool approvals API](KOVI_TOOL_APPROVALS_API.md)
- [Continuity and fallback policy](CONTINUITY_FALLBACK_POLICY.md)

### 6. Development, QA, and homologation
- [Local development](LOCAL_DEVELOPMENT.md)
- [Local QA standard](LOCAL_QA_STANDARD.md)
- [Local homologation](LOCAL_HOMOLOGATION.md)
- [Local PostgreSQL integration](LOCAL_POSTGRES_INTEGRATION.md)
- [Local OIDC E2E](LOCAL_OIDC_E2E.md)
- [Mobile QA checklist](MOBILE_QA_CHECKLIST.md)
- [UI visual and functional audit](UI_VISUAL_FUNCTIONAL_AUDIT_20261014.md)
- [UI/UX system](UI_UX_SYSTEM.md)
- [UI tokens](ui-tokens.json)

### 7. Deployment, operations, and recovery
- [Production deployment guide](PRODUCTION_DEPLOYMENT_GUIDE.md)
- [Disaster recovery runbook](DR_RUNBOOK.md)
- [Local persistent setup](LOCAL_PERSISTENT_SETUP.md)
- [Release operations](RELEASE_OPERATIONS.md)
- [Release gates](RELEASE_GATES.md)
- [Release checklist](RELEASE_CHECKLIST.md)
- [Release candidate report](RELEASE_CANDIDATE_REPORT.md)
- [Release readiness audit](RELEASE_READINESS_AUDIT.md)

### 8. Audits, status, and continuity
- [Project status](PROJECT_STATUS.md)
- [Implementation status](IMPLEMENTATION_STATUS.md)
- [Project task register](PROJECT_TASK_REGISTER.md) · [CSV](PROJECT_TASK_REGISTER.csv)
- [Project progress baseline](PROJECT_PROGRESS_BASELINE_20261014.md)
- [Full-stack audit](FULLSTACK_AUDIT_20261018.md)
- [Pre-production audit](PRE_PRODUCTION_AUDIT_20261018.md)
- [Commercial and end-to-end audit](AUDITORIA_COMERCIAL_E_END_TO_END_20261018.md)
- [Ecosystem migration gap audit](ECOSYSTEM_MIGRATION_GAP_AUDIT_20261016.md)
- [Plugin integration audit](PLUGIN_INTEGRATION_AUDIT_20261017.md)
- [Local integration status](LOCAL_INTEGRATION_STATUS_20261013.md)
- [Local consolidation audit](LOCAL_CONSOLIDATION_AUDIT.md)
- [Continuous implementation checkpoint](CONTINUOUS_IMPLEMENTATION_CHECKPOINT_20260923.md)
- [Engineering continuation](ENGINEERING_CONTINUATION_20261014.md)

## Related documentation outside `docs/`

- [Ecosystem target architecture](../ECOSYSTEM_TARGET_ARCHITECTURE.md)
- [Team RK reference matrix](../TEAM_RK_REFERENCE_MATRIX.md)
- [Project evolution](../PROJECT_EVOLUTION.md)
- [Security policy](../SECURITY.md)
- [API README](../apps/api/README.md)

## How to interpret status and evidence

- An architecture document describes intent or design; it does not prove implementation.
- Implementation status must be checked against current code, tests, and configuration.
- A successful build does not prove end-to-end homologation or production readiness.
- External integrations require credentials, configuration, and validation in the target environment.
- Dated reports are historical records; check their dates and the latest status documents before making decisions.

## Maintenance conventions

1. Update this index whenever documents are added or renamed.
2. Preserve existing paths until references have been migrated.
3. Do not move migrations, contracts, workflows, or configuration files without dependency analysis.
4. Never publish secrets, personal information, or real customer data.
5. Clearly distinguish implemented, tested, homologated, and deployed capabilities.
6. Keep AI-assisted development (Vibecoding) transparent; decisions, review, and technical validation remain under human accountability.

## Contributor and agent instructions

Read the repository-specific [AGENTS.md](../AGENTS.md) before changing code, documentation, or infrastructure. It defines the project scope, validation commands, security boundaries, generated-file policy, and safe structural-change criteria.
- [Repository structure map](REPOSITORY_MAP.md) — directory responsibilities and maintenance guidance.


## Repository structure and root files

- [Repository directory guide](REPOSITORY_DIRECTORY_GUIDE.en.md) — responsibilities of the main directories and functional subdirectories.
- [Root file catalog](ROOT_FILE_CATALOG.en.md) — descriptions of configuration and entry files directly under the repository root.
- Check each area's local README for commands, consumers, security, and boundaries.
