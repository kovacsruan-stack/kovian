# Kovian Unified Product Blueprint

Status: approved product direction; implementation is in progress.

## Product definition

Kovian is one white-label, multi-tenant SaaS for service businesses that need to manage customers, appointments, services, contracts, staff, and finances. Initial target segments include fitness studios, beauty salons, barbershops, clinics and independent service providers. The product is not a workout-planning or physical-assessment application.

FitHub is the starting application skeleton and source reference. Existing Kovian Fitness, Kovian Gestão and Kovian Finance capabilities are to be consolidated into one product and one navigation model. Kovi AI is the shared intelligence/orchestration layer inside Kovian, not a separate product shell.

## One product, shared domains

- Identity and tenant core: authentication integration, tenant membership, RBAC, tenant context, audit and settings.
- Customers / CRM: customer and contact records, tags, lifecycle and service history.
- Team: staff profiles, roles, availability and permissions. Trainer can be a staff specialization, not a separate user/account system.
- Service catalog: service categories, durations, prices, resources and staff assignment.
- Scheduling: appointments, group sessions where relevant, availability, capacity, waitlists, cancellations and attendance/check-in. These are generic scheduling capabilities, not fitness-only features.
- Contracts and plans: reusable subscriptions, packages, renewal periods and contract status. They must not create financial ledger entries directly.
- Finance: receivables, payables, transactions, payment status, refunds/reversals, reconciliation and reporting. Finance remains the only source of financial truth; other domains use a typed domain API/adapter.
- Notifications and integrations: email, in-app notifications, webhooks, imports/exports and provider health.
- Analytics: one cross-domain dashboard and reporting hub, filtered by tenant, role, period and enabled capabilities.
- White-label configuration: tenant-scoped brand name, logo, color palette, domain, enabled modules and feature flags.
- Kovi AI: permission-aware summaries, insights, alerts and actions via allowlisted domain tools. Consequential actions require explicit confirmation and audit.

## Explicit exclusions from the shared product

Do not include or port into the Kovian business core:
- workout construction or exercise prescriptions;
- exercise libraries and workout logs;
- physical/anthropometric assessments or body measurements;
- nutrition plans or food tracking;
- progress photos or physical-progress tracking.

Do not port crypto payment helpers by default. Do not create a parallel login/account model, duplicate dashboards, duplicate customer databases, shadow financial balances, or direct cross-domain database writes.

## FitHub migration strategy

Use FitHub as the skeleton, not as a wholesale overlay. Preserve its upstream checkout and history. Port and adapt selected behavior into Kovian's canonical domain owners in small, reviewable slices. Keep provenance and upstream notices. Never copy secrets, local environment files, private keys, uploads, seed data or database dumps.

| Sequence | Slice | Exit criteria |
| --- | --- | --- |
| 1 | Baseline and architecture | inventory source, map modules/routes/schema, preserve dirty work and define canonical ownership |
| 2 | Identity and tenant context | one authentication authority, server-derived tenant, active membership and role enforcement |
| 3 | CRM, team and service catalog | tenant-scoped CRUD, validation, audit and API contract tests |
| 4 | Scheduling | appointments and optional group capacity; overlap, concurrency, cancellation and waitlist tests |
| 5 | Contracts and Finance adapter | contracts do not write ledger directly; idempotent financial commands and reversals tested |
| 6 | Notifications and analytics | one notification center and one reporting hub with tenant-safe metrics |
| 7 | White-label and entitlements | validated tenant branding/domain, module flags and plan entitlements enforced server-side |
| 8 | Kovi AI integration | allowlisted tools, tenant context, authorization, confirmation, audit, rate/cost limits and safe failure behavior |
| 9 | Production hardening | security review, observability, backups, deployment/rollback, accessibility and browser QA |

## Security and data invariants

1. Every tenant-owned read/write is scoped server-side; client-provided tenant identifiers never establish authorization.
2. Missing OIDC configuration fails closed for business routes.
3. Finance is the only source of truth for amounts, ledger balances, refunds and reversals.
4. Cross-domain actions use APIs/domain services with idempotency; no shadow writes.
5. Kovi AI inherits the requesting user's permissions and cannot grant itself access.
6. White-label values in localStorage are preview-only. Production branding and module entitlements must be loaded from the authenticated tenant context.
7. Demo data and UI must be visibly labelled and never presented as real customer or financial data.
8. No commit, push, merge, reset, checkout or deletion of existing local work without a separate explicit decision.

## Current implementation truth

- apps/web is a React/TypeScript demonstration. It uses browser storage and is not yet connected to the authenticated API.
- apps/api has a Spring Boot/PostgreSQL foundation, fail-closed OIDC/JWT security, tenant membership checks, contracts and scheduling endpoints.
- PostgreSQL-backed tests have previously passed for tenant resolution and capacity/waitlist behavior when configured with a disposable test database.
- Real OIDC issuer/provisioning, customer/service update-delete and frontend API integration, finance adapter, frontend connection to tenant-backed white-label settings, and Kovi AI domain tools remain incomplete. The API now has tenant-scoped customer/service list-create-update and branding read-update endpoints.
- FitHub is a donor/source reference, not proof that all source features are already migrated.
