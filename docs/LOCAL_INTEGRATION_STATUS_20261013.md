# Local integration status — 2026-10-13

## Working location

Primary workspace: `D:\GitHub\kovian`

The original local Kovian control-plane tree was preserved; it already contained many unrelated staged, modified and untracked files. The unified app scaffold was copied into the previously absent `apps\web` and `apps\api` directories from the existing development branch using a separate Git worktree at `D:\GitHub\_workspaces\kovian-unified-worktree`. The original local main worktree was not reset or force-switched.

FitHub reference checkout: `integrations\FitHub`, remote `https://github.com/QuiK000/FitHub.git`, branch `master`, initial commit `77552f1a58715875c57aab3fad700b99caf35af3`. User confirmed authorization in chat; see `integrations\FitHub\AUTHORIZATION_NOTE.md`.

## Implemented locally

- Added unified web/API scaffold under `apps\`.
- Added the canonical Planos e contratos screen to the existing web navigation rather than creating a second dashboard or customer menu.
- Added local demo contract creation, filtering, status changes and explicit messaging that contract changes do not create financial transactions.
- Added group sessions inside the existing Agenda screen, with capacity, waitlist and attendance simulation in browser-local demo data.
- Added Flyway V3 tables for membership contracts, group sessions and enrollments with tenant-scoped composite foreign keys.
- Added API endpoints for listing/creating contracts, listing/creating group sessions, enrolling customers/waitlisting when full, and check-in. These routes remain fail-closed unless OIDC is configured and require an active tenant membership. Session capacity allocation locks the session row.
- Updated the fitness product manifest so fitness operations are an optional vertical and financial records remain owned by `kovian-finance`.
- Added FitHub migration map, machine-readable feature ownership, authorization note and README references.
- Added Maven wrapper files to `apps\api` so local API tests can run without a globally installed Maven.

## Validation

- Web: `npm install --no-audit --no-fund` completed and the first `npm run build` passed before the latest group-session UI additions. A second build is in progress; update this record after it finishes.
- API: Java 21 is available. The first Maven test run exposed that the MVC test did not import the actual security configuration; the test was corrected to import it and to expect the actual 403 denial response. A follow-up Maven test run is/was in progress; do not mark API validation complete until its result is confirmed after the latest API edits.
- PostgreSQL/Flyway end-to-end tests, authenticated OIDC integration, browser QA, production deployment and finance-provider integration have not been verified.
- No local project changes have been pushed to GitHub as part of this local-first batch.

## Remaining high-priority work

1. Confirm web build and API tests after the latest edits; fix all compile/test failures.
2. Add integration tests for tenant isolation, membership lifecycle, session capacity concurrency and waitlist promotion.
3. Connect the UI to API using real OIDC/tenant context; remove demo localStorage as the operational source of truth.
4. Add the approved Finance domain adapter; never write directly to the finance ledger from memberships or KOVI.
5. Port CRM/services, notifications, analytics and team behavior from the other local repositories without duplicate menus/screens.
6. Review the diff and prepare a clean integration branch/commit set before any push; do not mix the pre-existing dirty main worktree changes.


## Retomada com SentinelX online — 2026-10-13 17:10 BRT

- Host `RUAN-NOTE` reconectado e operacional.
- Workspace principal `D:\GitHub\kovian` está em `main`, não na branch de integração; há 2 alterações staged, 10 modificadas e 80 não rastreadas. Nenhuma limpeza, reset, checkout ou push foi feito.
- Build web executado: `npm run build` — PASSOU (TypeScript + Vite, 1.577 módulos).
- API executada com `mvnw.cmd -B clean test` — PASSOU após adicionar `TenantAccessServiceTest` com três verificações fail-closed. Total: 6 testes, 0 falhas, 0 erros.
- A UI ainda usa `localStorage` e não tem chamadas `fetch` na pasta `apps/web/src`; portanto, a integração web/API continua pendente e os dados do navegador seguem sendo demo.
- Testes de isolamento multi-tenant com PostgreSQL, concorrência de capacidade, OIDC real e QA de navegador ainda não foram comprovados.
- O workspace `D:\GitHub\_workspaces\kovian-unified-worktree` está detached em `00bce734` e tem alterações próprias de linha final/working tree; não foi alterado nem usado para commit.
- Migrações verificadas em PostgreSQL 16 descartável: Flyway V1, V2 e V3 aplicadas com `success=true`; a aplicação iniciou e `GET /api/health` respondeu HTTP 200 com `status=ok`. Container e processo de validação foram encerrados e removidos.
- Sem commit/push nesta retomada. O teste novo foi adicionado apenas no workspace local principal; manter o diff separado da consolidação anterior antes de preparar a branch correta.


## Lote de correção crítica e validação — 2026-10-13 17:18 BRT

### Alterações
- `apps/api/src/main/java/com/kovian/api/membership/MembershipController.java`: `PATCH /memberships/{id}/status` agora aplica a regra de estado terminal diretamente no `UPDATE` (`status NOT IN ('CANCELLED', 'EXPIRED')`), eliminando a corrida entre leitura e atualização que poderia reativar contratos terminais.
- Novo `apps/api/src/test/java/com/kovian/api/membership/MembershipControllerTest.java`: testes para negar reativação de contrato cancelado e retornar 404 para contrato inexistente/fora do tenant.
- `products/kovian-fitness/manifest.json`: alinhado o manifesto aos IDs canônicos existentes em `registry/modules.yaml`; capacidades específicas (equipe, sessões em grupo, capacidade, lista de espera e presença) permanecem descritas como capabilities, sem criar módulos duplicados. Fonte de verdade voltou a `fitness` e o modelo de vendas a `booking-and-membership-linked`, coerentes com os contratos de produto e testes existentes.

### Validação após as alterações
- `cd apps/api && .\mvnw.cmd -B clean test` — PASSOU: 8 testes, 0 falhas, 0 erros (HealthControllerTest 3, MembershipControllerTest 2, TenantAccessServiceTest 3).
- `cd apps/web && npm run build` — PASSOU: TypeScript e Vite; 1.577 módulos.
- `node --test tests\autonomous-project-contract.test.mjs tests\product-definition-contract.test.mjs` — PASSOU: 8/8; dois testes que haviam falhado antes da correção do manifesto agora passam.
- `node scripts\validate-platform-contracts.mjs` — PASSOU: 4 produtos, 5 contratos, 24 módulos registrados.
- `python -m unittest discover -s tests -p 'test_*.py' -v` — PASSOU: 3 testes.
- `ruby scripts\validate_registry.rb` e `ruby scripts\validate_platform_foundations.rb` — BLOQUEADOS: Ruby não está instalado/no PATH neste host.
- PostgreSQL 16/Flyway V1–V3 e `GET /api/health` HTTP 200 foram aprovados no lote anterior; nenhuma migração foi alterada neste lote.
- Não houve commit, push, reset, checkout nem merge. Alterações preexistentes da `main` e backups locais foram preservados.

### Pendências prioritárias
1. Testes de integração de isolamento multi-tenant e concorrência da lista de espera em PostgreSQL.
2. Autenticação OIDC real e integração web/API; a UI segue como demonstração `localStorage`.
3. Rodar os validadores Ruby em ambiente com Ruby e revisar todos os arquivos de governança/registro alterados localmente antes de qualquer commit.
4. Criar branch/worktree limpa para integrar os arquivos `apps/` sem misturar o trabalho preexistente da `main`.

### Ponto de retomada
Workspace principal: `D:\GitHub\kovian`, branch `main`, ainda dirty. Não assumir que as mudanças locais pertencem à branch da PR #26. Próxima melhor entrega: construir testes de integração PostgreSQL para regras multi-tenant e waitlist, depois planejar a integração autenticada do frontend. PR #26 continua sem merge.


## Lote de integração PostgreSQL — 2026-10-13 17:21 BRT

### Entrega
- Criado `apps/api/src/test/java/com/kovian/api/integration/TenantAndSessionPostgresIntegrationTest.java` com dois testes reais de integração, usando um PostgreSQL descartável configurado por `KOVIAN_TEST_DATABASE_URL`, `KOVIAN_TEST_DATABASE_USERNAME` e `KOVIAN_TEST_DATABASE_PASSWORD`.
- Teste 1 prova que uma identidade com associação ativa no tenant A não pode resolver o tenant B só por conhecer o slug.
- Teste 2 dispara duas inscrições concorrentes para uma sessão com capacidade 1 e verifica que uma fica `BOOKED` e a outra `WAITLISTED`; ao cancelar a vaga ocupada, confirma que a pessoa da lista é promovida e que a capacidade permanece em 1.
- Removida a dependência de Testcontainers depois de verificar que o proxy Docker exposto ao Java não oferece a API completa que o Testcontainers espera. A suíte usa um PostgreSQL fornecido explicitamente; isso reduz dependências e permite CI com serviço PostgreSQL.
- `apps/api/README.md` documenta a configuração e o uso seguro de banco descartável.

### Validação confirmada
- `mvnw.cmd -B clean test` com PostgreSQL 16 descartável e as três variáveis de teste definidas: PASSOU, 10 testes, 0 falhas, 0 erros e 0 skips.
- Migrações Flyway V1, V2 e V3 aplicadas pelo próprio teste de integração com sucesso.
- `node --test tests\autonomous-project-contract.test.mjs tests\product-definition-contract.test.mjs`: PASSOU, 8/8.
- `node scripts\validate-platform-contracts.mjs`: PASSOU, 4 produtos, 5 contratos, 24 módulos registrados.
- `python -m unittest discover -s tests -p 'test_*.py' -v`: PASSOU, 3/3.
- `npm run build`: PASSOU no lote anterior, sem alterações posteriores no frontend.
- `git diff --check` para os caminhos rastreados alterados: PASSOU. Os arquivos `apps/` são novos/não rastreados no workspace e devem ser incluídos explicitamente na revisão final.
- Containers temporários de integração removidos após execução.
- Validadores Ruby permanecem bloqueados por falta do runtime Ruby neste host.

### Próxima prioridade
1. Revisar os registros/manifestos restantes que já estavam modificados antes deste lote, especialmente duplicidade semântica de IDs de agentes e chaves duplicadas em YAML; não os alterar sem validar a intenção do trabalho local.
2. Integrar o frontend com OIDC real e API, depois de definir/provisionar o issuer e o fluxo administrativo de associação de usuários.
3. Criar worktree/branch limpa para selecionar e integrar os arquivos de aplicação sem incorporar os 80+ artefatos locais e backups da `main`.

O projeto continua não pronto para produção; nenhum commit, push ou merge foi feito.


## Lote de unificação do produto e white-label — 2026-10-13 17:38 BRT

### Direção consolidada
- Criado products/kovian/manifest.json como manifesto canônico único do SaaS white-label.
- KOVIAN Fitness, Gestão e Finance agora aparecem no catálogo como referências de migração/compatibilidade; KOVI AI continua como plataforma embutida, sem uma segunda interface de produto.
- Atualizados registry/product-definitions.yaml, registry/products.yaml, registry/products.json, registry/modules.yaml, scripts/validate-platform-contracts.mjs e tests/product-definition-contract.test.mjs para a arquitetura de produto unificado.
- Criado docs/KOVIAN_UNIFIED_PRODUCT_BLUEPRINT.md e atualizados docs/KOVIAN_PRODUCT_PLATFORM_ARCHITECTURE.md, docs/PROJECT_STATUS.md, README.md, ECOSYSTEM_TARGET_ARCHITECTURE.md e PROJECT_EVOLUTION.md.
- Atualizado integrations/fithub-migration.json e KOVIAN_MIGRATION.md para reforçar que FitHub é o esqueleto e que apenas comportamentos genéricos devem ser migrados. Prescrição de treino, avaliações físicas, nutrição e acompanhamento físico permanecem fora do produto.

### Implementação
- Web: configurações demonstrativas white-label com nome da empresa, sigla e cor principal; as configurações são explicitamente locais e não são tratadas como identidade real do tenant.
- API: migration Flyway V4 cria tenant_branding, com nome, sigla e cor validados no banco.
- API: GET/PUT /api/tenants/{tenantSlug}/branding; PUT limitado a OWNER/ADMIN, tenant resolvido pela identidade validada e membership ativo.
- API: GET/POST/PATCH /api/tenants/{tenantSlug}/customers para listagem, criação de leads e atualização tenant-scoped.
- API: GET/POST/PATCH /api/tenants/{tenantSlug}/services para listagem, criação e atualização de catálogo tenant-scoped.
- A agenda e os contratos existentes permanecem na mesma API e continuam sem escrita direta no ledger financeiro.
- A UI de agenda usa linguagem genérica ("atendimentos e sessões em grupo"), sem recursos de prescrição de treino ou avaliação física.

### Validação executada nesta retomada
- Web: npm run build — PASSOU, TypeScript + Vite, 1.577 módulos.
- API: mvnw.cmd -B clean test com PostgreSQL 16 descartável — PASSOU, 14 testes, 0 falhas, 0 erros, 0 skips; Flyway V1-V4 aplicadas.
- Testes Node: 9/9 passaram, incluindo manifesto unificado e exclusão de funcionalidades fitness-only.
- scripts/validate-platform-contracts.mjs — PASSOU, 2 produtos canônicos, 5 contratos, 28 módulos registrados.
- Testes Python: 3/3 passaram.
- Containers de PostgreSQL de teste foram removidos pelo script após a execução.
- Nenhum commit, push ou merge foi feito. A PR #26 permanece sem merge.

### Bloqueios reais restantes
1. Frontend ainda é demo e usa localStorage; não foi conectado à API autenticada.
2. OIDC issuer e fluxo administrativo seguro de provisionamento de usuários/memberships não estão configurados.
3. CRM e serviços têm somente listagem/criação; update/delete e API de equipe ainda faltam.
4. A tela white-label não está conectada ao endpoint; domínio personalizado precisa de prova de propriedade e entitlements precisam ser aplicados no servidor.
5. Adapter financeiro central, idempotência, reconciliação, Kovi AI com ferramentas autorizadas, browser QA e hardening de produção permanecem pendentes.
6. Validadores Ruby continuam bloqueados pela ausência de Ruby no PATH.

### Próxima prioridade recomendada
Definir/provisionar OIDC e tenant membership sem criar uma autenticação paralela; então implementar cliente API tipado e integrar CRM/serviços/branding com tenant context real. Em seguida, completar Finance adapter e Kovi AI por APIs de domínio. Preservar o workspace principal dirty e a worktree separada; não fazer reset, checkout, commit, push ou merge sem decisão explícita.


## Complemento de governança — 2026-10-13 17:40 BRT
- A factory agora possui o template ativo kovian-unified-starter e templates de Gestão/Fitness/Finance marcados como referências de migração, sem prescrição de treino ou avaliação física nos componentes compartilhados.
- Os módulos fitness-only foram marcados como legacy-only/migration-reference no catálogo; o manifesto canônico Kovian usa módulos genéricos de equipe, contratos, integrações e adaptador Kovi AI.
- O registro de integrações agora identifica as antigas integrações de Fitness/Finance como referências de migração e declara a futura integração Kovian → Kovi AI por ferramentas de domínio com tenant context, allowlist, auditoria e confirmação.
- O catálogo FitHub aponta para o produto Kovian unificado, não para um produto Fitness separado.


## Último lote — CRUD genérico parcial e revalidação — 2026-10-13 17:43 BRT
- CustomerController agora oferece GET/POST/PATCH tenant-scoped; PATCH atualiza nome, contato, status e notas, com validação e controle de função. O arquivamento é por status, não hard delete.
- ServiceCatalogController agora oferece GET/POST/PATCH tenant-scoped; PATCH atualiza nome, descrição, duração, preço, moeda e ativo/inativo. Serviços não são apagados fisicamente para preservar vínculos.
- Teste PostgreSQL ampliado para validar atualização de cliente/serviço e rejeitar o uso do slug de outro tenant.
- API novamente validada com PostgreSQL 16 descartável: 14 testes, 0 falhas/erros/skips; migrations V1-V4 aplicadas.
- Revalidação final: web build já passou após a alteração de white-label; Node 9/9; Python 3/3; validador de contratos 2 produtos canônicos/5 contratos/28 módulos; verificação adicional do template da factory e dos registros de migração passou; git diff --check passou.
- O container temporário desta execução foi removido. O container persistente kovi-ai-local-kovi-ai-1 foi apenas observado e não foi alterado.


## Ajustes finais de UI — 2026-10-13 17:44 BRT
- Corrigido CTA global para não abrir lançamento financeiro em telas sem ação compatível; botões principais aparecem apenas onde há fluxo demonstrativo suportado.
- Texto do painel de próximos passos atualizado para refletir o estado real: API tenant-scoped iniciada, OIDC real, integração da UI e ferramentas Kovi AI ainda pendentes.
- Exemplo fitness-específico "Avaliação de serviço" substituído por "Consulta inicial".
- Web rebuild após esses ajustes: PASSOU (TypeScript + Vite, 1.577 módulos).


## Continuação autônoma — 2026-10-13 17:50 BRT

### Novo lote
- API: criado GET /api/me/workspaces para listar workspaces ativos do usuário identificado pelo par issuer+subject do JWT validado. O cliente não pode enviar user ID, issuer ou subject para escolher sua identidade.
- TenantAccessService: adicionada consulta de memberships ativos, ordenada por nome, filtrando usuários, memberships e tenants inativos/suspensos.
- Segurança web/API: CORS habilitado apenas para uma allowlist explícita de origens; métodos e cabeçalhos são limitados, credenciais/cookies desativados e nenhuma origem wildcard é usada. A configuração padrão é localhost:5173 e localhost:4173; produção deve configurar KOVIAN_WEB_ALLOWED_ORIGINS.
- Frontend: criado src/lib/api.ts com cliente tipado para workspaces, clientes, serviços e branding. O token é injetado pelo chamador; o cliente não lê tokens do localStorage e não usa fallback de dados demo em falhas de API. Criado src/vite-env.d.ts e .env.example para URL da API.
- UX: a ação de remover cliente agora arquiva o registro demonstrativo e preserva agenda/histórico, evitando apagar compromissos associados.
- API README atualizado para refletir endpoints atuais, CORS e limites reais.

### Validação após esse lote
- API Maven clean test com PostgreSQL 16 descartável: 18 testes passaram, 0 falhas, 0 erros, 0 skips. Inclui 5 testes de integração PostgreSQL, 2 testes do endpoint de workspaces e teste CORS de allowlist sem credentials.
- Web npm run build: PASSOU, TypeScript + Vite, 1.577 módulos.
- Node contract tests: 9/9 passaram; validador de contratos: 2 produtos canônicos, 5 contratos, 28 módulos.
- Python unit tests: 3/3 passaram.
- O cliente API existe como base tipada, mas não está ligado à UI; autenticação OIDC e provisionamento ainda precisam ser implementados antes de habilitar dados reais. Não foram criados tokens nem uma autenticação de demonstração.

## Fechamento desta retomada — 2026-10-13 17:53 BRT
- Adicionado GET /api/me/workspaces, com consulta apenas dos vínculos ativos da identidade validada pelo JWT.
- Segurança CORS validada com allowlist explícita: origem permitida aceita, origem externa rejeitada e credentials desativado. KOVIAN_WEB_ALLOWED_ORIGINS documentado e mapeado em application.yml.
- Cliente web tipado em apps/web/src/lib/api.ts cobre descoberta de workspaces, clientes, serviços e branding; token é injetado pelo chamador. O cliente ainda não está conectado à UI porque não há OIDC real provisionado.
- A ação de remover cliente na demonstração agora arquiva sem apagar agenda/histórico.
- API clean test com PostgreSQL 16 descartável: 18/18 passaram, sem falhas/erros/skips; V1-V4 aplicadas. Web build passou. Node 9/9, Python 3/3, contrato de plataforma 2 produtos/5 contratos/28 módulos e parse JSON/YAML passaram. git diff --check passou.
- Container temporário de teste foi removido; apenas o container persistente kovi-ai-local-kovi-ai-1 permaneceu.
- Workspace continua em main, HEAD a64ac28b8dfd, dirty; staged/unstaged/untracked preexistentes preservados. Nenhum commit, push ou merge.


## Lote de cobertura do cliente tipado e validação final — 2026-10-13 18:48 BRT

### Alterações
- `apps/web/src/lib/api.ts`: adicionados tipos e operações tipadas para agenda: listar/criar sessões, inscrever cliente, cancelar inscrição e registrar presença. IDs em segmentos de rota são codificados com `encodeURIComponent`.
- Cliente HTTP: validação do token foi movida para fora do bloco que captura falhas de rede, evitando que ausência de token seja rotulada incorretamente como indisponibilidade de rede.
- `apps/api/README.md` e `apps/web/README.md`: documentação atualizada sobre as novas operações e a condição ainda pendente de autenticação OIDC real e ligação da UI.
- Nenhuma interface foi falsamente conectada a dados reais; a UI permanece explicitamente em modo de demonstração até existir OIDC/provisionamento de memberships.

### Validação final confirmada
- Web `npm run build`: PASSOU, TypeScript + Vite, 1.577 módulos.
- Web `npm run typecheck`: PASSOU.
- API `apps/api/.\mvnw.cmd -B clean test`, com PostgreSQL 16 descartável: PASSOU, 18 testes, 0 falhas, 0 erros, 0 ignorados; Flyway V1–V4 aplicadas.
- Node `node --test tests/*.test.mjs`: PASSOU, 9/9.
- Plataforma `node scripts/validate-platform-contracts.mjs`: PASSOU, 2 produtos canônicos, 5 contratos, 28 módulos registrados.
- Python `python -m pytest -q`: PASSOU, 3/3.
- `git diff --check`: PASSOU.
- PostgreSQL de integração descartável removido; container de aplicação preexistente `kovi-ai-local-kovi-ai-1` não foi tocado.
- Um erro inicial de TypeScript por ausência de `DELETE` na união de métodos HTTP foi corrigido; build e typecheck foram executados novamente e passaram.

### Pendências bloqueadoras
1. Configurar provedor OIDC real e provisionamento administrativo seguro de usuários/memberships.
2. Ligar a UI ao cliente tipado com ciclo de vida de token real; não persistir tokens em `localStorage` nem criar autenticação simulada.
3. Migrar a interface demonstrativa para clientes, serviços, branding e agenda persistidos no servidor; incluir APIs de equipe ainda ausentes.
4. Implementar integração Finance central com idempotência, reconciliação, auditoria e adaptador aprovado, sem escritas diretas no ledger.
5. Integrar ferramentas autorizadas do KOVI AI, permissões, confirmação para ações de impacto e auditoria.
6. Completar migração FitHub, QA de navegador, revisão de segurança, observabilidade, backups/rollback e validadores Ruby (Ruby não disponível no host).

Estimativa qualitativa atual: 28% do produto completo. A porcentagem não representa linhas de código; a maior parte da entrega restante é integração operacional real, identidade, migração, finanças e prontidão para produção.

Sem commit, push, reset, checkout ou merge. Todas as alterações locais e backups preexistentes foram preservados.


## Lote de endurecimento CORS — 2026-10-13 18:55 BRT

- `apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java`: a lista de origens CORS agora é validada na inicialização. Rejeita wildcard (`*`), origem opaca (`null`), URLs com caminho, credenciais embutidas, query/fragment e entradas que não sejam origens HTTP(S) exatas. Isso evita iniciar a API com uma configuração CORS excessivamente ampla ou inválida.
- `apps/api/src/test/java/com/kovian/api/security/SecurityConfigTest.java`: acrescentados testes para rejeição de wildcard, path, userinfo e origem `null`.
- Validação após a alteração: Maven com PostgreSQL 16 descartável passou com 19 testes, zero falhas/erros/skips; web build e typecheck passaram; Node 9/9, Python 3/3, contratos da plataforma e `git diff --check` passaram. PostgreSQL temporário removido e container KOVI AI persistente preservado.
- Não houve commit, push, reset, checkout ou merge. O workspace principal continua dirty e todas as alterações e backups anteriores foram preservados.
- Estimativa qualitativa atual mantida em 29% do produto: houve melhoria incremental de segurança, mas identidade OIDC, UI conectada, Financeiro, migração FitHub, integração KOVI AI e QA de produção continuam como trabalho substancial.


## Lote de Agenda e agendamentos individuais — 2026-10-13 19:04 BRT

### Implementado
- Novo `apps/api/src/main/java/com/kovian/api/booking/BookingController.java` com listagem, criação e cancelamento de agendamentos individuais, sempre limitados ao tenant autenticado.
- Criação de agendamento exige cliente não arquivado/inativo e serviço ativo do mesmo tenant, valida início/fim e rejeita horários sobrepostos para o mesmo cliente.
- Chave de idempotência opcional: repetição da mesma requisição devolve o agendamento existente; reutilizar a chave com conteúdo diferente retorna conflito. Nenhum lançamento financeiro é criado.
- A listagem de agendamentos inclui nomes do cliente e serviço para consumo pela Agenda.
- Nova rota `GET /api/tenants/{tenantSlug}/sessions/{sessionId}/enrollments` fornece lista de inscritos, status de vaga/lista de espera e presença, sem expor inscrições canceladas.
- Criação de sessões em grupo agora exige serviço ativo e, quando informado, membro da equipe ativo no tenant.
- `apps/web/src/lib/api.ts` agora expõe funções tipadas para listar/criar/cancelar agendamentos e listar inscritos, sem introduzir autenticação simulada ou armazenamento inseguro de tokens.
- Atualizados README da API e contratos de integração; backups seguros do SentinelX foram preservados.

### Validação executada
- API Maven + PostgreSQL 16 descartável: **21 testes, 0 falhas, 0 erros, 0 skips**. Inclui idempotência, conflito de horário, cancelamento, isolamento por tenant, validação de serviço/equipe e concorrência de lista de espera.
- Frontend: `npm run typecheck` e `npm run build` — PASSARAM (1.577 módulos).
- Contratos da plataforma: PASSOU (2 produtos canônicos, 5 contratos, 28 módulos).
- Node: 9/9 testes PASSARAM.
- Python: 3/3 testes PASSARAM.
- `git diff --check`: PASSOU.
- Container PostgreSQL descartável removido ao fim da validação. Nenhum commit, push, reset, checkout ou merge realizado.

### Percentual estimado
- Progresso global revisado: **31%** (estimativa qualitativa de escopo entregue, não percentual de linhas).
- Base multi-tenant/API está mais completa, mas o frontend ainda não consome a API; OIDC e provisionamento seguro de usuários ainda não estão configurados.
- Principais bloqueios: integração UI/OIDC real; fluxos administrativos de equipe e provisionamento; integração financeira autorizada com idempotência/reconciliação; migração FitHub; ferramentas de domínio KOVI AI; QA de navegador, observabilidade, revisão de segurança, backup/rollback e preparação de produção.
- O workspace principal continua na branch `main`, com alterações locais preexistentes e backups. Não separar/descartar mudanças automaticamente nem assumir que todas pertencem à PR #26.


## Lote de auditoria multi-tenant — 2026-10-13 19:09 BRT

### Entregas
- Nova migração Flyway V5: tabela `tenant_audit_events`, escopo por tenant, vínculo opcional com associação que executou a ação, ação/recurso, metadados JSONB e data/hora; índices para consulta cronológica e por recurso.
- Novo endpoint `GET /api/tenants/{tenantSlug}/audit-events?limit=50`, exclusivo para `OWNER`/`ADMIN`, com limite validado entre 1 e 100 e isolamento pelo tenant resolvido no token.
- Criação e cancelamento de agendamentos gravam eventos de auditoria na mesma transação da operação. Repetições idempotentes não criam eventos duplicados.
- Cliente web tipado ganhou `listAuditEvents`; README da API documenta a rota e os cuidados para não registrar segredos/dados pessoais desnecessários.
- Testes cobrem autorização por papel, validação do limite, registro de eventos, idempotência e isolamento de auditoria entre tenants.

### Validação
- Maven + PostgreSQL 16 descartável: **24 testes, 0 falhas, 0 erros, 0 skips**; Flyway V1–V5 aplicadas com sucesso.
- Web typecheck/build: PASSOU.
- Contratos da plataforma: PASSOU (2 produtos canônicos, 5 contratos, 28 módulos).
- Node: 9/9; Python: 3/3; `git diff --check`: PASSOU.
- Container de teste removido; nenhum commit, push, reset, checkout ou merge.

### Percentual e pendências
- Progresso global estimado atualizado para **33%**. Estimativa qualitativa de escopo funcional, não medida automática do código.
- O frontend continua em modo de demonstração e ainda não está ligado ao ciclo real de login OIDC. A tabela de auditoria está implementada, mas nesta etapa os eventos são gerados apenas para criação/cancelamento de agendamentos; outras operações devem ser instrumentadas antes de depender da auditoria como trilha completa.
- Continuam prioritários: OIDC/provisionamento, integração real da UI, gestão de equipe, integração financeira aprovada, migração FitHub, ferramentas KOVI AI e preparação de produção.


## Lote de auditoria operacional ampliada — 2026-10-13 19:23 BRT

### Entregas
- A trilha de auditoria agora cobre também criação/atualização de clientes e serviços, alteração de branding do tenant, criação/alteração de contratos, criação de sessões, inscrição/lista de espera, cancelamento de inscrição, promoção automática da lista de espera e check-in.
- As operações que geram auditoria foram envolvidas em transações para manter o evento consistente com a gravação de negócio; os metadados evitam nomes, e-mails, telefones, notas e segredos.
- A promoção de lista de espera só registra evento quando a atualização realmente muda o status.
- Testes de integração PostgreSQL agora verificam a emissão de eventos para branding, clientes, serviços, criação de sessão e ciclo de inscrição/cancelamento/promoção.
- Atualizado o README da API para descrever a cobertura ampliada da auditoria.

### Validação executada após o lote
- Maven + PostgreSQL 16 descartável: **24 testes, 0 falhas, 0 erros, 0 skips**; Flyway V1–V5 aplicadas.
- Web `npm run typecheck` e `npm run build`: PASSARAM (1.577 módulos).
- Validador de contratos: PASSOU (2 produtos canônicos, 5 contratos, 28 módulos).
- Node: 9/9; Python: 3/3; `git diff --check`: PASSOU.
- Container PostgreSQL descartável removido; container persistente `kovi-ai-local-kovi-ai-1` preservado.
- Nenhum commit, push, reset, checkout ou merge realizado.

### Progresso e pendências
- Progresso global estimado: **35%**, estimativa qualitativa de escopo entregue, não percentual de linhas de código.
- A auditoria cobre os fluxos principais atualmente implementados, mas ainda precisa cobrir futuros fluxos administrativos/equipe, finanças e ferramentas de IA.
- Bloqueios maiores seguem sendo: provedor OIDC real e provisionamento seguro, UI conectada à API com ciclo de vida de token, gestão de equipe, integração financeira com adaptador aprovado/reconciliação, migração FitHub, ferramentas de domínio KOVI AI e QA/observabilidade/backup/rollback de produção.


## Lote de diretório de equipe multi-tenant — 2026-10-13 19:26 BRT

- Adicionado `GET /api/tenants/{tenantSlug}/team`, limitado a `OWNER` e `ADMIN`, resolvendo o tenant pela identidade OIDC validada e consultando somente memberships daquele tenant.
- O endpoint retorna membros ativos/convites pendentes com perfil e estado; não permite criar usuários, enviar convites ou alterar papéis, evitando provisionamento inseguro sem fluxo confiável de identidade.
- Adicionado `listTeamMembers` e o tipo `TeamMember` ao cliente tipado da web.
- Adicionados 2 testes unitários: bloqueio de `MANAGER` e consulta tenant-scoped por `OWNER`.
- Validação posterior: API 26/26 testes; frontend typecheck/build aprovados; contratos de plataforma aprovados; Node 9/9; Python 3/3; `git diff --check` aprovado.
- Progresso global estimado: **36%**. O diretório de equipe é somente API/cliente tipado; a tela ainda não está conectada e convites/provisionamento permanecem pendentes.


## Lote de endurecimento do cliente HTTP — 2026-10-13 19:28 BRT

- O cliente tipado agora rejeita URLs de API relativas, esquemas não HTTP(S), credenciais embutidas, query string e fragmentos; também bloqueia chamadas HTTP quando o workspace é servido por HTTPS.
- Respostas inesperadas ou JSON inválido são convertidos em erros de API controlados, sem expor corpos arbitrários e sem fallback silencioso para dados fictícios.
- Teste de integração real do diretório de equipe cobre membros ativos/convites, isolamento entre tenants e rejeição de acesso cruzado.
- Validação final: API com PostgreSQL 16 e Flyway V1–V5: **27/27 testes aprovados** (incluindo 8 testes de integração PostgreSQL); web typecheck/build aprovados; validador de plataforma aprovado; Node 9/9; Python 3/3; `git diff --check` aprovado.
- Progresso global estimado atualizado para **37%**. A interface ainda permanece demonstrativa e não usa autenticação OIDC real; o novo endpoint de equipe está exposto apenas via API/cliente tipado.


## Lote de melhorias de operação na interface demo — 2026-10-13 19:36 BRT

- O catálogo de serviços agora permite criar serviços locais com validação de nome duplicado, duração (5–1440 min), preço e categoria; permite ativar/inativar sem apagar o histórico e mostra contagem de ativos.
- Agendamentos e contratos deixam de oferecer clientes arquivados; agendamento valida cliente e serviço ativos, data/horário e impede reabrir um compromisso concluído.
- Exportação CSV local adicionada para clientes, agenda, financeiro, serviços e contratos, com escape de aspas, BOM UTF-8 e neutralização de prefixos comuns de fórmula de planilha. Exportações refletem apenas o filtro atual e os dados locais do navegador.
- Estados visuais para serviços inativos e foco de teclado nos controles novos.
- Limite deliberado: estes fluxos continuam em modo de demonstração/localStorage; não foram apresentados como persistência real nem conectados sem autenticação OIDC. O cliente API existente segue separado e exige token explícito.
- Validação deste lote: `npm run typecheck` PASSOU; `npm run build` PASSOU (1.577 módulos); validador de contratos PASSOU (2 produtos, 5 contratos, 28 módulos); Node 9/9; Python 3/3; `git diff --check` PASSOU. A suíte API 27/27 com PostgreSQL 16 foi executada no lote anterior; o backend não foi alterado neste lote.
- Progresso global estimado: **39%**. É estimativa qualitativa de escopo entregue, não percentual de código.


## Lote de regras de agenda e testes de domínio compartilhados — 2026-10-13 19:50 BRT

- Cancelamento de agendamento agora é um estado terminal na demonstração; o histórico continua visível, o slot cancelado deixa de bloquear novos agendamentos e compromissos cancelados não entram no resumo diário.
- Agendamento exige horário válido futuro, não aceita horário já passado no dia atual e mantém a prevenção de sobreposição considerando a duração dos serviços.
- Cadastro de clientes agora normaliza e-mail para comparação e evita duplicar e-mail ou telefone de clientes não arquivados; normalização de telefone foi extraída para uma função de domínio compartilhada.
- Contratos cancelados não podem ser reativados alterando o status existente; é necessário criar outro contrato, sem gerar cobrança automática.
- Regras puras extraídas para `apps/web/src/lib/demo-domain.mjs` com tipos TypeScript em `.d.mts`; novo arquivo `tests/web-demo-domain.test.mjs` valida horário, sobreposição, liberação de horário cancelado, normalização de telefone e detecção de fórmulas CSV.
- Validação final: web `npm run typecheck` e `npm run build` aprovados (1.578 módulos); Node 13/13; contratos de plataforma aprovados; Python 3/3; `git diff --check` aprovado. `mvnw clean test` aprovou 19 testes não dependentes de PostgreSQL; os testes PostgreSQL não foram executados nesta tentativa porque o ambiente bloqueou o bind de porta local do container descartável. O container persistente KOVI AI permaneceu intacto e o container descartável da tentativa foi removido.
- A última execução completa com PostgreSQL documentada anteriormente aprovou 27/27 testes da API; o backend não foi alterado neste lote.
- Progresso global estimado: **40%**, estimativa qualitativa do escopo total; autenticação real, UI conectada à API, provisionamento, integração financeira real, migração FitHub/KOVI AI e QA de produção seguem pendentes.


### Complemento do lote — domínio compartilhado validado (2026-10-13 19:50 BRT)

- Regras de horário, conflitos de agenda, normalização de telefone e detecção de fórmulas CSV agora são funções puras compartilhadas pela interface e por testes Node; removida a lógica duplicada do formulário para essas regras.
- A busca global inclui serviços e o texto de ajuda reflete os módulos pesquisáveis; estado vazio e visual específico de cancelamento adicionados à agenda/catálogo.
- Revalidação após as últimas alterações: typecheck e build web PASSARAM (1.578 módulos); Node 13/13; validador de contratos PASSOU; Python 3/3; `git diff --check` PASSOU. API `mvnw clean test`: 19 testes não dependentes de PostgreSQL passaram; 8 testes de integração condicionais não executaram sem banco. Uma nova tentativa de subir PostgreSQL descartável foi bloqueada pelo Windows ao vincular uma porta local; o container da tentativa foi removido, e `kovi-ai-local-kovi-ai-1` ficou intacto. A execução anterior completa documentada permanece 27/27 com PostgreSQL.
- Progresso global estimado atualizado para **41%** (qualitativo). O produto segue em demonstração local até OIDC real, conexão da interface à API, provisionamento de equipe, fluxo financeiro real, migrações e gates de produção.


## Incremental hardening (2026-10-13, evening)

- Added an API-wide `X-Request-Id` filter. Only canonical UUIDs are preserved from requests; malformed/header-injection values are replaced with a generated UUID. It does not log tokens or request bodies.
- Added unit tests for request-ID propagation and invalid input replacement.
- Removed the application YAML's implicit database username/password defaults. Local runs must provide both variables explicitly; the Compose fallback remains clearly limited to isolated development.
- API test suite after the request-ID change: 21 tests passed, 0 failures/errors. PostgreSQL integration tests were skipped in this run because disposable test-database variables were not supplied.

- Catálogo da API ajustado para que OWNER/ADMIN/MANAGER também visualizem serviços inativos e possam reativá-los; demais perfis recebem apenas serviços ativos. O teste PostgreSQL de integração agora cobre esse ciclo e a auditoria correspondente, mas precisa ser reexecutado em banco descartável para validar a consulta real.

- Cliente tipado da web ampliado com tipos e operações para listar, criar e alterar status de contratos de membership. Inclui validação local de preço/datas e preserva a regra de que contratos CANCELLED/EXPIRED não podem ser reativados; a API segue como autoridade final. A interface ainda não está conectada a esses métodos até existir autenticação OIDC real.

## Continuação de engenharia — 2026-10-13 20:26:00 -03:00

- Adicionados testes unitários de autorização para criação de clientes e serviços, normalização dos dados de cliente, filtragem de serviços inativos por perfil e isolamento de atualizações fora do tenant (404 sem efeitos colaterais).
- Validação final do backend com PostgreSQL 16 descartável: **36 testes passaram, 0 falhas, 0 erros e 0 ignorados**, incluindo os 8 testes de integração PostgreSQL e as cinco migrações Flyway desde o schema vazio até V5. O container kovian-it-pg foi removido ao final; o container persistente kovi-ai-local-kovi-ai-1 não foi tocado.
- Frontend: 
pm --prefix apps/web run build e 
pm --prefix apps/web run typecheck passaram.
- Contratos/plataforma: 
ode --test tests/*.test.mjs (13/13), python -m pytest -q (3/3), 
ode scripts/validate-platform-contracts.mjs (2 produtos canônicos, 5 contratos, 28 módulos) e git diff --check passaram.
- Ainda não é produção: o frontend não está integrado ao fluxo OIDC/API, o provisionamento confiável de identidades/equipe e a integração financeira real seguem pendentes. A execução local não substitui revisão de segurança, browser QA e preparação de deploy/rollback.
## CI de aplicações — 2026-10-13 20:29:31 -03:00

- Adicionado .github/workflows/kovian-apps.yml com três jobs independentes: build/typecheck do frontend com 
pm ci, testes do backend contra PostgreSQL 16 de serviço e validação dos contratos/governança da plataforma.
- A suíte de API no CI define explicitamente KOVIAN_TEST_DATABASE_URL, KOVIAN_TEST_DATABASE_USERNAME e KOVIAN_TEST_DATABASE_PASSWORD, para que a classe de integração não seja silenciosamente ignorada por ausência de ambiente.
- O workflow usa permissões mínimas (contents: read), checkout sem credenciais persistentes, limites de execução, cancelamento de execuções obsoletas e filtros por arquivos relevantes; também oferece execução manual.
- Validação local após a alteração: YAML parseado com PyYAML; build de produção web aprovado; testes Node 13/13; testes Python 3/3; contratos de plataforma aprovados (2 produtos canônicos, 5 contratos, 28 módulos); git diff --check aprovado.
- O workflow foi validado estruturalmente localmente, mas não foi executado pelo GitHub Actions nesta sessão. O backend e os 8 testes de integração PostgreSQL foram executados localmente anteriormente contra PostgreSQL 16 descartável, com 36 testes totais passando.

## Lote de probes operacionais da API - 2026-10-13

- Incluido `spring-boot-starter-actuator` para disponibilizar health checks de liveness/readiness que a configuracao Spring ja declarava, sem depender apenas do endpoint customizado.
- Documentados os endpoints publicos e o cuidado para nao expor detalhes internos de saude em producao.
- Validacao do backend: `mvnw.cmd -B -ntp clean verify` aprovado com PostgreSQL 16 descartavel: 36 testes, 0 falhas, 0 erros, 0 ignorados; Flyway aplicou V1-V5.
- Validacao de runtime: app empacotada iniciada com PostgreSQL temporario; `/actuator/health/readiness` e `/actuator/health/liveness` retornaram `UP`, `/api/health` retornou `ok` e `/api/me/workspaces` sem autenticacao foi negado com HTTP 403 enquanto OIDC nao esta configurado. O banco temporario foi removido e o container persistente KOVI AI permaneceu saudavel.
- Web build passou; Node 13/13; Python 3/3; validador de contratos passou (2 produtos canonicos, 5 contratos, 28 modulos); `git diff --check` passou.
- Progresso global revisado para **46%**: houve entrega e validacao adicional, mas o percentual segue qualitativo. O maior bloqueio continua sendo o fluxo OIDC/provisionamento confiavel e a ligacao da UI ao backend real.

## Lote de contrato padronizado de erros - 2026-10-13

- Criado contrato JSON comum de erros da API com status HTTP, codigo estavel, mensagem segura, correlacao `X-Request-Id` e erros por campo ordenados.
- Erros de validacao, parametros malformados, metodo nao suportado e conflitos de integridade possuem respostas previsiveis; razoes de erro 5xx e detalhes SQL nao sao expostos.
- O cliente TypeScript agora preserva codigos e erros de campo seguros retornados pelo backend em `KovianApiError`, mantendo mensagens genericas para 401/403/404/5xx e sem fallback para dados demonstrativos.
- Validacao backend com PostgreSQL 16 descartavel: **40 testes aprovados, 0 falhas, 0 erros, 0 ignorados**; as cinco migracoes Flyway foram aplicadas de um schema vazio. Container temporario removido ao final; o container persistente KOVI AI permaneceu saudavel.
- Validacoes finais: build web passou (1.578 modulos); Node 13/13; Python 3/3; validador de contratos passou (2 produtos canonicos, 5 contratos, 28 modulos); `git diff --check` passou.


## Lote de autenticacao OIDC e integracao live do frontend - 2026-10-13

- Criado `apps/web/src/AuthGate.tsx` com fluxo OIDC Authorization Code, callback, sessao em `sessionStorage`, validacao de URLs e tela de erro fechada quando a configuracao live esta parcial/invalida.
- `main.tsx` passa a usar o gate de autenticacao. Sem configuracao live, o app continua na demonstracao local; com qualquer configuracao live, nao exibe a demonstracao como se fosse dado real.
- O painel autenticado consulta workspaces ativos, clientes, servicos, agendamentos e branding usando token OIDC e rotas tenant-scoped. OWNER/ADMIN tambem consultam equipe e auditoria. Permite criar cliente/servico e atualizar ou cancelar agendamentos elegiveis, sempre atraves da API.
- Adicionado `oidc-client-ts` e configuracao de exemplo em `apps/web/.env.example`; instrucoes de cadastro de cliente publico, PKCE, redirects e issuer em `apps/web/README.md`.
- Validacao: build web OK; Node 17/17; Maven API 40/40 com PostgreSQL 16 descartavel (Flyway V1-V5); contratos da plataforma OK; Python 3/3; `npm audit --omit=dev --audit-level=high` sem vulnerabilidades; `git diff --check` OK. O container persistente `kovi-ai-local-kovi-ai-1` foi mantido ativo e saudavel.
- Limites reais: nao existe provedor OIDC configurado nesta maquina, portanto o login real ainda precisa de teste end-to-end apos informar issuer/client ID/redirects. O painel live nao mostra financeiro. Convites/provisionamento de equipe, ledger financeiro e execucao de ferramentas KOVI AI permanecem pendentes por dependerem de identidade confiavel, autorizacao, auditoria e controles de aprovacao.


## Lote de fluxos de negocio do workspace autenticado - 2026-10-13

- O painel live agora permite criar agendamentos, editar/inativar/arquivar clientes, editar/ativar/desativar servicos, criar sessoes, consultar listas de turma, matricular clientes, operar lista de espera, registrar presenca e cancelar matriculas.
- Contratos de adesao podem ser criados e transicionados entre estados permitidos pela API; o fluxo nao executa cobrancas. A identidade visual do tenant tambem pode ser atualizada pela rota autenticada.
- Busca server-side para clientes/servicos/agendamentos, atualizacao dos dados e visualizacao de equipe/auditoria limitada a OWNER/ADMIN. Sem configuracao live, o modo de demonstracao so pode abrir em build de desenvolvimento; producao falha fechada. Callback OIDC de erro foi tratado com mensagem sanitizada.
- Exportacao CSV live adicionada para clientes, servicos, agenda e contratos, com neutralizacao de formula de planilha. CI audita dependencias de producao. Build, Node 21/21, audit sem vulnerabilidades, contratos da plataforma e Python 3/3 aprovados; `git diff --check` aprovado.
- Pendente: OIDC real ponta a ponta, financeiro/ledger/pagamentos, convites e provisionamento confiavel de equipe, acoes de ferramentas KOVI AI e testes de navegador integrados.

## Validacao de audience OIDC da API - 2026-10-13

- A API agora exige `KOVIAN_OIDC_ISSUER_URI` e `KOVIAN_OIDC_AUDIENCE`; tokens precisam corresponder ao issuer validado e incluir a audience da API em `aud`. Sem qualquer uma das configuracoes, rotas protegidas continuam negadas.
- `SecurityConfigTest` ganhou casos de audience correta, incorreta e ausente. `mvnw clean verify` com PostgreSQL 16 descartavel aprovou 41 testes (incluindo 8 de integracao); o container persistente KOVI AI permaneceu ativo e saudavel.
- O README da API e o compose local documentam as novas variaveis. A identidade OIDC real ainda precisa ser configurada e testada ponta a ponta.

- Edicao de clientes e servicos migrou de prompts nativos para formularios modais acessiveis, com validacao e salvamento pela API.
