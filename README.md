# KOVIAN

**KOVIAN is a unified, multi-tenant, white-label SaaS for business management, finance, and scheduling.**

**Embedded intelligence:** KOVI AI
**Product principle:** one platform, configurable for many service-business verticals.

KOVIAN combines customer and team management, appointment scheduling, business operations, and financial workflows in one product experience. Tenants configure brand, domain, enabled modules, terminology, and vertical template without separate product forks.

## Unified product

- **Platform and white label:** tenant provisioning, identity, memberships, roles, branding, custom domains, subscriptions and entitlements
- **Customers and CRM:** customer records, history, communication preferences and consent
- **Scheduling:** services, staff/resources, availability, bookings, recurring appointments, reminders and cancellations
- **Finance:** income, expenses, receivables, cash flow, payment status and reports; Finance remains the source of truth for financial facts
- **Business operations:** service catalog, staff, locations, commissions, memberships and configurable workflows
- **Reporting:** governed, tenant-scoped operational and financial indicators
- **KOVI AI:** embedded assistant for grounded answers, analysis, recommendations and approval-gated actions

## Supported vertical templates

Salons and beauty, fitness studios, clinics/appointment businesses (subject to compliance review), and other service businesses. These are configurations of shared capabilities, not separate products.

For fitness studios, Kovian supports business operations such as class scheduling, instructor/resource capacity, memberships, attendance and recurring billing. Workout prescription, exercise libraries and athlete training plans are outside the unified product scope.

## Architecture boundaries

KOVIAN owns the unified SaaS experience, tenant/brand configuration, platform administration and shared product contracts. Domain modules retain clear ownership of their facts. KOVI AI is the embedded intelligence and orchestration layer; it accesses domains through authorized tools and explicit contracts, not unrestricted database writes.

Tenant context must be resolved from authenticated membership and validated domain mapping. All tenant-owned data, jobs, caches, files, reports, integrations and AI tools must enforce tenant isolation. High-impact AI side effects require authorization, confirmation, idempotency and audit.

The initial implementation direction is a modular monolith with explicit module boundaries, not premature microservices. Existing sibling repositories must be audited and migrated incrementally; this README does not claim that code or data has already been unified.

## Canonical repositories

| Area | Repository | Target responsibility |
|---|---|---|
| KOVIAN | kovacsruan-stack/kovian | Unified SaaS product direction, shared contracts, governance and integration |
| KOVI AI | kovacsruan-stack/kovi-ai | Embedded intelligence, orchestration, tools and AI runtime |
| Finance | kovacsruan-stack/kovian-finance | Finance domain source of truth; integrate as a module behind explicit APIs |
| Fitness | kovacsruan-stack/kovian-fitness | Audit reusable business capabilities; remove workout-prescription flows from unified product scope after dependency/migration review |

## Migration and quality

Follow [the unified white-label SaaS plan](docs/UNIFIED_WHITE_LABEL_SAAS.md). The migration starts with repository/schema/API/UI/test inventory, then defines tenant and domain contracts, builds the shared platform foundation, integrates workflows, adds branding/templates, embeds KOVI AI, and only then deprecates split product experiences.

Every phase requires observed build/test results, contract validation, tenant-isolation and authorization tests, finance and scheduling invariants, security checks, and browser QA for user-facing changes. Documentation checkpoints are not evidence that code has been validated.

## Application code

- `apps/web`: interactive React/TypeScript product demo. Until connected to the API, its records remain browser-local demo data.
- `apps/api`: initial Java 21/Spring Boot API foundation, PostgreSQL/Flyway schema and health endpoint. Tenant-owned write APIs remain disabled until authentication and tenant-membership authorization are implemented.
- `docs/FITHUB_ADOPTION_AND_MIGRATION.md`: FitHub reference evaluation and incremental migration sequence.

FitHub's public repository currently has no declared license or root `LICENSE` file. Its source is therefore not copied into Kovian; the first implementation batch is independently written and uses FitHub as a requirements/architecture reference pending permission or a license grant.

## Local development and ecosystem contracts

See:
- docs/ECOSYSTEM_ARCHITECTURE.md
- docs/CORE_CONTRACTS.md
- docs/LOCAL_DEVELOPMENT.md
- docs/LOCAL_QA_STANDARD.md
- docs/IMPLEMENTATION_STATUS.md

No production-readiness claim should be made until the relevant repository changes have been implemented, tested and verified.

## Cross-repository release validation

The control-plane workflow observes the current branch head and latest successful Actions run in each repository listed in `registry/repositories.yaml`. A missing run, a failed run, or an inaccessible repository blocks release readiness; the generated matrix is diagnostic evidence, not a substitute for CI.

For private sibling repositories, configure a repository Actions secret named `KOVIAN_RELEASE_TOKEN`. The token must have read access to repository contents and Actions/workflow runs for every repository listed in the registry. The workflow falls back to its built-in `GITHUB_TOKEN`, which normally cannot read other private repositories. Never commit the token or place it in workflow files.

The matrix generator writes `artifacts/release-matrix.json` even when one repository cannot be queried, including the blocked repositories and remediation guidance. Artifact uploads can still fail independently when the GitHub Actions storage quota is exhausted; resolve that in repository Actions settings before relying on downloadable evidence.
