# KOVIAN ecosystem consolidation gap audit

**Date:** 2026-10-16  
**Target repository:** `kovacsruan-stack/kovian`  
**Target branch:** `sync/google-studio-ui-updates-20261015`  
**Scope:** static comparison of KOVIAN Finance, KOVIAN Fitness, KOVIAN Gestão (the `kovian-gestao/` app inside the Finance repository), and KOVI AI against the unified KOVIAN SaaS.  
**Important:** this is a repository/code/documentation inventory. It does not claim that donor-project test suites, live provider integrations, production data migration, or deployment were executed in this audit.

## Executive summary

KOVIAN should remain **one multi-tenant SaaS**, not four embedded applications. Reuse domain capabilities and contracts, not whole applications, databases, authentication systems, or migrations.

The target branch has a React/Vite UI and a Spring Boot API foundation. Current branch evidence documents customer/service endpoints, JWT/OIDC validation foundations, tenant membership resolution and Flyway V1/V2. It does **not** prove production-ready booking, financial operations, full team lifecycle, or KOVI AI execution. The public booking UI must not be treated as a real booking flow until matching server endpoints, transactions and concurrency controls exist and pass integration tests.

### Canonical domain ownership

| Domain | Canonical owner in the new KOVIAN | Reuse from existing projects | Rule |
|---|---|---|---|
| Identity, tenants, membership, roles, audit | KOVIAN core | Existing OIDC/tenant work and Fitness/Finance contracts | Tenant is resolved and authorized on the server; client tenant IDs never grant access. |
| CRM and customers | KOVIAN core | Gestão student/contact records and Fitness student CRM patterns | One customer record and lifecycle; retain source IDs during migration. |
| Staff/professionals and permissions | KOVIAN core | Fitness trainer/team patterns | Staff are tenant memberships/profiles, not a second identity system. |
| Services and scheduling | KOVIAN core | Gestão classes/appointments and Fitness calendar/waitlist/check-in patterns | Generic scheduling; server controls availability, conflicts, capacity and transitions. |
| Contracts and memberships | KOVIAN core | Gestão/Fitness contract lifecycle | Contract status must not create or mutate ledger entries directly. |
| Tenant finance / accounting | Finance domain adapter or separately owned Finance service | Finance ledger, accounts, budgets, invoices, reconciliation and reporting | Finance is the source of truth for money. No shadow balances or direct cross-domain DB writes. |
| SaaS subscription billing | KOVIAN platform billing | Existing billing design and provider groundwork where verified | Separate platform subscription invoices from each tenant's own business finance. |
| Notifications, integrations, analytics and files | Shared tenant-scoped services | Existing event, notification and integration patterns | Versioned contracts, idempotency, audit, retention and tenant isolation. |
| AI orchestration and intelligence | KOVI AI behind a governed gateway | Model routing, RAG, memory, typed tools, approvals, audit and usage telemetry | Read-only by default; no direct database access; every mutation is server-authorized and explicitly approved. |
| Workout prescriptions, exercise library, body/nutrition tracking | Separate Fitness vertical, if approved | KOVIAN Fitness | Explicitly excluded from the generic service-business core by the unified product blueprint. |

## Project-by-project findings

### 1. KOVIAN Finance
Repository: https://github.com/kovacsruan-stack/kovian-finance

**Capabilities worth reusing**
- Financial accounts, transactions, categories, budgets, goals, recurring items, cards/invoices, debts, assets/liabilities, forecasts, snapshots, analytics, reconciliation/import, audit and notifications are documented in the Finance domain.
- Finance defines critical invariants: decimal money arithmetic, idempotent reversals/transfers, no double-counting card purchases and invoice settlement, owner-scoped data, and traceable reports.
- Finance's ecosystem contract makes financial data authoritative and KOVI access read-only by default.

**Still needed in the new KOVIAN**
1. Define and implement the Finance API/domain adapter before showing live finance data or accepting real money operations.
2. Add tenant-scoped accounts, receivables/payables, transactions, ledger entries, payment status, refunds/reversals and reconciliation through a single financial source of truth.
3. Use idempotency keys and audit records for all financial commands; test replay, concurrent requests, cross-tenant access and rollback.
4. Add a reliable event/outbox contract for finance-to-calendar, notifications and analytics; define retries, dead-letter/recovery and consumer idempotency.
5. Implement reports whose metrics can be traced back to source records, with realized/pending/forecast values separated.
6. Integrate bank/payment providers only after sandbox verification, signature validation, reconciliation and operational recovery are ready.

**Architecture warning:** Finance's repository contains a separate Python backend directory as well as Java/Spring code and documents more than one backend stack. Before extracting code or APIs, identify which implementation is authoritative for each domain. Do not transplant both backends into KOVIAN.

### 2. KOVIAN Gestão
Source: `kovian-gestao/` inside the Finance repository; integration notes: `docs/INTEGRACAO_GESTAO_FINANCE.md`.

**Capabilities worth reusing**
- Students/customers, modalities/services, classes/sessions, payments and operational reports.
- Source-ID-based import design, reversible archival and student/session/payment relationships.
- Calendar behaviors and practical management workflows.

**Still needed in the new KOVIAN**
1. Map students to the canonical customer model, modalities to services, classes to group sessions/appointments, and staff/trainers to team memberships.
2. Port create/read/update/archive lifecycle and field validation into the canonical API and workspace UI; avoid a second Gestão application or duplicate navigation.
3. Preserve origin identifiers and relationships for payments, classes, attendance and history.
4. Build an idempotent, paginated import pipeline with dry-run/reporting, per-entity counts, conflict review, and source-to-target reconciliation.
5. Keep the original AppDeploy data intact until backups, relationship samples, counts and a rollback plan are verified. A code port does not mean production data has migrated.
6. Replace AppDeploy-specific persistence calls with the canonical API; do not keep browser/local storage as the authoritative record store.

### 3. KOVIAN Fitness
Repository: https://github.com/kovacsruan-stack/kovian-fitness

**Capabilities worth reusing in the shared SaaS**
- Trainer/staff operational patterns, student/customer CRM and Student 360 interaction patterns where they map to generic service management.
- Calendar, group sessions, capacity, waitlists, attendance/check-in, contracts, communication, retention and operational alerts.
- Tenant security, audit, privacy and governed AI patterns.

**Still needed in the new KOVIAN**
1. Complete the generic equivalents: professional availability/assignment, group-session capacity, waitlist promotion, attendance/check-in, contract status/history and customer timeline.
2. Port only behavior that fits generic services, after API contracts and permission rules are defined.
3. Add tenant-isolation and role tests for every endpoint, export, search, background task and AI tool.
4. Define common notifications and retention/deletion/export workflows before importing fitness-derived personal data.
5. Do not copy Fitness's database migrations, authentication model, exercise/assessment schemas or navigation into the SaaS core.

**Explicitly excluded from the shared core:** workout construction/prescriptions, exercise libraries/logs, anthropometric or physical assessments, nutrition plans/food tracking, progress photos and physical-performance tracking. These can remain in Fitness or become an explicitly approved vertical product, but should not silently expand the generic SaaS.

### 4. KOVI AI
Repository: https://github.com/kovacsruan-stack/kovi-ai

**Capabilities worth reusing**
- Multi-provider model routing, fallback, conversation persistence, governed memory, RAG/knowledge lifecycle, typed tool calling, approvals, audit, rate limits and usage/cost telemetry.
- Domain federation and the Fitness context engine are documented as implemented foundations.
- KOVI DEV/project lifecycle and delivery-evidence concepts can support future engineering/admin workflows, but are not a substitute for runtime SaaS features.

**Still needed in the new KOVIAN**
1. Create a server-to-server gateway contract that carries verified user subject, tenant/workspace, role/capability, correlation ID, timestamp/TTL and replay protection.
2. Connect contextual AI entry points to the current workspace/task; do not create a duplicate standalone product shell or permanent floating chatbot.
3. Start with read-only tools: customer/service/appointment summaries and tenant-safe insights. Every query must re-check permissions and tenant scope server-side.
4. Add allowlisted write tools only with preview, explicit user confirmation, independent server authorization, idempotency and audit. The existing customer-create approval path is a starting point, not proof that all AI actions are integrated.
5. Add per-tenant model/provider configuration, quotas, cost limits, timeouts, provider health, safe fallback and operational alerts.
6. Keep financial mutation outside KOVI. Any finance write must go through the authoritative Finance service and its approval/reconciliation contract.
7. Test prompt-injection resistance: retrieved documents and domain data are untrusted content, not instructions. Test cross-tenant retrieval and tool invocation explicitly.

## Current target-branch gap

The latest target-branch status note identifies the canonical frontend at the repository root and the Spring Boot API under `apps/api`. It records customer/service controllers, OIDC/JWT security foundations and only Flyway V1/V2 as corroborated in that audit. It also explicitly states that no expected `BookingController.java` was found, despite the public booking UI calling service, branding, slot, hold, confirmation and cancellation endpoints.

Consequently, the following must be treated as **not proven live** until code and integration tests demonstrate otherwise:
- public booking and atomic slot holds;
- authenticated booking lifecycle and resource conflict enforcement;
- production identity-provider round-trip and durable tenant/member provisioning;
- live finance API/ledger integration;
- complete team administration and all role boundaries;
- production SaaS billing, signed provider webhooks and server-side plan entitlements;
- KOVI AI tools connected to real tenant APIs;
- complete English coverage across every page, form, validation error and state;
- backup/restore drills, observability, trusted ingress configuration, deployment and rollback.

A document, UI mock, typed client method, or passing source-contract test is not by itself evidence that a live server endpoint exists.

## Implementation backlog (recommended order)

### P0 — close correctness/security gates first
- [ ] Confirm current branch HEAD and API/controller/migration inventory before each implementation batch.
- [ ] Configure a real OIDC test issuer, audience and verified identity-to-membership provisioning.
- [ ] Add PostgreSQL integration tests for two tenants, all roles, cross-tenant denial, concurrency and idempotency.
- [ ] Implement canonical booking API + Flyway schema: availability, temporary hold, confirm, cancel/expire, resource conflict handling and transactional concurrency controls.
- [ ] Ensure demo bookings cannot appear as real persisted bookings; fail closed on API errors.
- [ ] Define the authoritative Finance service and API contract before any financial mutation.
- [ ] Complete full bilingual localization with tests for dynamic language switching, persistence, status labels, errors and responsive layout.

### P1 — consolidate shared workflows
- [ ] Complete CRM/customer and service lifecycle, staff invitations/roles and audit UI.
- [ ] Port Gestão group sessions, enrollment, capacity, waitlist and attendance into canonical APIs.
- [ ] Complete contracts/memberships without duplicate financial entries.
- [ ] Implement finance adapter, reconciliation and idempotent event/outbox flow.
- [ ] Implement shared notifications, preferences, retries and delivery audit.
- [ ] Implement tenant-scoped file storage, access control, limits and retention.
- [ ] Build a unified analytics/dashboard API from canonical domain queries, with drill-down to source records.
- [ ] Connect tenant branding, custom-domain verification, plan entitlements and localization preferences to persisted tenant configuration.

### P2 — governed AI and vertical extensions
- [ ] Integrate KOVI read-only tools for customer, scheduling and business insights.
- [ ] Add reviewed/approved mutations only after server authorization and audit coverage.
- [ ] Add per-tenant AI usage limits, cost controls and provider-health observability.
- [ ] Decide separately whether any Fitness-only coaching capabilities should ship as a vertical module.

### P3 — production release
- [ ] Execute browser E2E for public booking, OIDC, workspace switching, CRM, scheduling, finance and AI approval.
- [ ] Run security/dependency, load/concurrency and accessibility/mobile checks.
- [ ] Verify encrypted off-host backups and perform a restore drill.
- [ ] Configure production secrets, HTTPS/trusted proxy, monitoring, alerts, migration strategy, deployment and rollback.
- [ ] Reconcile real Gestión data only after a tested dry run, verified backups and owner-approved cutover plan.

## Definition of done

A capability is not “implemented” merely because it exists in a donor repository. For each capability, KOVIAN must have a canonical owner, versioned API/schema, server-side tenant/role enforcement, persisted data, audit/idempotency where needed, integration tests, UI states (loading/empty/error/success), responsive and bilingual QA, operational monitoring and a documented rollback path.

**Audit limitation:** this pass inspected repository files and project documentation. It did not run all donor repositories' tests, connect production providers, migrate real customer data, or certify production readiness.
