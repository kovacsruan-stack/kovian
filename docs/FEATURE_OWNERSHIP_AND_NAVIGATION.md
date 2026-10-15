# Feature ownership and non-duplication rules

Status: working architecture for the local Kovian workspace. The user's message in this conversation confirms that permission to copy/use FitHub has been obtained. Preserve all upstream notices and license/permission evidence in the FitHub reference directory before moving any code into first-party modules.

## One product, one navigation

Kovian is one multi-tenant, white-label business platform. KOVI is its shared AI/orchestration layer, not a second application or separate chatbot menu in each module.

| Canonical screen | Owns | Integration rule |
| --- | --- | --- |
| Visão geral | Cross-domain KPIs, alerts, recent activity | One dashboard with role/vertical-aware widgets, not one dashboard per source repository |
| Clientes | Customer/contact identity, notes, tags, lifecycle | Leads are a status/segment of a customer, not another CRM or separate customer database |
| Agenda | Appointments, classes/sessions, availability, waitlist, attendance/check-in | One scheduling domain and calendar with filters/types, not multiple calendars |
| Serviços | Service catalog, duration, price, staff/resource assignment | One catalog with categories/variants |
| Financeiro | Business transactions, receivables/payables, payments, refunds/reversals, reconciliation | Finance owns financial truth; other modules request transactions through its domain API |
| Planos e contratos | Memberships, subscriptions, renewals, attendance entitlements | One contract/subscription screen; financial records remain in Finance |
| Equipe | Staff, roles, tenant memberships, availability | One team and permissions area; trainers are roles, not a second user system |
| Relatórios | Unified reporting with domain filters | One reporting hub; each domain contributes metrics |
| Integrações | Providers, webhooks, imports/exports, sync status | One integration hub |
| Configurações | Tenant, white-label branding, permissions, preferences, audit | One settings area |
| KOVI | Permissioned assistant actions across modules | One assistant entry point, with tool authorization and audit |

## Module boundaries

- FitHub / kovian-fitness: retain business operations such as customer management, classes, sessions, memberships, attendance, payments, and notifications. Training prescriptions, exercise libraries, nutrition plans, body measurements and progress photos are not part of the shared business core.
- kovian-finance: preserve precision, double-entry/ledger invariants where applicable, transaction boundaries, reversals, idempotency, tenant isolation and audit. Do not create shadow balances in CRM, bookings, memberships or AI.
- kovi-ai: invoke allowlisted domain tools with tenant context, authorization, audit, rate/cost controls and confirmation for consequential actions. Never bypass domain services for unrestricted DB access.
- kovian-bridge: explicit adapters, typed contracts, retries and idempotency. Avoid hidden direct cross-database coupling.
- kovian-templates: vertical presets/configuration only; do not fork the UI for each customer.
- kovian-mobile, kovian-hub, kovian-os: reuse clients/operations only after shared API contracts and responsibilities are verified. No second app shell or duplicated business rules.

## Integration checklist

Before adding any feature, search the existing route tree, menu and domain service. If a capability already has an owner, extend it there. Prefer a shared component or filter over a new page. Add a new menu item only for a distinct user task with a distinct domain owner. Include tenant isolation, authorization, idempotency and regression tests where relevant. Keep legacy sources intact until an integration slice is reviewed and validated.

## FitHub copy handling

Reference checkout: `integrations/FitHub`. Keep its Git history and upstream notices intact. Do not wholesale-overlay it on Kovian. Integrate selected behavior and code incrementally into the canonical modules, record file provenance, and remove duplication as each slice is migrated. Permission was stated by the user; store the actual permission/license evidence in this directory when available.
