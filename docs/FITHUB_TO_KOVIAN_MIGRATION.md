# Fithub-to-Kovian Adoption Plan

## Selected source

- Source repository: https://github.com/QuiK000/FitHub
- Default branch at inspection: `master`
- Repository description: full-stack gym and fitness-center management application
- Stack indicated by repository metadata: Java, Spring Boot, PostgreSQL, React, TypeScript, Docker
- The repository contains separate `frontend`, backend/build, Docker, docs, and CI workflow areas.

This document records the selected source as the implementation skeleton. It does not imply that its code has been copied into Kovian yet.

## Product target

Kovian is the single product and source of truth. Kovi AI is an embedded assistant/orchestration layer inside Kovian, not a separate customer-facing product.

The target is a white-label, multi-tenant business operations SaaS for appointment- and service-based businesses, including fitness studios, salons, beauty businesses, clinics, and general service providers.

## Reuse strategy

Preserve and adapt the strongest existing Fithub foundations before rebuilding equivalent features:

- Authentication, roles, and administration, after reviewing authorization boundaries.
- React/TypeScript frontend shell, reusable components, forms, tables, navigation, localization, and dashboard patterns.
- Java/Spring Boot API structure, validation, service/repository patterns, and error handling.
- PostgreSQL schema and migration conventions, after reviewing data ownership and tenant isolation.
- Docker/dev environment and CI workflows, once their configuration and secrets handling are audited.
- Existing client/member, staff/trainer, membership/payment, notification, and analytics concepts where they map to generic business entities.

Do not blindly copy features or assume the current source is production-ready. Verify license, dependencies, security, tests, and current architecture before migration.

## Product changes

1. Replace fitness-specific product language with tenant-configurable business terminology.
2. Make organization/tenant context explicit across API, authorization, database access, jobs, events, and reporting.
3. Generalize members into customers/clients; trainers into professionals/staff; sessions into appointments/classes; memberships into plans/contracts where suitable.
4. Make scheduling support individual appointments, recurring bookings, group sessions, rooms/resources, availability, cancellations, and reminders.
5. Integrate finance as a first-class domain: receivables, payables, transactions, cash flow, payment status, recurring charges, and reports. Financial writes must be auditable and idempotent.
6. Add white-label configuration: business name, logo, theme, enabled modules, terminology, locale, timezone, currency, and custom domain readiness.
7. Embed Kovi AI into the same authenticated tenant experience. AI actions must use existing application services and permissions, carry tenant context, log actions, and require confirmation for sensitive/high-impact operations.
8. Remove workout prescriptions, exercise libraries, workout plans, and fitness-progress flows from the core product. Retain only fitness-specific scheduling and membership capabilities as an optional vertical template.
9. Provide vertical templates for fitness studio, salon/beauty, clinic/appointments, and general services. Templates configure shared modules; they must not fork the application into separate products.

## Migration sequence

### Phase 1: source audit
- Read source README, architecture, database, frontend, infrastructure, and contribution docs.
- Inventory backend modules, frontend routes, schema/migrations, authentication, integrations, and automated tests.
- Confirm the license and identify dependencies or deployment assumptions.
- Run existing test/build workflows where the environment permits; record failures honestly.

### Phase 2: establish Kovian baseline
- Preserve current Kovian history and create an isolated migration branch.
- Bring over the Fithub skeleton in a traceable way, preserving upstream attribution and license obligations.
- Ensure the repository has one reproducible local development path and CI checks.

### Phase 3: generic business foundation
- Define Tenant/Organization, User, Role, Customer, Professional, Service, Resource, Appointment, Plan, Invoice/Receivable, Expense/Payable, Payment, AuditEvent, and TenantBranding.
- Add database migrations and automated tests for tenant isolation and authorization.
- Use a modular monolith initially unless source audit demonstrates a strong reason otherwise.

### Phase 4: remove fitness-only workflows
- Replace fitness-specific routes and terminology with generic business workflows.
- Remove training plan/workout prescription flows from navigation and core APIs.
- Keep a fitness vertical template for class scheduling, attendance, memberships, and recurring billing.

### Phase 5: finance, scheduling, and white-label
- Integrate finance and scheduling through explicit domain services.
- Implement tenant-specific branding, modules, locale, timezone, and currency.
- Add audit logs, idempotency, observability, backups, and regression tests.

### Phase 6: Kovi AI integration
- Provide a controlled tool registry over authorized Kovian services.
- Support read-only queries first, then approved writes.
- Enforce tenant context, role permissions, confirmation, idempotency, and audit logging on every action.

## Acceptance gates

- Existing baseline and new tests are run and outcomes are recorded.
- Cross-tenant access tests prove one tenant cannot access another tenant's records.
- Finance totals reconcile with underlying transactions.
- Scheduling handles timezone, overlap, cancellation, and recurring-event cases.
- White-label settings do not leak between tenants.
- AI cannot bypass application authorization or perform unapproved sensitive actions.
- No workout prescription/exercise-plan workflow remains in the core navigation or product contract.
- Fithub's license and attribution obligations are met.

## Status

Selected as the source skeleton. Repository inspection has confirmed the public repo and high-level stack/tree. Code migration, builds, tests, security review, and license review are still pending; do not report them as complete until executed.
