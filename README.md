# KOVIAN

Unified white-label SaaS for service businesses, with KOVI AI embedded across the product.

**Tagline:** One platform to manage your business.

KOVIAN combines customer management, scheduling, services, contracts, team, business finance, reporting and integrations in one multi-tenant application. FitHub is the starting application skeleton. The repository also retains the ecosystem registry, architecture, contracts, governance and release controls. KOVI AI remains the shared intelligence/orchestration layer, not a separate customer-facing product shell.

## Ecosystem

- Kovian — one white-label SaaS for studios, salons, clinics and other service businesses
- KOVI AI — embedded, permission-aware assistant for insights and controlled actions
- Shared modules — CRM, team, service catalog, agenda, contracts, enterprise finance, notifications, analytics and integrations
- FitHub — application skeleton and migration source; selected behavior is adapted incrementally

## Central role

This repository owns the unified Kovian application workspace and the engineering control plane: product/repository registry, architecture and dependency maps, shared contracts, capabilities, environment topology, release coordination, Factory references, governance and completion checkpoints.

KOVI AI remains the shared intelligence/orchestration layer. Within the unified product, each canonical domain owns its facts; enterprise Finance is the single source of truth for ledger, payments, balances and reconciliation. Legacy repositories are migration references, not parallel sources of truth for the new runtime.

## Canonical repositories

| Product | Repository | Role |
|---|---|---|
| Kovian | kovacsruan-stack/kovian | Unified white-label SaaS and engineering control plane |
| KOVI AI | kovacsruan-stack/kovi-ai | Embedded intelligence/orchestration layer |
| FitHub | QuiK000/FitHub | Application skeleton and migration reference |
| KOVIAN Forge 3D | planned | 3D creation and production surface |
| Kovian Fitness / Gestão / Finance | Existing local/GitHub sources | Migration references; not separate app shells in the unified product |

## Unified local application (migration in progress)

The unified SaaS application is being developed under `apps/web` and `apps/api` in this workspace. The FitHub source checkout is preserved at `integrations/FitHub` and is being adapted incrementally rather than mounted as a second app.

- `apps/web`: React/Vite workspace with OIDC Authorization Code + PKCE, typed tenant-scoped API client, live CRM/services/bookings/contracts/branding, universal resource catalog and retention insights. Any demo data remains isolated to the development-only demonstration path.
- `apps/api`: Spring Boot API with fail-closed OIDC/JWT security, active workspace discovery, tenant-scoped CRM/services/bookings, group-session enrollment/check-in, branding, resource catalog/booking assignments and explainable retention insights. V6 adds universal schedulable resources. CORS is configured through an explicit origin allowlist.
- `docs/KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md`: canonical product direction, shared domain boundaries, exclusions and migration sequence.
- `integrations/FitHub/KOVIAN_MIGRATION.md`: source-to-target plan and explicit exclusions.
- `integrations/fithub-migration.json`: machine-readable feature ownership and migration phases.

### Local verification

- Web: `cd apps/web`, `npm install`, `npm run build`.
- API: `cd apps/api`, `mvnw.cmd -B test` (wrapper files are included).
- PostgreSQL is required to run Flyway migrations and exercise tenant-scoped data endpoints end to end. Authentication stays fail-closed until a real OIDC issuer and tenant memberships are configured.

The current implementation is not production-ready. Browser storage is demo-only; tenant branding and business data must come from the authenticated server context. A contract is not a payment; all financial effects must go through the central enterprise Finance domain API with idempotency and audit.

## KOVI Intelligence Architecture

KOVI is governed as an intelligence platform rather than a single model. The platform registry covers core intelligence, multi-agent orchestration, memory/knowledge, research, evaluation, simulation, proactive intelligence, computer use, digital twin, autonomous development, security and operations. Runtime implementations remain versioned and are promoted only after tests, evidence and release gates pass.
## Quality and local QA standard

Every product change follows the same delivery gate: inspect the affected domain, implement the smallest production-safe change, run automated validation, run local browser QA for user-facing flows when applicable, review the diff, and only then promote the change.

### Canonical verification order

1. Static/type/compile validation
2. Unit and integration tests
3. Security and dependency checks
4. Local runtime verification
5. Local browser QA for frontend and end-to-end flows
6. Regression review against the ecosystem contracts
7. Commit with a focused message

Local QA is mandatory for UI changes. The browser should validate the actual running application rather than relying only on source inspection or build success. Backend-only changes still require the strongest applicable automated validation.

See docs/LOCAL_QA_STANDARD.md for the reusable checklist.

## Recent platform work — 2026-10-14

- Booking creation now enforces configured tenant weekly opening hours and date-specific closures/adjusted hours when a schedule is configured. Existing tenants without configured hours retain backward-compatible behavior.
- The Financeiro area now loads the tenant's real chart of accounts and recent ledger entries through the authenticated API. Authorized owners, admins and managers can create accounts and post simple balanced debit/credit journals.
- Accounting entries are not payment confirmations; balances are never fabricated. Resource-specific buffers are enforced when assigning shared resources; reconciliation, payables/receivables lifecycle, reversals and SaaS billing are still pending.
- Verification after these changes: API unit suite 54/54 passed; frontend production build passed; repository contracts 47/47 passed; platform validator passed; diff check passed. PostgreSQL integration tests were skipped because a temporary database could not bind a local port in this environment.

## Availability slot search — 2026-10-14

Added tenant-scoped authenticated availability search by date and active service, optionally constrained to a resource. It accounts for service duration, weekly hours, date exceptions, existing reservations, configured buffers, and active professional-resource capacity. The web API client exposes the endpoint. Times currently use an explicit UTC wall-clock fallback because per-tenant timezone configuration is not yet modeled; do not treat this as production-ready public booking.

## Tenant timezone configuration — 2026-10-14

Migration V9 adds a tenant-scoped IANA timezone setting. Authorized owners/admins/managers can set it from Agenda settings. Availability slot generation and booking-hours validation convert incoming instants to the configured tenant timezone before evaluating weekly hours and date exceptions. Tenants without a saved timezone use the incoming booking offset for legacy validation and UTC for slot search. Public booking and transactional slot holds remain out of scope.

## Finance correcting entries — 2026-10-14

Added a tenant-scoped, immutable relationship between an original ledger journal and its correcting entry. Owners/admins/managers can request an opposite debit/credit journal with an idempotency key and reason; the original is retained and marked REVERSED, the correction is audited, and account balances include both entries so the pair nets out. A second different correction for the same original is rejected. This is a ledger correction foundation, not reconciliation or payment reversal with a bank/provider.

## Latest local verification — 2026-10-14

The authenticated workspace now includes tenant-timezone settings, selectable availability search results that prefill the booking form, resource catalog/assignment controls, CRM retention indicators, finance account and journal operations, and auditable journal correction by opposite entry. The availability search respects service duration, business hours, date exceptions and resource capacity; booking creation remains the final validation boundary.

Latest verified results: API clean test suite 52/52 passed; frontend production build passed; repository contracts 46/46 passed; platform validator passed (2 canonical products, 5 contracts, 28 registered modules); git diff check passed. PostgreSQL integration tests still did not execute because their environment variables/database were not configured. No browser OIDC E2E or production deployment was performed.

## Atomic booking resource reservation — 2026-10-14

Booking creation accepts selected resource IDs, locks each requested resource, verifies active tenant ownership and buffer-aware conflicts, then writes the booking and its resource assignments in the same transaction. If a tenant has active professional resources, the API requires a professional to be selected. The availability UI passes the selected professional through to booking creation instead of waiting for a later assignment. Legacy tenants without configured professional resources keep their prior unassigned booking behavior.

Resource-aware booking creation now carries the selected professional/resource into the same API transaction that creates the booking and its resource assignments. The UI validates that a professional is selected when the workspace has active professional resources.

## Current verification — 2026-10-14

Latest checks: API unit suite 54/54 passed; frontend production build passed; repository contracts 47/47 passed; platform validator passed; diff check passed. Migrations V1–V10 were applied sequentially to a disposable PostgreSQL 16 instance. The PostgreSQL application integration class was compiled but skipped because this Windows environment does not permit binding a local port for the database test container. The new integration scenarios are present for CI or a database-enabled runner.


## Engineering continuation — ledger reporting and booking idempotency — 2026-10-14

- Added a tenant-scoped trial-balance endpoint derived from immutable posted/reversed journal lines. It reports per-account debits, credits and net debit, plus currency-separated totals so balances from different currencies are never added together.
- Connected the trial balance to the authenticated Finance workspace and added CSV export using the existing UTF-8 BOM, semicolon delimiter, quoting and spreadsheet-formula protection. No demo or fabricated amounts are used in live mode.
- Hardened booking idempotency: replay now compares the complete canonical resource reservation set, including an empty set, so reusing a key while silently changing the requested professional/resource is rejected.
- Added regression contracts and a PostgreSQL integration assertion that the correcting journal nets the trial balance to zero. PostgreSQL integration tests run on an isolated Docker network with no host port; disposable containers/networks are removed after the run.
- Production limitations remain: trial balance is not a substitute for receivables/payables, reconciliation, tax reports, bank settlement, or SaaS billing. Real OIDC browser E2E and production deployment remain unverified.


## Incremento técnico — 14/10/2026

- Agendamentos validam no servidor o início futuro, a duração real do serviço, o expediente e exceções do workspace; quando há profissionais cadastrados, a reserva do profissional é feita na mesma transação do agendamento.
- O financeiro agora permite consultar partidas contábeis e relações de estorno por lançamento, além de exportar lançamentos e balancetes por conta/moeda em CSV com proteção contra fórmulas de planilha.
- O endpoint GET /api/health/ready verifica conectividade com o banco e responde 503 sem revelar detalhes de infraestrutura quando a dependência não está pronta.
- CI inclui PostgreSQL 16 para testes de integração. Na validação local desta etapa, 15 testes de integração PostgreSQL passaram com as 11 migrações aplicadas em banco descartável.
- Limites ainda explícitos: fluxo público de agendamento, conciliação bancária e integração com pagamentos, cobrança SaaS, ferramentas reais do Kovi AI, E2E de navegador com OIDC e implantação operacional ainda precisam ser concluídos.


## Financeiro operacional — contas a receber/pagar

A migração V11 e a API FinanceDocumentController adicionam documentos a receber e a pagar com idempotência, vencimento, referência, contraparte, vínculo opcional a cliente e baixa parcial/total. A competência e cada baixa geram lançamentos contábeis balanceados no mesmo fluxo transacional; o sistema não afirma que uma transferência bancária ocorreu. A interface autenticada permite criar documentos, consultar saldo em aberto e registrar baixas com conta de caixa/banco compatível. Conciliação bancária, integração com adquirentes/bancos, cobrança automática e billing SaaS permanecem fora do escopo entregue.

O fluxo financeiro também permite cancelar um documento ainda aberto e sem baixas. O cancelamento cria uma partida de estorno vinculada à competência original, registra auditoria e preserva o histórico; documentos com baixas não podem ser cancelados por esse atalho.

A API normaliza falhas inesperadas em respostas HTTP 500 sem detalhes internos e inclui request IDs validados para correlação. O logging de fallback evita payloads, tokens, mensagens de exceção e SQL.

A imagem da API roda como usuário não-root, encerra de forma explícita em falta de memória e expõe healthcheck que valida a prontidão do banco via /api/health/ready. O endpoint não retorna detalhes de infraestrutura.


### Public booking

KOVIAN includes an opt-in public booking SPA at `/book/{tenantSlug}` with server-validated slots, temporary holds, and token-confirmed booking. Configure it through the authenticated tenant settings endpoint. See [`docs/PUBLIC_BOOKING_API.md`](docs/PUBLIC_BOOKING_API.md) for API examples, limits, and remaining production gates.
