# KOVIAN Product Platform Architecture

## Product purpose

Kovian is one white-label, multi-tenant SaaS for service businesses: fitness studios, salons, barbershops, clinics and other providers that manage customers, appointments, services, contracts, teams and finances. It is not a workout prescription, nutrition or physical-assessment product.

FitHub is the starting application skeleton and source reference. Capabilities from Kovian Fitness, Kovian Gestão and Kovian Finance converge into one product, one navigation and shared domain services. Kovi AI is embedded as the platform's permission-aware intelligence/orchestration layer.

## Canonical layers

1. Kovian Core: identity integration, tenant context, roles/permissions, audit, configuration, events and observability.
2. Shared business domains: customers/CRM, team, service catalog, scheduling, contracts, enterprise finance, notifications, integrations and analytics.
3. Tenant configuration: white-label branding, custom domain, enabled modules, feature flags and plan entitlements.
4. Kovi AI: permissioned domain tools for summaries, insights, alerts and confirmed actions.
5. Engineering/release platform: deterministic tests, security checks, deployment, rollback and operational evidence.

## One canonical navigation

- Visão geral
- Clientes
- Agenda
- Serviços
- Planos e contratos
- Equipe
- Financeiro
- Relatórios
- Notificações / Integrações
- Configurações
- KOVI

Navigation should be permission- and capability-aware, not forked by industry. The business may call appointments sessions or classes in its configuration, but all use the same scheduling domain.

## Domain ownership and invariants

- Identity/Equipe owns identities, tenant memberships, roles and access decisions.
- CRM owns customer/contact identity and service history. Leads are a lifecycle status/segment, not a second CRM.
- Agenda owns appointment/session lifecycle, availability, capacity, waitlist and attendance.
- Services owns the service catalog and its durations/prices/resources.
- Contracts owns subscription/contract lifecycle, not financial ledger entries.
- Finance is the single source of truth for transactions, receivables/payables, balances, refunds, reversals and reconciliation.
- Notifications/Integrations owns delivery, provider state, webhooks and retries.
- Analytics provides one unified reporting hub.
- Kovi AI calls allowlisted domain APIs with the current tenant, caller authorization, confirmation for consequential operations and audit. It must not have unrestricted database access.

## Explicitly excluded from the shared product

Workout construction, exercise libraries, physical/anthropometric assessments, nutrition plans, body measurements, workout logs and progress photos are not part of the Kovian business core. They must not leak into the generic navigation, shared schema or onboarding. Crypto payment helpers are excluded unless separately approved after a security and provider review.

## FitHub migration

FitHub is the starting skeleton, not a second app to mount beside Kovian and not a wholesale schema overlay. Preserve its history and upstream notices; inventory routes, modules, security, data model and tests; port selected behavior into canonical domain owners in small vertical slices; retain provenance. Never copy secrets, local environment files, uploads, seed data or database dumps.

## Security invariants

- Every tenant-owned read/write is scoped on the server.
- The client cannot choose its own authorized tenant by supplying a slug or ID.
- Missing OIDC configuration fails closed for business routes.
- Cross-domain mutations go through typed domain APIs with idempotency; no direct cross-domain database writes.
- White-label settings and module entitlements are tenant-scoped server data in production. Browser storage is only for demo preview.
- Kovi AI cannot elevate permissions, bypass policies or execute consequential actions without the required confirmation.
- No release without repeatable build/test evidence, security review, operational visibility and a reversible rollback plan.
