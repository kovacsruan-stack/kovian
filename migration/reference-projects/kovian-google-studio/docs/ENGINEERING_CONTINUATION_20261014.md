# Continuidade de engenharia KOVIAN — 14/10/2026

## Linha de base
- Repositório: `D:\GitHub\kovian`, branch `main`, HEAD `a64ac28b8dfd`.
- Estado inicial já estava sujo: alterações staged/unstaged e muitos arquivos não rastreados. Nenhuma alteração anterior foi limpa ou sobrescrita.
- Aplicação unificada presente em `apps/api` (Spring Boot/PostgreSQL/Flyway) e `apps/web` (React/TypeScript/Vite).
- O container persistente `kovi-ai-local-kovi-ai-1` permaneceu em execução e não foi alterado.

## Alteração realizada neste lote
- Corrigido `scripts/validate-local.ps1`: caminhos absolutos fornecidos em `-ReportPath` agora são resolvidos corretamente; falhas ao gravar o relatório geram saída não zero em vez de serem silenciosamente ignoradas.
- Backup automático do editor preservado pelo SentinelX: `scripts/validate-local.ps1.bak.20261014-203946-191821`.

## Validações executadas
- Frontend: `npm run build` — APROVADO (TypeScript e Vite).
- Contratos Node: `node --test tests/*.test.mjs` — APROVADO, 86 testes, 0 falhas.
- Backend: `apps/api/mvnw.cmd -B test` — APROVADO, 93 testes executados, 0 falhas, 0 erros, 0 ignorados na execução observada.
- Validação local `scripts/validate-local.ps1`: 8 etapas aprovadas, 0 reprovadas, 4 ignoradas (3 validadores Ruby ausentes e configuração de integração PostgreSQL incompleta).
- Browser smoke de produção — APROVADO.
- Auditoria de dependências de produção `npm audit --omit=dev --audit-level=high` — APROVADO.
- Validador de contratos da plataforma — APROVADO.
- `git diff --check` e `git diff --cached --check` — APROVADOS.
- Regressão do caminho absoluto do relatório — APROVADA; o relatório temporário foi criado e lido com sucesso.
- PostgreSQL integration: NÃO EXECUTADO nesta validação; as variáveis `KOVIAN_TEST_DATABASE_URL`, `KOVIAN_TEST_DATABASE_USERNAME` e `KOVIAN_TEST_DATABASE_PASSWORD` não estavam configuradas.

## OIDC E2E
- Primeira tentativa com o stack Compose descartável falhou antes de iniciar a API porque o endpoint de discovery do Keycloak ainda não respondia corretamente. O script parou e removeu somente o stack Compose `kovian-oidc-e2e`.
- Uma segunda tentativa foi submetida ao SentinelX e permaneceu com estado de job `running` sem resultado final disponível no momento deste registro. Não declarar o E2E aprovado; verificar a notificação/job antes de repetir. A inspeção posterior não mostrou containers desse stack em execução.
- Portas relevantes 5432, 8080, 8081, 5173, 4173, 9000 e 9001 estavam sem listeners na inspeção inicial. O único container preexistente era `kovi-ai-local-kovi-ai-1`, preservado.

## Bloqueadores e próximos passos
1. Confirmar o estado final do job SentinelX `job_a6c22eccbad1`; não repetir enquanto estiver em execução.
2. Reexecutar PostgreSQL integration em banco realmente descartável e confirmar o número de testes executados, sem tocar em banco persistente.
3. Reexecutar o OIDC browser E2E com espera explícita pelo endpoint de discovery do Keycloak e limpar apenas o stack dedicado após a execução.
4. Adicionar cobertura unitária/integrada direta para `SaasBillingController` e testar sandbox Mercado Pago; contratos estáticos não substituem callbacks reais.
5. Avaliar a transação longa do checkout/cancelamento, que mantém bloqueio de banco durante chamadas HTTP ao provedor; considerar fluxo de estado/outbox e reconciliação antes de produção.
6. Completar testes de cobrança para pagamento recusado/pendente/aprovado, eventos duplicados/fora de ordem, pausa/cancelamento, reembolsos/chargebacks e divergência de valor/moeda.
7. Instalar/usar Ruby apenas se necessário para validar os três scripts de governança atualmente ignorados.

## Estado comercial e de produção
- Planos pagos continuam em rascunho/inativos conforme documentação e contratos; não ativar para venda sem aprovação comercial e validação de entitlements.
- Não foi feito deploy, commit, push, reset, troca de branch ou alteração de banco persistente.
- A aprovação do build e dos testes unitários/contratuais não equivale à prontidão para produção.


## Continuidade adicional — 14/10/2026 (segunda rodada)

- Acrescentado `SaasBillingControllerTest` com 7 testes de autorização e fail-closed: usuário STAFF não inicia assinatura nem checkout, checkout não usa e-mail não verificado, credenciais ausentes não tentam cobrar, webhook sem configuração falha fechado, assinatura inválida é recusada antes de acesso ao banco e URL de checkout só aceita HTTPS em host permitido do Mercado Pago.
- Resultado do backend após recompilação limpa: `mvnw.cmd -B -ntp clean verify` — 100 testes unitários executados, 0 falhas, 0 erros. Em seguida, a suíte completa foi executada com `KOVIAN_TEST_DATABASE_*` apontando para um banco PostgreSQL 16 descartável: 133 testes totais, incluindo 33 testes de integração PostgreSQL, 0 falhas/erros/ignorados; as 22 migrações Flyway foram aplicadas do zero. O container e a rede de teste foram removidos ao final. Sem as variáveis, a classe de integração fica corretamente ignorada fora do CI.
- Validação local complementar (`validate-local.ps1 -SkipApi`): 7 etapas aprovadas, 0 reprovadas e 4 ignoradas (três validadores Ruby indisponíveis e API omitida intencionalmente nessa execução). O relatório foi criado e lido com sucesso usando caminho absoluto em `%TEMP%\kovian-validation-20261014.json`; a suíte API completa com integração PostgreSQL foi validada separadamente.
- Frontend: build TypeScript/Vite aprovado; 87 testes Node aprovados; smoke test de navegador real aprovado; auditoria npm completa (incluindo dependências de desenvolvimento) sem vulnerabilidades; testes Python de governança aprovados; contratos da plataforma aprovados. Builds locais dos containers Docker web e API aprovados e smoke em execução real passou: Nginx serviu a SPA em HTTP 200, API conectou ao PostgreSQL descartável, aplicou migrações e retornou prontidão HTTP 200. Nenhuma imagem foi publicada.
- OIDC E2E real executado e aprovado com PostgreSQL e Keycloak descartáveis: login real, listagem do workspace autorizado, negação cross-tenant HTTP 403, criação de workspace pela API e interface, seleção do novo workspace, replay idempotente e conflito HTTP 409. Os containers/rede de teste e os processos locais iniciados para o teste foram encerrados.
- Criado `scripts/run-oidc-e2e.ps1`, um runner repetível com verificação de portas livres, espera por discovery OIDC, prontidão da API/Flyway, seed apenas no banco descartável, logs diagnósticos e limpeza limitada ao projeto Compose `kovian-oidc-e2e`. O próprio runner foi executado com sucesso.
- Atualizado `docs/LOCAL_OIDC_E2E.md` com a execução de um comando e seus limites.
- O container persistente preexistente não foi modificado. Nenhum commit, push ou deploy foi realizado.


## Continuation update — 2026-10-14 (closed-day regression and isolated verification)

- Fixed a public scheduling failure for configured closed weekdays. The weekly-hours mapper intentionally returns null when a weekday is closed; using Optional.stream().findFirst() on that null caused an HTTP 500. The controller now returns the mapped row safely, so a closed day produces an empty slot list.
- Added a PostgreSQL integration regression assertion for a closed weekday in the existing public-booking hold scenario.
- Added three focused billing controller tests: valid Mercado Pago HMAC signatures are bound to the request ID and provider object ID; stale, future and malformed signatures are rejected; billing return URLs allow HTTPS and local development only while rejecting unsafe URL components.
- Added scripts/run-postgres-integration.ps1 and docs/LOCAL_POSTGRES_INTEGRATION.md. The runner uses a unique PostgreSQL 16 container and ephemeral loopback port, sets CI mode so missing integration configuration fails rather than skips, restores process environment variables and removes only its own container.
- Added a Node contract test protecting the isolation and fail-closed behavior of that runner.
- Validation: API mvnw -B -ntp clean verify passed with 136 tests, 0 failures, 0 errors and 0 skipped; Flyway applied V1-V22 to a disposable PostgreSQL 16 database. The new closed-weekday integration regression passed as part of the 33 integration tests.
- Authenticated OIDC browser E2E passed against disposable PostgreSQL/Keycloak: login, authorized workspace listing, cross-tenant denial (403), self-service workspace creation in API/UI, selected workspace, idempotent replay and changed-input conflict (409). Disposable stack was removed.
- Web production build passed; 87 Node contracts passed before adding the two new runner-contract tests; platform validator and Python governance tests passed. Re-run Node tests, browser smoke and production dependency audit after this continuation before treating this checkpoint as fully closed.
- No commit, push, deployment, branch change, reset, or persistent database modification was performed.


## Final revalidation — 2026-10-14

- Node contracts: 89/89 passed, including the two new PostgreSQL-runner safety contracts.
- Web: TypeScript/Vite production build passed; real-browser smoke passed for the public-booking route, fail-closed API configuration, desktop/mobile horizontal overflow and runtime errors.
- Production npm dependency audit: 0 vulnerabilities.
- Platform validator: OK (2 canonical products, 5 contracts, 28 registered modules); Python governance: 3/3 passed.
- API clean verify with the disposable PostgreSQL 16 runner: 136/136 tests passed, including all 33 PostgreSQL integration tests; migrations V1-V22 applied from an empty schema.
- OIDC browser E2E passed and cleaned up its disposable PostgreSQL/Keycloak stack. Docker inspection afterward showed only the pre-existing healthy kovi-ai-local-kovi-ai-1 container.
- Git whitespace checks passed. Existing staged, unstaged and untracked work remains untouched apart from the intentional source/test/script/docs additions described above.


## Additional public-booking transaction hardening — 2026-10-14

- Fixed an expiration-state rollback bug: confirmHold previously changed an expired hold to EXPIRED and then threw ResponseStatusException, causing Spring's default transaction rollback to undo the status change. The endpoint now uses a dedicated HTTP 410 exception configured as noRollbackFor, so the terminal EXPIRED state commits while the API still returns Gone.
- Extended the PostgreSQL regression scenario to assert HTTP 410, persisted EXPIRED state, and absence of a booking when a hold is confirmed after expiry.
- Repeated the complete local validation after the change: API clean verify 136/136 passed (33 PostgreSQL integration tests, no skips); Node contracts 89/89 passed; web production build and browser smoke passed; production dependency audit reported zero vulnerabilities; platform validator and Python governance passed; staged/unstaged whitespace checks passed.
- Persistent Docker state remains unchanged; only the pre-existing healthy KOVI AI container was present after cleanup.


## Container packaging verification — 2026-10-14

- Built the API and web Docker images from the latest working tree using unique temporary validation tags; both builds passed.
- Removed only the temporary validation tags immediately after the build. No image was pushed, no deployment was performed, and the persistent KOVI AI container was not touched.


## Final contract-only regression pass — 2026-10-14

- Added two Node contracts for the closed-weekday null-mapper fix and the expired-hold no-rollback HTTP 410 behavior.
- Node suite now passes 91/91 with zero failures; git diff checks pass. API/PostgreSQL, web build, browser smoke, audit and OIDC E2E results remain as recorded above; the latest additions were tests/docs only.


## Checkpoint adicional — 15/10/2026

- Snapshot inicial confirmado: branch `main`, HEAD `a64ac28b8dfd`, working tree já sujo (2 staged, 17 unstaged, 252 untracked). Preservar todos os arquivos, backups e alterações preexistentes.
- `apps/web/src/lib/demo-domain.mjs`: extraídos parsers estritos de data ISO e hora, com validação de datas reais; conflitos agora usam minutos absolutos e detectam sobreposição que cruza meia-noite, inclusive reserva no dia seguinte. Dados ativos inválidos de hora/duração falham conservadoramente no intervalo relevante; reservas canceladas são ignoradas.
- `tests/web-demo-domain.test.mjs`: regressões para data impossível, sobreposição no dia seguinte e intervalos adjacentes sem colisão.
- Verificações executadas: Node 91/91; build web aprovado com 1.585 módulos; `scripts/run-postgres-integration.ps1` aprovado com PostgreSQL 16 descartável, Flyway V1–V22 e 136/136 testes, incluindo 33 de integração; npm audit de produção 0 vulnerabilidades; validador de contratos aprovado (2 produtos, 5 contratos, 28 módulos); Python 3/3.
- Observação: a execução isolada `mvnw test` sem variáveis de banco roda 103 testes e reporta 0 testes de integração; a execução canônica posterior com banco descartável completou a suite de 136/136.
- Baseline ponderada permanece 56,175%, sem reclassificar tarefa de produção por uma melhoria apenas no domínio local/demo. Release permanece bloqueado.
- Nenhum commit/push/deploy/reset/troca de branch; container persistente `kovi-ai-local-kovi-ai-1` não foi tocado. O container descartável `kovian-pg-it-29661c87c3` foi removido pelo runner.
