# Kovian Unified White-Label SaaS Product Direction

**Status:** Proposed target architecture; implementation must be validated against sibling repositories before migration.
**Product:** Kovian
**Embedded intelligence:** Kovi AI
**Decision:** Consolidate business management, finance, and appointment operations into one multi-tenant, white-label SaaS. Remove prescribed-workout/training-plan functionality from product scope. Fitness studios remain supported through scheduling, memberships, billing, staff, and business reporting.

## Product principles

1. **One product, one experience.** Users access enabled modules through one navigation, identity, customer record, and business context.
2. **Kovi AI is embedded.** Kovi is the assistant/orchestration layer inside Kovian, not a separate business-management product. It reads domain facts through authorized APIs and performs side effects only through permission-checked, auditable tools.
3. **Multi-tenant by design.** Every tenant-owned record and request is scoped to a tenant. Tenant identity must be derived from authenticated server-side context, never trusted from a client-supplied tenant ID alone.
4. **White label by configuration.** Logo, brand name, theme tokens, custom domain, enabled modules, locale, and communication templates are tenant configuration—not separate forks or deployments of application code.
5. **Modular monolith first.** Keep clear domain boundaries and internal contracts, but avoid distributed services until operational or scaling evidence justifies them.
6. **Domain-owned financial truth.** Money movement, balances, invoices, receivables, and ledger invariants remain in the Finance domain. Shared UI and analytics do not duplicate or mutate financial truth.
7. **Safe migration.** Preserve existing data and useful capabilities. Defer destructive removals until usage/dependency audits and migration/rollback plans are complete.

## Unified product modules

- **Platform and tenant administration:** tenants, subscriptions, provisioning, feature entitlements, branding, custom domains, audit, roles, invitations, support and platform operations.
- **Customers and CRM:** contacts, notes, consent, communication preferences, customer history and deduplication.
- **Scheduling:** services, staff/resources, working hours, availability, bookings, recurrence, waitlists, cancellations, reminders, attendance and conflict prevention.
- **Finance:** income/expenses, receivables/payables, cash flow, payment status, reconciliation/integrations, reports and tenant-defined categories. Finance remains source of truth.
- **Business operations:** service catalog, staff, locations, commissions, memberships/subscriptions, packages and configurable workflows.
- **Reporting:** role-scoped operational and financial KPIs, backed by governed projections and clearly defined metrics.
- **Kovi AI:** conversational help, grounded summaries, natural-language queries, recommendations and approval-gated actions.
- **White-label presentation:** tenant identity, branding, custom domain and enabled vertical template.

## Vertical templates (configuration, not separate products)

- **Salons and beauty:** service duration, professionals, rooms/chairs, commissions, deposits, cancellation policies and reminders.
- **Fitness studios:** class/session schedules, capacity, instructors, memberships, recurring billing, attendance and overdue-payment follow-up. Workout prescription, exercise libraries and training-plan delivery are out of core scope.
- **Clinics and appointment businesses:** provider/resource schedules, appointment types, intake metadata and reminders. Sensitive/regulated data requires a separate compliance review before clinical workflows are enabled.
- **Other service businesses:** generic resources, appointments, services, customers, staff, invoices and configurable terminology.

Templates activate capabilities and defaults over shared domain entities. Avoid segment-specific forks or schema duplication unless an evidence-backed domain distinction requires it.

## Target architecture and contracts

- **Frontend:** one application shell, one navigation and tenant-aware branding/theme resolver.
- **Identity and access:** one canonical user identity; membership-based tenant access; role/permission checks at API and data layers.
- **Tenant context:** resolved from authenticated membership and validated domain/host mapping. Enforce tenant scoping in every query, job, cache key, file path, webhook and background task.
- **Domain modules:** CRM, Scheduling, Finance, Business Operations, Reporting and Platform Admin with explicit service contracts.
- **Kovi AI:** tool registry with tenant context, least-privilege capabilities, read/write separation, idempotency, confirmation for material side effects, audit logs and refusal to cross tenant boundaries.
- **Integrations:** adapters for calendars, messaging, email, payment providers and webhooks; per-tenant/provider secrets outside source control; retry, signature validation and idempotency.
- **Events:** versioned events for booking created/changed/cancelled, invoice issued/paid/overdue, membership changed and customer updated. Consumers must be idempotent.
- **Observability:** tenant-safe logs and metrics; never emit credentials or unnecessary sensitive customer data.

## Core data concepts

Tenant, TenantDomain, TenantBranding, TenantEntitlement, User, TenantMembership, Role, Permission, Customer, StaffMember, Location, Service, Resource, AvailabilityRule, Booking, BookingParticipant, MembershipPlan, CustomerMembership, Invoice/Receivable, Expense, Payment, LedgerEntry (Finance-owned), Notification, IntegrationConnection, AuditEvent, AIActionApproval.

All tenant-owned entities require an explicit tenant ownership strategy and indexes supporting tenant-scoped queries. Finance ledger invariants and booking conflict constraints must be enforced server-side and transactionally where applicable.

## Security and reliability requirements

- Tenant isolation tests for read, write, export, search, AI tools, files, background jobs, caches, reports and integrations.
- Deny by default; role and feature entitlement checks server-side.
- Auditable actor, tenant, operation, result and correlation ID for mutations and AI-triggered actions.
- Explicit user confirmation for bulk messages, cancelling or moving bookings at scale, refunds, financial record changes, or other high-impact side effects.
- Idempotency keys for payments, booking creation, webhook consumption and background jobs.
- Backup/restore evidence, migration rollback plan, rate limits, input validation and dependency/security scanning.
- LGPD-oriented purpose limitation, consent/communication preferences, retention and deletion workflows.
- No production-readiness claims until CI, security checks, tenant-isolation tests and browser QA have actually passed.

## Migration plan

### Phase 0 — Inventory and baseline
1. Audit the kovian, kovi-ai, kovian-finance, and kovian-fitness repositories, branches, schemas, routes, UI entry points, APIs, tests, deployment and dependencies.
2. Map overlapping customer, identity, staff, scheduling, payment, tenant and reporting concepts.
3. Identify existing fitness training-plan/exercise-library flows and classify them for removal from product navigation/scope, archival, or compatibility handling.
4. Record current build/test results and create a capability/dependency matrix. Do not infer success from documentation checkpoints.

### Phase 1 — Product contracts
1. Define canonical tenant, membership, permissions, branding, entitlements, customer, service, booking and event contracts.
2. Define Finance-owned API boundaries and prevent direct writes to Finance internals from other modules.
3. Define Kovi tool schemas, tenant propagation, authorization and approval requirements.
4. Agree migration ownership and API compatibility between sibling repositories.

### Phase 2 — Shared platform foundation
1. Implement tenant resolution, memberships, authorization, branding and entitlements.
2. Introduce a shared application shell and navigation while preserving existing flows.
3. Add tenant isolation tests before moving or combining data.
4. Keep feature flags for incremental rollout and rollback.

### Phase 3 — Unify workflows
1. Connect customers, services, staff, bookings and financial records through explicit contracts.
2. Reconcile duplicate records with a dry-run report before any merge.
3. Add booking-to-invoice/payment lifecycle with idempotency and audit.
4. Add cross-module reporting from governed, tenant-scoped read models.

### Phase 4 — White label and vertical templates
1. Add tenant branding, domain mapping, email/notification templates and module entitlements.
2. Configure salon, fitness studio and generic appointment templates.
3. Verify one tenant cannot see or alter another tenant's branding, settings, data or AI context.

### Phase 5 — Embedded Kovi AI
1. Add a tenant-aware assistant in the shared application shell.
2. Start with read-only answers grounded in authorized CRM, Scheduling and Finance APIs.
3. Add proposed actions with preview, explicit confirmation, idempotency and audit.
4. Test prompt injection, cross-tenant attempts, privilege escalation, sensitive data exposure and tool misuse.

### Phase 6 — Deprecate split product experiences
1. Publish migration guidance and compatibility windows.
2. Migrate users/data only after backups, dry runs and reconciliation.
3. Remove separate Fitness/Finance navigation and workout-prescription flows only after dependency and adoption checks.
4. Keep rollback procedures until the unified release is stable.

## Release gates

A phase is complete only when evidence exists for:
- lint/typecheck/build for changed repositories;
- unit/integration tests and contract compatibility;
- tenant isolation and authorization tests;
- finance invariants, booking conflict and idempotency tests;
- migrations with backup/restore and rollback evidence;
- local browser QA for onboarding, branding, scheduling, finance and Kovi AI flows;
- security/dependency scan and documented known limitations.

## Initial MVP recommendation

Ship one tenant-aware dashboard with customers, services/staff, booking calendar, basic finance (income, expenses, receivables and cash flow), configurable branding, one vertical template, and read-only Kovi AI summaries. Add payment processing, complex multi-location, advanced automations and write-capable AI actions only after core workflows and isolation are validated.

## Explicit non-goals

- Separate standalone products for Fitness, Finance and Business as the primary user experience.
- Workout prescription, exercise-library or athlete training-plan features in core Kovian.
- Independent tenant code forks.
- AI direct database writes or unapproved financial/booking side effects.
- Claims that repositories have already been unified before code, data, tests and deployment are inspected.
