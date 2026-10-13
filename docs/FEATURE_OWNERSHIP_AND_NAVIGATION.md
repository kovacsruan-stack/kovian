# Kovian — Feature ownership and navigation rules

This document is the canonical checklist for integrating legacy repositories and FitHub-inspired capabilities without creating duplicate screens, menus, or business logic.

## Product rule

Kovian is one multi-tenant, white-label SaaS. KOVI is the shared AI/orchestration layer; it is not a second product dashboard. Domain modules own their data and invariants. Add capabilities to an existing domain and route before creating a new screen.

## Canonical navigation

| Navigation item | Owns | Integrate from | Do not create |
| --- | --- | --- | --- |
| Visão geral | Cross-domain KPIs, alerts, recent activity | Kovian control plane, analytics | Separate dashboards for every legacy repo |
| Clientes | Customer/contact records, notes, tags, consent | FitHub customer concepts, fitness/business CRM | A second CRM or separate “leads” menu; leads are a customer lifecycle/status |
| Agenda | Appointments, classes/sessions, availability, waitlist, check-in | FitHub and kovian-fitness | Separate booking calendars per module; use filters and appointment types |
| Serviços | Service catalog, duration, price, staff/resource assignment | FitHub and templates | Duplicate service/product catalogs; variants belong to one catalog |
| Financeiro | Business accounts, receivables/payables, payments, refunds/reversals, reports | kovian-finance | A second payments screen for fitness; membership charges flow into Finance |
| Planos e contratos | Memberships, subscriptions, renewals, attendance entitlements | kovian-fitness | A second subscription manager; financial transactions remain in Finance |
| Equipe | Staff, roles, tenant membership, availability | Kovian identity and legacy business modules | Separate user-management screens in each vertical |
| Relatórios | Unified reporting with domain filters | analytics, finance, fitness metrics | Per-repository reporting hubs with overlapping KPIs |
| Integrações | Connected providers, webhooks, import/export, sync status | kovian-bridge, connector modules | One settings screen per integration |
| Configurações | Tenant, branding, permissions, preferences, audit access | control plane, templates, hub | Duplicate settings pages across products |
| KOVI | Shared assistant entry point with permissioned actions | kovi-ai | Another chatbot or separate AI dashboard inside each module |

## Domain boundaries and invariants

- Finance is the source of truth for financial transactions. Memberships, bookings, and services may request charges through an application/domain service; they must not maintain shadow balances or write directly to the ledger.
- Customers have one tenant-scoped identity. “Lead”, “active”, and “inactive” are lifecycle states/segments, not separate customer stores.
- Appointments and classes share the scheduling domain and may be filtered by type. Capacity, waitlist, attendance, and check-in are capabilities of a booking/session, not duplicate calendars.
- Staff, trainers, operators, and owners are tenant-scoped team roles/permissions, not separate account systems.
- KOVI invokes allowlisted domain tools with tenant context, authorization, audit, idempotency, and confirmation for consequential actions. It does not bypass domain services or access unrestricted database credentials.
- Fitness remains an optional vertical template: retain class schedules, memberships, attendance, and related business payments. Exclude workout prescription, exercise libraries, nutrition plans, body measurements, and progress photos from the core product.
- White-label branding changes theme, logo, and tenant identity; it must not fork the application or create separate menus per customer.

## Integration protocol

Before adding a feature:
1. Search this ownership table and the current route/component tree for an existing owner.
2. Extend the existing domain service and screen when ownership already exists.
3. Prefer a shared component or filter over a new page.
4. Add a new navigation item only when it represents a distinct user task and data ownership.
5. Add tenant-isolation, authorization, idempotency, and regression tests as appropriate.
6. Update this document and the repository integration map in the same change.

## FitHub source handling

The FitHub repository currently has no detected license declaration in its GitHub metadata or root license file. Public availability and the user's authorization to modify Kovian do not, by themselves, establish rights to copy a third party's source code. Until the rights holder's license or explicit permission is available, implement compatible capabilities independently and use FitHub as a behavioral reference. If permission or a compatible license is supplied, preserve required notices and record provenance before copying any files.
