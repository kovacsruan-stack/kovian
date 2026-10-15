# KOVIAN Project Evolution

## Purpose

This file records the engineering evolution of the KOVIAN ecosystem control plane and the delivery gates used to coordinate its repositories.

## Current ecosystem

- Kovian: one white-label multi-tenant SaaS for service businesses, combining CRM, team, services, scheduling, contracts, enterprise finance, reporting and integrations.
- FitHub: starting application skeleton and migration source.
- KOVI AI: embedded intelligence/orchestration layer that uses tenant-scoped, permissioned domain tools.
- Kovian Fitness, Gestão and Finance source trees: migration references, not separate customer-facing product shells.

## Delivery standard

Every production change follows this order:

1. Inspect the affected repository and existing contracts.
2. Implement the smallest production-safe change.
3. Run static, type, compile and automated test validation applicable to the change.
4. Run security and dependency checks when applicable.
5. Run the real local runtime and Chromium browser QA for user-facing changes.
6. Review the diff and preserve unrelated work.
7. Commit with a focused message.
8. Promote only when validation evidence is available or a documented external blocker is isolated.

## Local QA

Chromium/Playwright is the canonical browser-validation approach for web products. Source inspection and build success do not replace runtime browser validation.

## Cross-repository principle

Domain repositories remain the source of truth for domain data. KOVI AI provides intelligence and orchestration. KOVIAN coordinates contracts, topology, compatibility and delivery without duplicating domain ownership.

## Change log

New evolution entries should record the date, affected repository, intent, validation evidence and any known blocker. Keep entries concise and factual.

## 2026-09-23 — Ecosystem continuous hardening

- Created isolated hardening branches for KOVI AI, KOVIAN Fitness, KOVIAN Finance and the control plane.
- Added durable continuation checkpoints to all four repositories.
- Preserved domain ownership and KOVI orchestration boundaries.
- Standardized the next validation order across products: static/type/compile → tests → security/dependencies → runtime → Chromium QA → cross-repository contract review.
- No cross-product production promotion is implied by these checkpoint commits.

## 2026-10-14 — Scheduling availability and finance ledger foundation

Implemented V7 tenant-scoped weekly business hours and date-specific calendar exceptions, with role-guarded writes, interval/slot/buffer configuration and audit events. Booking creation now applies configured opening hours and date exceptions; tenants without configured hours keep backward-compatible behavior. Configured buffers are applied only to appointments sharing the same assigned resource, avoiding false conflicts between independent professionals. Resource availability search still needs to expose buffer-aware slots.

Implemented V8 enterprise finance accounts and double-entry journals using NUMERIC(19,4), tenant-composite foreign keys, idempotency, balanced debit/credit validation, same-tenant active-account checks, audit events and account balance queries. Connected the authenticated Financeiro panel to real tenant account/journal APIs; owners/admins/managers can create accounts and post simple balanced journals. The UI clearly distinguishes accounting entries from confirmed payments.

Verification: API unit suite 54/54 passed; web production build passed; repository contracts 47/47 passed; platform validator passed; diff check passed. PostgreSQL integration tests were skipped because the disposable container could not bind a local port in this environment. No browser E2E or production deployment was performed.

Limitations: public slot generation, timezone policy, buffer-aware availability search and notification outbox are pending. Finance remains a ledger foundation: reversal workflows, reconciliation, accounts receivable/payable lifecycle, payment-provider integration, cash-flow reporting and SaaS billing are incomplete. OIDC browser QA, race/load testing, observability, backup restoration and production deployment remain open.

## Tenant timezone configuration — 2026-10-14

Migration V9 adds a tenant-scoped IANA timezone setting. Authorized owners/admins/managers can set it from Agenda settings. Availability slot generation and booking-hours validation convert incoming instants to the configured tenant timezone before evaluating weekly hours and date exceptions. Tenants without a saved timezone use the incoming booking offset for legacy validation and UTC for slot search. Public booking and transactional slot holds remain out of scope.

## Finance correcting entries — 2026-10-14

Added a tenant-scoped, immutable relationship between an original ledger journal and its correcting entry. Owners/admins/managers can request an opposite debit/credit journal with an idempotency key and reason; the original is retained and marked REVERSED, the correction is audited, and account balances include both entries so the pair nets out. A second different correction for the same original is rejected. This is a ledger correction foundation, not reconciliation or payment reversal with a bank/provider.

## 2026-10-14 — Availability UX, tenant timezone and finance correction

Connected the availability search to the authenticated workspace and made returned slots selectable to prefill the booking form. Added the tenant resource catalog, per-booking resource assignment controls, and retention insights with methodology/no-automatic-campaign messaging. The booking UI now exposes the tenant's configured timezone and the schedule settings already stored by the backend.

Finance now supports auditable journal correction through an opposite entry while preserving the original journal; the UI distinguishes accounting entries from payment settlement. Idempotency comparison covers the posted line details.

Verification: API clean test suite 52/52 passed; web production build passed; repository contracts 46/46 passed; platform validator passed; git diff check passed. PostgreSQL integration tests remain skipped without configured test database environment variables. Browser/OIDC E2E and production deployment have not been performed.

Remaining work includes public booking/slot holds, race-safe capacity reservation, resource availability edge cases, receivables/payables, reconciliation, payment provider integration, SaaS billing, Kovi AI guarded tool execution, observability and production readiness.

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


## 14/10/2026 — Inspeção financeira e prontidão operacional

- Criado endpoint tenant-scoped para inspecionar as partidas de um lançamento financeiro, incluindo conta, direção, valor, memo e referências de estorno/lançamento estornado.
- Interface financeira ganhou expansão de partidas, referências cruzadas de estorno e exportações CSV para lançamentos e totais por moeda; valores continuam derivados exclusivamente do livro-razão.
- Criado GET /api/health/ready com teste SELECT 1, resposta 503 em falha de banco e sem exposição de mensagens de infraestrutura.
- Testes de integração executados em PostgreSQL 16 descartável: 14/14 passaram; migrações V1–V10 aplicadas do zero. Testes locais regulares da API, build web e contratos foram executados novamente.
- Sem commit, push, reset ou limpeza do working tree.


## 14/10/2026 — Contas a receber/pagar

- Integrada a migração V11 com documentos financeiros tenant-scoped e alocações de baixas parciais/totais.
- Competência e baixas criam partidas balanceadas no livro-razão; validação de conta, moeda, limite em aberto, acesso por tenant e chaves idempotentes.
- Interface autenticada agora cria documentos, lista valores totais/baixados/em aberto, oferece baixa parcial/total e exporta CSV.
- Teste de integração PostgreSQL confirma receivable/payable, replay idempotente, baixa parcial, baixa total, rejeição de excesso, isolamento por tenant e balancete equilibrado.

### Revalidação de fechamento desta sessão

- API unit/controller: 59 testes passaram; classe de integração PostgreSQL executada separadamente: 15/15 passaram em PostgreSQL 16 com V1–V11.
- Web: build TypeScript/Vite aprovado; 53 contratos Node aprovados; validador de plataforma OK; validação de whitespace aprovada.
- Governança Python: 3/3; imagens Docker web/API construídas; configuração Compose validada.
- OIDC real, browser E2E, teste de carga, integrações bancárias e deploy continuam pendentes.
- Adicionado cancelamento de documento aberto sem baixas: cria estorno imutável da competência, grava auditoria e bloqueia cancelamento de documentos já baixados. Integração PostgreSQL passou a 16/16 testes.

## 14/10/2026 — Hardening de erros da API

- Adicionado fallback global para exceções inesperadas: HTTP 500 com contrato estável, request ID validado e sem expor SQL, stack trace, mensagem interna ou credenciais.
- Log de correlação registra apenas request ID e classe da exceção; não registra payload, token ou mensagem.
- Teste unitário e contrato de regressão adicionados.
- Validação após a alteração: API 61/61 testes unit/controller, web build, auditoria de dependências de produção sem vulnerabilidades, contratos Node 54/54, validador de plataforma e 3/3 testes de governança Python aprovados. Integração PostgreSQL será reexecutada ao fechar a etapa.

## 14/10/2026 — Healthcheck do container API

- Imagem de runtime continua não-root e agora declara HEALTHCHECK consultando /api/health/ready, que testa conectividade do banco sem revelar detalhes internos.
- JVM usa ExitOnOutOfMemoryError para evitar processo aparentemente vivo após OOM.
- Smoke test em Docker confirmou migrações V1–V11, readiness com PostgreSQL descartável, fail-closed sem issuer/audience OIDC (403), healthz do web, headers de segurança e shell SPA.


## Fechamento da sessão — 14/10/2026

- Fallback global para exceções inesperadas da API com envelope 500 estável e logging sem mensagens/payloads sensíveis.
- Imagem API hardened: usuário não-root UID 10001, healthcheck HTTP de prontidão do PostgreSQL e ExitOnOutOfMemoryError.
- Smoke test real em Docker: API ficou healthy após aplicar V1–V11 em PostgreSQL 16; sem OIDC, rotas protegidas retornaram 403; web confirmou healthz, shell SPA e headers de segurança.
- Revalidação: API unit/controller 61/61; integração PostgreSQL 16/16; contratos Node 55/55; governança Python 3/3; build web; npm audit de produção sem vulnerabilidades; validador de plataforma e diff check aprovados.
- Estimativa consolidada do produto universal completo: 40%. Continua não liberado para produção até OIDC browser E2E, booking público/holds, integrações bancárias/billing, Kovi AI com ferramentas reais e testes operacionais.

## 2026-10-14 — Legacy booking capacity concurrency guard

- Corrected the fallback schedule used by tenants that have not configured professional resources: booking creation now serializes through a tenant-row lock before checking the shared time slot, preventing two concurrent requests from consuming the same single-capacity slot.
- Conflict checks include the tenant's configured buffer for the local weekday and use the tenant IANA timezone when configured. Explicit resource-based bookings keep the existing deterministic resource-row locking and can proceed in parallel on different professionals.
- Added a PostgreSQL integration regression test that races two different customers for the same legacy slot and expects exactly one booking to succeed; adapted the resource-overlap scenario to use separate professionals before competing for a room.
- This is not public booking or a slot-hold implementation; those still require abuse controls, expiring holds, and transactional confirmation semantics.
## 2026-10-14 — Tenant-local resource buffer consistency

- Resource assignment now chooses the configured buffer by the tenant's IANA timezone weekday, matching booking creation and slot search instead of relying on the request's arbitrary UTC offset.
- Legacy tenants without a stored timezone retain the booking timestamp's offset as the compatibility fallback.
## Final validation after scheduling hardening — 2026-10-14

- API full suite with disposable PostgreSQL 16: **78/78 passed**, including 61 unit/controller tests and 17 PostgreSQL integration tests; Flyway V1–V11 applied successfully from an empty schema.
- Web `npm run check`: production TypeScript/Vite build passed, **55/55 Node contract tests passed**, production dependency audit reported **0 vulnerabilities**.
- Platform contract validator passed (`ok: true`, 2 canonical products, 5 contracts, 28 registered modules); Python governance tests **3/3 passed**; `git diff --check` passed.
- Regression coverage includes concurrent legacy single-capacity booking attempts: exactly one booking can claim the same slot. Resource assignment buffers now follow the tenant-local IANA timezone.
- Validation was performed with a disposable database and isolated Docker network; both were removed. The pre-existing `kovi-ai-local-kovi-ai-1` container remains healthy and untouched.
- No production deployment, commit, push, reset, branch change, or working-tree cleanup was performed. Overall product completion estimate remains **40%** because public booking/holds, real OIDC browser E2E, bank/payment reconciliation, SaaS billing, guarded Kovi AI tools, and operational production gates remain incomplete.
## 2026-10-14 — Public booking and expiring slot holds (backend increment)

- Added migration V12 with public-booking settings (disabled by default), expiring holds, token hashes, tenant-scoped constraints/indexes, and hashed-client request throttling.
- Added public service listing and availability endpoints, plus transactional hold creation and confirmation. Confirmation tokens are cryptographically random, returned only once, and stored as SHA-256 hashes; tenant-scoped idempotency prevents duplicate bookings on confirmation replay.
- Added owner/admin/manager settings endpoints. Public routes are explicitly allowlisted for GET/POST only; all other API paths retain existing authentication rules. Rate limits are persisted per tenant and client-address hash; raw client addresses and raw confirmation tokens are not stored.
- Active holds are included in public and authenticated availability, resource assignment conflict checks, and authenticated booking conflict checks. Public holds lock the tenant or professional resource to coordinate with existing booking writes.
- PostgreSQL integration coverage now exercises hold creation, overlapping hold rejection, confirmation, and replay returning the same booking.
- This increment is backend functionality, not full release readiness: the public booking frontend, verified trusted-proxy client identity, notification delivery, explicit hold cancellation/cleanup policy, production monitoring and load tests still remain.
## Public booking UI increment — 2026-10-14

- Added a standalone `/book/{tenantSlug}` SPA route that loads public services, searches server-validated availability, collects customer details, creates a temporary hold, and confirms using the one-time bearer token returned by the API. The token is held in page memory and is not persisted to browser storage.
- Added an authenticated management panel for owners/admins to enable or disable public booking, configure the booking horizon, minimum notice and hold duration, and copy the tenant-specific public URL.
- Frontend production build and dependency audit passed after the new route. PostgreSQL integration tests validate the backend hold/confirm lifecycle; a real browser end-to-end test and production proxy/network validation remain release gates.
- Revised qualitative completion estimate: overall product **43%** (previous estimate 40%); scheduling/availability **78%** (previous estimate 70%). This reflects the new backend + SPA + settings slice, not a production-readiness claim.
## 2026-10-14 - Public hold cancellation

Public booking now supports cancellation of an active temporary hold using its one-time confirmation token. The web flow calls the server to release the slot; the API rejects cancellation of terminal holds and safely replays cancellation for an already cancelled hold. PostgreSQL integration coverage checks cancellation and replay. Full verification: API 79/79 with disposable PostgreSQL 16, web build + 57/57 Node tests, 0 production dependency vulnerabilities, platform contracts valid, and diff check clean. Overall estimate: 44%; Agenda/availability: 80%. Production ingress, browser E2E, notifications, cleanup policy, load/security tests and remaining finance/Kovi AI integrations are still open.

## 2026-10-14 - UI visual and functional audit

Cleaned duplicate demo CTAs, removed the redundant Reports destination and nonfunctional demo controls, removed duplicate refresh and edit-dialog close actions, and collapsed advanced schedule/resource panels. Frontend validation passed (58/58 Node tests, build and dependency audit), platform validator and 3 Python platform tests passed. Real-browser screenshot/E2E validation remains open.

### 2026-10-14 - Scheduled public booking cleanup

Added a 60-second scheduled maintenance task to mark expired public holds and prune stale hashed-client rate-limit records. Historical hold rows remain intact. Added unit and repository contract coverage and documented tunable intervals. Validation was green for Maven tests, frontend build/contracts, platform validator, Python governance tests, and diff check; PostgreSQL integration tests were not run by the plain Maven command.
### 2026-10-14 - Cleanup integration verified

The full API suite passed 80/80 with PostgreSQL integration enabled against a disposable PostgreSQL 16 database; Flyway V1-V13 applied from an empty schema. Integration coverage now verifies stale holds are marked expired, stale rate-limit rows are removed, and hold history is preserved. The database container was removed after the run.

### 2026-10-14 - Auditoria de workspace e correção de duplicidade financeira

A tela de auditoria agora permite filtrar por ação, pesquisar os eventos carregados, expandir metadados e exportar CSV com a sanitização existente. O formulário global de baixa deixa de aparecer em paralelo ao formulário contextual do documento. Cobertura adicionada; frontend 61/61, API 80/80 com PostgreSQL 16 e Flyway V1-V13, governança Python 3/3 e auditoria de dependências sem vulnerabilidades de produção. Estimativa global ajustada de 44% para 45%; não representa prontidão para produção.


### 2026-10-14 - Filtros server-side para auditoria

A API de auditoria recebeu filtros parametrizados por ação, texto, intervalo temporal e paginação limitada, sempre com escopo de tenant e autorização OWNER/ADMIN. O console carrega até 100 eventos recentes; a exportação continua declaradamente limitada ao conjunto carregado. Adicionei testes unitários e asserts no cenário PostgreSQL e documentação específica do endpoint.


### 2026-10-14 - Auditoria server-side integrada ao console

O console usa agora os parâmetros da API para pesquisar e filtrar eventos no workspace, navegar por páginas de até 100 eventos e exportar somente a página atualmente exibida. A busca não fica limitada aos eventos da página carregada; a API aplica ação/busca no banco antes da paginação. Testes de contrato atualizados para refletir a navegação paginada e a mensagem de escopo do CSV.


- 2026-10-14: auditoria administrativa ligada aos filtros server-side por ação, busca e datas, com paginação de 100 eventos e exportação CSV limitada à página visível; validação de intervalo invertido e adaptação responsiva dos controles.


- Validação final desta etapa: `mvn clean verify` com PostgreSQL 16 descartável passou (**83/83 testes**, incluindo 18 testes de integração; Flyway V1-V13 aplicadas do zero); frontend build + **61/61 testes Node** + auditoria de dependências de produção (0 vulnerabilidades), governança Python **3/3**, validador de contratos e `git diff --check` passaram. O container persistente Kovi AI permaneceu saudável.
- Estimativa funcional global revisada de **45% para 46%**, pela entrega e validação real de busca/paginação de auditoria no servidor e sua integração no console. Ainda não é prontidão de produção: ferramentas operacionais governadas do Kovi AI, pagamentos/bancos, cobrança SaaS, OIDC real, E2E em navegador, segurança/carga e recuperação de backup continuam pendentes.

- Estimativa funcional global: 46%, com progresso incremental na auditoria operacional; ainda faltam ferramentas de execução controlada do Kovi AI, integrações financeiras externas, billing SaaS, E2E real e gates operacionais de produção.

- 2026-10-14: KOVI governed tool workflow V14 added for customer creation with tenant-scoped idempotency, independent OWNER/ADMIN approval, atomic CRM write + audit, rejection, queue visibility controls, authenticated UI and PostgreSQL integration tests. Overall estimate: 48%; external integrations, SaaS billing, full E2E and production operations remain open.

- 2026-10-14: backup and restore verification scripts added; end-to-end dump/restore passed against isolated PostgreSQL 16 with Flyway v14, checksum and schema verification. No persistent containers were changed.

- 2026-10-14: added V15 SaaS billing data model and free-plan subscription API/UI, explicitly separate from tenant finance and fail-closed for paid checkout pending a real provider.

- Completion estimate: 50%, based on newly validated KOVI approval flow, backup/restore drills and the V15 SaaS free-plan foundation. Paid checkout/provider webhooks, server-side entitlements, browser E2E and production operations remain incomplete.

- UI isolation hardening: tenant-bound audit/KOVI/SaaS panels suppress stale rows while switching workspaces and only render data once the current tenant query resolves.


- 2026-10-14: KOVI queue approvals/rejections now have a separate review and confirmation step; pending arguments open for inspection before execution. Added PostgreSQL integration test for requester/admin queue visibility and cross-tenant isolation. Clean verification on disposable PostgreSQL 16 applied V1-V15 and passed 95/95 API tests; web build + 69/69 Node tests and production dependency audit (0 vulnerabilities) passed. Functional estimate held at 50% because major provider, entitlement and browser E2E gates remain.


- 2026-10-14: added Playwright Chromium smoke test for the built production SPA; local Chrome verified the public booking route, fail-closed API configuration state and absence of uncaught runtime errors. Added the same test to application CI. Full authenticated desktop/mobile E2E and visual screenshot review remain open.

- Browser smoke extended to desktop and 390px mobile viewport overflow checks; local Chrome passed. Overall functional estimate moved from 50% to 51% for approval UX hardening and repeatable browser verification, not production readiness.

## 2026-10-14 - KOVI governed tools validation checkpoint

- Re-inspected the existing KOVI governed-tool API, V14 schema, web API client, approval UI, documentation and integration scenarios. Existing changes were preserved; no unrelated product files were rewritten.
- Revalidated the workspace: API Maven tests 69/69; web TypeScript/Vite build passed; root Node contracts 69/69; Python tests 3/3.
- Applied migrations V1–V15 in order against a disposable PostgreSQL 16 instance with no persistent volume and no published port. All SQL completed, including V14 tool runs/approvals and V15 SaaS billing; kovi_tool_runs was present afterward. Temporary container removed.
- A separate live PostgreSQL integration run was attempted but could not start because Windows denied binding a temporary loopback port. The existing integration suite therefore remains unverified in this host session; raw migration application is not a substitute for Flyway plus API integration tests.
- Persistent container kovi-ai-local-kovi-ai-1 remained healthy. No commit, push, branch switch, reset, clean or deployment.


## 2026-10-14 — KOVI tool ledger integrity hardening

- Added migration `V16__kovi_tool_run_integrity_constraints.sql`: database-enforced independent approver, nonblank idempotency key, and SHA-256 fingerprint format.
- Added an integration regression case proving a direct SQL attempt to self-approve a pending run is rejected and the run remains pending.
- Applied SQL migration files V1–V16 sequentially via psql against disposable PostgreSQL 16; all statements succeeded and the V16 constraints were inspected. This validates SQL application, not a Flyway-driven API integration run. The disposable container was removed.
- Revalidation: API clean test **69/69**; frontend production build passed (1,584 modules); Node tests **69/69**; Python **3/3**; platform contract validator passed; `git diff --check` passed.
- PostgreSQL integration tests were compiled but not executed in this run because the integration database environment variables were not configured. This is not represented as live integration coverage.
- No commit, push, deployment, reset, branch switch or working-tree cleanup. Existing work and the persistent KOVI AI container were preserved.


## 2026-10-14 — KOVI approval and idempotency security pass

- V16 now enforces independent approver membership, rejects keys containing only whitespace (including tab/newline), and enforces a lowercase 64-character SHA-256 request fingerprint.
- KOVI operation replay now checks that the authenticated membership is the original requester before returning the existing run. Same-tenant cross-member key reuse returns 409.
- Added regression tests for cross-member replay, direct SQL self-approval, whitespace-only keys, malformed request hashes, and blank/oversized API keys.
- Isolated PostgreSQL 16 + Flyway `clean verify` passed on the current source: 16 migrations applied; **99 API tests passed, including 28 PostgreSQL integration tests**.
- Browser smoke passed; web production build passed; npm production audit found 0 vulnerabilities; Node 69/69, Python 3/3, platform contract validation and diff checks passed. Both API and web Docker images built locally without publishing.
- No commit/push/deploy/reset/branch switch/working-tree cleanup. Persistent KOVI AI container preserved.
- Remaining production blockers: real OIDC/provider provisioning, authenticated browser E2E, additional operational KOVI tools, full provider integrations, observability and tested recovery.


## 2026-10-14 — Validador local do control plane

- Adicionado `scripts/validate-local.ps1`, um orquestrador PowerShell para validação local no Windows sem depender de créditos do GitHub Actions. Ele executa `git diff --check`, contratos da plataforma, testes Node, testes de governança Python, build de produção web, auditoria de dependências, browser smoke e `mvnw clean verify` da API; opcionalmente constrói as imagens Docker sem publicá-las.
- Adicionado relatório JSON por etapa com status, código de saída e duração. O relatório diferencia explicitamente o ambiente PostgreSQL de integração como `skipped` quando URL, usuário ou senha não estão configurados, evitando confundir testes unitários com integração de banco.
- Validação real do script: parser PowerShell passou; execução completa passou em 8 etapas, 0 falhas e 4 verificações explicitamente ignoradas (3 gates Ruby porque Ruby não está instalado no host Windows e a integração PostgreSQL porque as variáveis de conexão não estão configuradas no host). Node: 69/69; Python: 3/3; build TypeScript/Vite: passou (1.584 módulos); browser smoke: passou; auditoria de dependências de produção: 0 vulnerabilidades; API `clean verify` no host: 71/71 testes executados, sem alegar integração PostgreSQL nessa execução.
- Revalidação integrada nesta rodada: container PostgreSQL 16 descartável, sem porta publicada, Flyway aplicou V1–V16 do schema vazio e `mvnw clean verify` passou **99/99 testes**, incluindo os **28 testes PostgreSQL**. O banco, a rede e o container Maven temporários foram removidos; o container persistente KOVI AI continuou saudável. A rodada não alterou código de produto; o foco foi tornar a validação repetível e transparente no Windows.
- Preservados branch, alterações existentes e container persistente KOVI AI. Nenhum commit, push, deploy, reset ou troca de branch foi realizado.
- Percentual funcional global permanece em **41%**: esta entrega melhora a engenharia de validação, mas não fecha os bloqueios de OIDC real, E2E autenticado, integrações externas, observabilidade e prontidão operacional.


## 2026-10-14 — Diretório de equipe: filtros e paginação seguros

- Evoluído GET /api/tenants/{tenantSlug}/team para aceitar q (nome/e-mail), role, status, limit e offset, mantendo a autorização exclusiva de OWNER/ADMIN e a resolução do tenant a partir da identidade OIDC validada.
- Filtros de papel/status são normalizados e validados por allowlist; a pesquisa usa parâmetros SQL vinculados e escapa curingas %, _ e barra invertida, sem concatenar valores do usuário na consulta.
- Paginação limitada a limit=1..100 e offset=0..10000; busca limitada a 160 caracteres. Membros e convites continuam restritos ao tenant resolvido e a estados elegíveis.
- Mantida sobrecarga Java de compatibilidade para chamadores internos existentes. Adicionados testes para autorização, filtros normalizados, pesquisa com curingas, filtros inválidos e limites de paginação.
- Validação: TenantTeamControllerTest passou 5/5; Maven clean verify passou com 76 testes executados, 0 falhas e 0 erros. A classe de integração PostgreSQL foi descoberta, mas executou 0 testes porque as variáveis de banco não estavam configuradas nesta execução.
- Esta entrega acrescenta uma capacidade operacional real do produto; não habilita convites nem alteração de papéis, que seguem bloqueados até existir provisionamento confiável de identidade.

- Estimativa funcional global atualizada de 41% para 42% por duas melhorias de produto verificadas: diretório de equipe com filtros/paginação no backend e cliente web tipado, e limites/escape de curingas na pesquisa de clientes. Isso não significa prontidão de produção; OIDC real, integrações e E2E autenticado seguem pendentes.


## 2026-10-14 — Verificação integrada após melhorias de equipe e CRM

- Executado Maven clean verify em container Maven separado, conectado por rede Docker isolada a um PostgreSQL 16 descartável sem porta publicada. Flyway migrou o schema atual e o resultado foi **104 testes aprovados, 0 falhas, 0 erros e 0 ignorados**, incluindo a suíte PostgreSQL.
- Build web de produção aprovado com 1.584 módulos; Node 69/69; Python 3/3; browser smoke passou para rota pública, configuração fail-closed e overflow desktop/mobile; auditoria npm de dependências de produção: 0 vulnerabilidades; contratos de plataforma aprovados; git diff --check aprovado.
- Container PostgreSQL temporário e rede isolada foram removidos após a execução. O container persistente KOVI AI não foi alterado. Nenhum commit, push ou deploy foi realizado.
- Percentual funcional global: **42%**. A entrega acrescenta filtros/paginação do diretório de equipe e validação mais estrita da pesquisa de clientes. O produto ainda não está pronto para produção: falta configurar e validar o provedor OIDC real, E2E autenticado completo, provisionamento de membros, integrações financeiras/provedores, observabilidade e recuperação de desastre verificada.


## 2026-10-14 — Self-service onboarding and white-label logo validation

- End-to-end customer journey now includes public landing/demo, plan intent carried through OIDC login, verified-email workspace provisioning, OWNER membership, business profile/timezone, server-persisted server-persisted tutorial preferences, auto-opened guided tutorial on first visit, branding and logo controls, and data-driven onboarding checklist.
- Fixed a live OIDC defect found by browser E2E: React StrictMode could attempt to redeem the same one-time authorization code twice. A shared in-flight callback promise eliminated the duplicate token exchange; repeated authenticated E2E passed without an OIDC token error.
- Added tenant logo storage migration V22 and API/frontend for PNG/JPEG upload, preview, retrieval and deletion. The API validates actual decodable raster contents, 512 KiB and 2048 × 2048 limits, stores a SHA-256 digest, checks OWNER/ADMIN, audits mutations, and serves a public logo only while public booking is enabled.
- Executed a fresh PostgreSQL 16 validation database; Flyway applied V1–V22 and Maven clean verify passed 126/126 tests, including 33 PostgreSQL integration tests. The integration suite includes logo persistence, public booking gate, deletion and audit. The disposable database was removed afterward.
- Web production build passed, Node contract tests 86/86, browser smoke passed, production dependency audit reported zero vulnerabilities, authenticated OIDC browser E2E passed, including workspace creation through the actual UI and selection of the newly created tenant, and git diff check passed.
- Updated test fixtures to use tenant-local timezone and unique plan versions; adjusted finance tests to grant advanced report entitlement only for scenarios that exercise that report. Basic finance remains available if the advanced trial-balance endpoint returns 403.
- Estimated overall functional scope moves to 48%. Commercial release is still blocked by OIDC self-registration, full one-wizard activation to first booking, transactional email delivery, inactive paid plans and Mercado Pago sandbox/reconciliation/refund/dunning/monitoring gates, and AI quota/automation enforcement.
- No production migration, deployment, commit, push, branch switch, reset or working-tree cleanup was performed. The temporary Keycloak/PostgreSQL E2E stack was removed and the persistent KOVI AI container was preserved.
