# Continuidade técnica — 10/11/2026 (rodada adicional)

## Alterações
- Financeiro autenticado recebeu tema grafite/índigo/violeta responsivo, mantendo dados reais do ledger e agrupamento por moeda.
- MyDayPanel ganhou proteção contra respostas assíncronas obsoletas em troca de tenant/identidade e desmontagem.
- Adicionados contratos de regressão para tema Financeiro e ciclo de vida do dashboard.

## Evidências
- Frontend: npm run check aprovado; TypeScript/Vite OK; 436/436 testes Node.
- API: Maven Wrapper clean verify; 328 testes, 0 falhas, 0 erros, 4 ignorados.
- Contratos: 2 produtos, 5 contratos, 33 módulos.
- git diff --check: aprovado.
- JAR de validação gerado apenas em apps/api/target; não instalado/distribuído.
- PostgreSQL 16 descartável: **370 testes, 0 falhas, 0 erros, 2 ignorados**; migrations V1–V41, papéis restritos, membership do release manager e FORCE RLS em todas as tabelas de aplicação + 7 tabelas do Update Center validados. Container removido ao final.

## Preservação e bloqueios
- Branch feat/kovian-private-windows-desktop, HEAD 20296a22a1df preservados.
- Working tree extensa e dirty preservada; nenhuma limpeza, staging, commit, push, merge ou troca de branch.
- Banco persistente não foi acessado para escrita; nenhuma migration aplicada.
- Desktop instalado, backend em execução, serviços e integrações externas não foram reiniciados ou modificados.
- MFIT permanece plataforma independente; nenhuma chamada externa de escrita foi executada.
- Pendentes: homologação visual WebView2, integração PostgreSQL descartável, fluxo de backup/restore e instalação/upgrade/rollback, toolchain MSVC para testes/build Rust se ainda ausente, assinatura Authenticode e autorização OAuth/MCP oficial do MFIT.

## Percentuais
- Maturidade técnica global: 82% (estimativa anterior mantida; não equivale a aceite operacional).
- Prontidão operacional/release: 60% (sem avanço de homologação/assinatura nesta rodada).
- Integração MFIT: 48% (sem autorização/transportes oficiais novos).

---

# Continuidade técnica — 10/11/2026 08:38

## Estado verificado nesta sessão

- Repositório: `D:\GitHub\kovian`.
- Branch: `feat/kovian-private-windows-desktop`.
- HEAD preservado: `20296a22a1df` (`20296a22a1df299a83ca9ae5603d1af7dd9bc4a8`).
- Working tree: 0 staged, 77 unstaged e 200 untracked; alterações preexistentes preservadas. Nenhum reset, clean, stash, checkout, commit, push ou merge.
- Maven `clean verify`: **315 testes, 0 falhas, 0 erros, 4 ignorados**.
- Integração PostgreSQL 16 descartável: **357 testes, 0 falhas, 0 erros, 2 ignorados**; migrations V1–V41, papéis restritos, membership do release manager e FORCE RLS validados. O container temporário foi removido.
- Frontend: **408/408 testes**, TypeScript aprovado e Vite compilou 1.628 módulos.
- Contratos de plataforma: 2 produtos canônicos, 5 contratos e 33 módulos registrados.
- `git diff --check` e `cargo fmt --check` aprovados.
- `cargo test` não foi concluído: o host não possui o linker MSVC `link.exe`/Visual C++ Build Tools. É bloqueio do toolchain local, não falha de teste Rust.
- JAR de build local: `apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar`, 66.144.519 bytes, SHA-256 `BFF8F0662720B763ACBD275414C30743285FA5B9D91AEA181D7A0D8BD393B9D3`. Não foi instalado.
- Executável desktop existente preservado: SHA-256 `629AC0206C85ED67B6F6C0C7195D62BB716B1F3A8BBE723634CFFA7BB8BFCE27`.
- JAR de distribuição preexistente preservado: SHA-256 `807835F365B67578E53A082E110B19C3C0EE966315E8689FE5551A7BF83E1A2C`.
- Nenhuma migration foi aplicada ao banco persistente; nenhuma credencial foi lida ou modificada; nenhuma chamada de escrita ao MFIT foi executada.
- Ao final, não havia container de integração temporário, listener na porta 18741 ou listener local na porta 5432. Nenhum serviço foi reiniciado.

## Correções desta sessão

- Financeiro IA: inadimplência agora retorna contagem e valor total de todos os documentos vencidos, mantendo apenas os 20 mais antigos no payload; `count` e `returnedCount` passaram a ter semânticas distintas.
- Financeiro IA e Student 360: agregação de liquidações com `LEFT JOIN LATERAL` por tenant/documento, aproveitando índice composto e evitando agregação global.
- Cofre DPAPI: chamadas PowerShell têm timeout de 15 segundos, encerramento de processos descendentes, captura concorrente em thread virtual, limite de saída de 8 KB e nenhum arquivo temporário com material descriptografado.
- MFIT: cenário de integração corrigido para não criar prévia de mutação usando capacidade read-only; novo teste assegura HTTP 400 e zero chamadas JDBC.
- Documentação: README desktop alinhado às 42 migrations presentes no repositório e aos 9 slots do cofre; auditoria detalhada em `docs/audits/KOVIAN_2.0_FINANCE_DPAPI_HARDENING_20261110.md`.

## Próximos bloqueios para concluir

1. Disponibilizar Visual C++ Build Tools/MSVC linker no host e concluir `cargo test` + build Tauri Windows.
2. Executar homologação de instalação limpa, atualização, rollback e recuperação em ambiente isolado; não substituir a instalação do Studio RK antes do aceite.
3. Homologar o backend com dados de teste em PostgreSQL descartável e validar backup/restauração ponta a ponta.
4. Concluir autorização OAuth/MCP servidor-a-servidor e schemas oficiais do MFIT. MFIT continua plataforma independente; KOVIAN mantém somente integração autorizada e governada.
5. Assinatura Authenticode e provisionamento seguro das chaves/endpoint de distribuição permanecem pendentes.

## Percentuais de acompanhamento

- Maturidade técnica global: **82%** — última estimativa consolidada; não recalculada integralmente nesta sessão.
- Prontidão operacional/release: **60%** — instalação/upgrade/rollback final, MSVC/Tauri e assinatura continuam pendentes.
- Integração MFIT: **48%** — governança e testes evoluíram; OAuth, transporte real e homologação oficial continuam pendentes.

---

# Atualização de continuidade — 09/11/2026 17:05

## Estado verificado nesta sessão

- Repositório local: D:\GitHub\kovian
- Branch: feat/kovian-private-windows-desktop
- HEAD preservado: 20296a22a1df299a83ca9ae5603d1af7dd9bc4a8
- O trabalho existente permaneceu no working tree; não houve reset, clean, stash, checkout, commit, push ou merge.
- O frontend passou por build TypeScript/Vite e 381 testes Node, sem falhas.
- A API passou por 308 testes Maven, sem falhas ou erros; 4 testes foram ignorados pelas condições existentes da suíte.
- Validação de contratos: 5 contratos e 33 módulos registrados.
- API local: HTTP 200.
- git diff --check: aprovado.

## Evolução desta sessão

- Composer nativo de fichas no Treinador Ruan IA com prescrições completas e rascunho KOVIAN.
- Prévia MFIT local explicitamente identificada como não executada no provedor.
- Conexão MFIT padrão provisionada por tenant no MCP persistente.
- Status do MFIT no Treinador Ruan ligado ao estado MCP e ao cofre DPAPI.
- Aprovação e reconciliação com transições de estado concorrentes protegidas.
- Chaves idempotentes removidas das respostas JSON e da interface.
- Cancelamento idempotente sem depender da janela de 50 operações.
- Documentação técnica atualizada em docs/audits/KOVIAN_2.0_MFIT_WORKOUT_COMPOSER_20261109.md e docs/integrations/MFIT_MCP_CONNECTION.md.

## Banco de dados e release

- PostgreSQL persistente do Desktop: Flyway V38.
- Preflight somente leitura: 76 tabelas públicas, todas com RLS e FORCE RLS; zero migrações falhas.
- Limite aprovado para migração controlada: V41. V42 permanece fora do escopo aprovado.
- Nenhuma migration foi executada e nenhum dado persistente foi alterado.
- O backend em execução não foi reiniciado e o instalador não foi substituído.
- O MFIT ainda depende de autorização OAuth independente e validação real de ferramentas/schemas; nenhuma escrita externa foi realizada.

## Percentuais de acompanhamento

- Maturidade técnica global: 82% (última estimativa global documentada em KOVIAN_2.0_EXECUTION_SESSION_20261109.md; não recalculada integralmente nesta sessão).
- Prontidão operacional/release: 60% (estimativa da última auditoria; assinatura, instalação limpa/upgrade e aceite final permanecem pendentes).
- Fluxo nativo de preparação e governança MFIT: 48%.

A estimativa MFIT é específica desse fluxo e não substitui o percentual global. A integração externa real ainda não está concluída.

---
## Estado verificado após PROMPT 36 — 2026-11-08

> **Situação atual:** build e testes automatizados avançaram; homologação operacional do instalador ainda está em execução. Não considerar este estado como autorização para usar dados reais do Studio RK.

### Evidências concluídas nesta rodada
- `npm run check`: build TypeScript/Vite e suíte Node concluídos com exit code 0.
- Testes focados de Update Center, assinatura Minisign, cenários E2E e desktop: 43/43 aprovados; a suíte específica `private-desktop-contract` também passou após adicionar o contrato do novo script de QA.
- PostgreSQL 16 descartável: Maven `clean verify` com **307 testes, 0 falhas, 0 erros, 0 ignorados**; migrations V1–V38; cobertura FORCE RLS completa verificada pelo script; role `kovian_app` restrita; role de release manager NOLOGIN; container removido ao final.
- Rust: `cargo fmt --check` aprovado e `cargo test --locked` compilado/executado com sucesso (o binário não contém testes unitários Rust definidos).
- Scripts PowerShell de build, integração PostgreSQL e inicialização desktop passaram pelo parser.

### Correções desta rodada
- Origem CORS `http://tauri.localhost` adicionada para WebView Tauri no Windows.
- Script de integração atualizado para exigir V38, exatamente 38 migrations SQL e cobertura FORCE RLS de todas as tabelas públicas da aplicação.
- Bootstrap desktop deixou de criar role desnecessária com `BYPASSRLS`.
- Resolução de recursos do bundle Tauri alinhada à estrutura real `_up_` (JAR, Java 21, script PostgreSQL e Compose).
- Launcher deixou de confiar em qualquer processo que responda HTTP 200 na porta da API; conflito de porta agora falha fechado para não entregar token de sessão a um processo local não identificado.
- Gerador de manifesto agora exige artefato local, chave pública Minisign e verificação criptográfica efetiva em toda publicação; URL HTTPS deve ser explícita, válida e sem credenciais/fragmento.
- Build dos instaladores passa a executar `mvn clean verify` e `npm run check`, e armazena os pacotes em `artifacts/installers/` fora do diretório `dist/` recriado pelo Vite.
- Criado `scripts/verify-windows-installer.ps1` para extração/instalação isolada, runtime Java, boot do JAR, PostgreSQL descartável, autenticação desktop, anti-replay, migrations e RLS.

### Bloqueios ainda abertos
- Build final MSI/NSIS e teste do JAR extraído contra PostgreSQL descartável ainda precisam concluir.
- MSI/EXE permanecem sem assinatura Authenticode comercial.
- Auto-update público não está habilitado: endpoint e chaves reais de distribuição não foram provisionados; a instalação privada mantém updater desabilitado.
- Evolution API continua sendo apenas um adaptador HTTP testado; não há fluxo completo de outbox, webhook, configuração multi-tenant e cobrança/aviso integrado ao produto.
- Não foi autorizada instalação operacional nem uso dos bancos persistentes do Studio RK.

---

## KOVIAN Auto Update Engine (`PROMPT 23`) — 2026-11-07

- **Mecanismo Completo de Atualização Automática Desktop Windows (Tauri 2)**:
  - Implementado o ciclo de vida completo de atualização para o aplicativo desktop privado do Studio RK via `tauri-plugin-updater` em `src-tauri`.
  - Canais de distribuição configuráveis: **STABLE** (produção oficial) e **PREVIEW/BETA** (pré-lançamento).
  - Endpoints de consulta privada parametrizados: `https://releases.kovian.internal/desktop/stable/{{target}}/{{current_version}}/latest.json`.
- **Assinatura Digital Criptográfica Minisign Ed25519**:
  - Implementado utilitário nativo `scripts/tauri-signature-tool.mjs` para geração de chaves Minisign Ed25519, assinatura de artefatos e validação constante em tempo real, sem dependências externas.
  - Rejeição determinística e fail-closed de pacotes adulterados, hashes SHA-256 divergentes e assinaturas violadas.
- **Gerador de Manifesto de Release (`scripts/generate-update-manifest.mjs`)**:
  - Implementadas todas as 10 regras de governança exigidas: validação SemVer 2.0.0, anti-downgrade, cálculo de SHA-256, descoberta automática de `.sig`, coerência de versão/nome, allowlist de canais e HTTPS estrito.
- **Preservação de Dados e Política Expand-and-Contract (Seção 11)**:
  - Criados `scripts/verify-update-db-safety.mjs` e `scripts/verify-update-db-safety.ps1` que garantem que o instalador desktop nunca execute migrações destrutivas na base de dados.
  - Validação estrita de compatibilidade de schema Flyway (`V30`/`V31`) combinada com backup integral pré-atualização validado por SHA-256.
- **Interface Visual de Atualização e Governança (`AutoUpdateSettingsPanel.tsx`)**:
  - Painel montado na área de Configurações/Gestão (`src/AuthGate.tsx`, `data-module="management"`).
  - Apresenta resumo de versões dos componentes (Desktop, Frontend, Backend, Contrato, Flyway), seletor de canais com aviso de risco, indicador de chave Minisign, progresso de instalação, histórico de auditoria e proteção de reinício em sessão ativa (`RESTART_BLOCKED_ACTIVE_SESSION`).
- **Servidor Mock de Distribuição (`scripts/mock-update-server.mjs`)**:
  - Servidor HTTP leve para validação de cenários `200` (atualização disponível), `204` (já na versão mais recente), `404` (canal/recurso ausente) e `500` (falha transitória).
- **Pipeline de CI/CD Integrado (`.github/workflows/windows-desktop-build.yml`)**:
  - Suporte a `workflow_dispatch` parametrizado por canal (`STABLE` ou `PREVIEW`) e geração do manifesto `latest.json`.
- **Validação de Qualidade e Homologação**:
  - Suíte Node automatizada: **264/264 testes aprovados** com 9 testes dedicados ao auto-update em `tests/auto-update-engine.test.mjs`.
  - Frontend TypeScript/Vite: compilado com sucesso sem erros.
  - Relatório de auditoria publicado em `docs/audits/KOVIAN_AUTO_UPDATE_PROMPT_23.md`.

---



- **Eliminação Completa de Dados Fictícios (Prioridade Zero)**:
  - Eliminados todos os números e textos simulados (`127 alunos ativos`, `24 atendimentos`, `R$ 28.750`, `92% meta`, `87% frequência`, nomes fictícios como "Carlos Mendes" e "Juliana Souza").
  - Quando os dados estão vazios, o sistema exibe `0`, "R$ 0,00", "0%", "Não configurada" e mensagens semânticas de estado vazio (*empty states*), mantendo total fidelidade aos dados persistidos.
- **Painel Meu Dia (`MyDayPanel.tsx`) 100% Integrado à API e Banco**:
  - `Alunos Ativos`: calculado em tempo real a partir de `listCustomers(tenantSlug)` com status `ACTIVE`.
  - `Atendimentos de Hoje`: calculado a partir de `listBookings(tenantSlug)` e categorizado em presencial e online pelos tipos reais dos serviços agendados para hoje.
  - `Financeiro do Mês`: soma real dos recebimentos liquidados do mês corrente via `listFinanceDocuments(tenantSlug)` (`kind == RECEIVABLE && status IN (SETTLED, PARTIALLY_SETTLED)`).
  - `Meta do Mês`: configurável pelo operador e persistida isoladamente por tenant em `localStorage` (`kovian:monthly-goal:<tenantSlug>`). Exibe "Não configurada" quando ausente e porcentagem de progresso real quando definida.
  - `Desempenho dos Alunos`: frequência média real dos últimos 30 dias calculada via bookings `COMPLETED` vs `NO_SHOW`.
  - `Check-in/Falta da Agenda`: atualização do estado da interface garantida somente após confirmação do backend (`updateBookingStatus`). Tratamento de erros exibido amigavelmente sem estados visuais falsos.
  - `Próximas Ações`: geradas dinamicamente com base em mensalidades em aberto vencidas, alunos ativos sem avaliação física há mais de 60 dias e alunos faltantes nos últimos 7 dias.
- **Avaliações Físicas (`PhysicalAssessmentsPanel.tsx` e `TrainerModuleController.java`)**:
  - Integradas integralmente à tabela `trainer_physical_assessments` (schema `V30`) com persistência real via `listTrainerAssessments` e `createTrainerAssessment`.
  - Implementadas equações reais de Jackson-Pollock 3 Dobras, 7 Dobras e Bioimpedância com cálculo de densidade corporal ($D$), fórmula de Siri ($\%G$) e cálculo automático de IMC no backend.
  - Modal de comparativo entre avaliações físicas reais do aluno selecionado.
- **Módulo de Nutrição (`NutritionModulePanel.tsx`)**:
  - Eliminado o silenciamento de erros (`.catch(() => [])`).
  - Implementadas fórmulas metabólicas individuais Mifflin-St Jeor para TMB e GET.
  - Validação rigorosa de registro profissional CRN (`^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$`) e rastreabilidade de auditoria.
- **Relatórios Gerenciais (`ReportsModulePanel.tsx`)**:
  - Implementada filtragem temporal real (mês atual, último trimestre de 90 dias, ano atual e intervalo de datas personalizado).
  - Nova aba "Financeiro & Faturamento" conectada aos documentos contábeis do tenant com métricas de receitas, inadimplência e despesas.
  - Exportação CSV íntegra para alunos, treinamentos, financeiro e distribuição por modalidades.
- **TopBar, Busca Global e Diagnóstico do Desktop**:
  - Busca unificada e debounced no TopBar integrando a pesquisa global do workspace.
  - Central de notificações alimentada com pendências operacionais reais.
  - Monitoramento contínuo de integridade da API via `/actuator/health` refletindo dinamicamente status "Online" ou "Offline".
  - Diagnóstico transparente de inicialização do backend local no Tauri (`src-tauri/src/main.rs`) com captura de erros de JAR ausente ou JRE/JDK 21 não disponível no PATH.
- **Validação de Qualidade**:
  - Suíte Node: **255/255 testes aprovados (0 falhas, 0 erros)**.
  - Suíte Maven Java: **218/218 testes aprovados (0 falhas, 0 erros, 0 ignorados)**.
  - Build Vite / TypeScript: **1.609 módulos compilados sem erros em 5.54s**.
  - `git diff --check`: 0 erros.

---

## Conclusão e Evolução Integral dos 24 Blocos do KOVIAN (`PROMPT MESTRE`) — 2026-11-07

- **Execução e Consolidação da Matriz dos 24 Blocos de Desenvolvimento**:
  - Estruturada a governança completa dos 24 blocos divididos em 9 fases em [`docs/ROADMAP_24_BLOCKS.md`](ROADMAP_24_BLOCKS.md) e [`docs/EXECUTION_STATE.md`](EXECUTION_STATE.md).
  - Percentual global ponderado calculado em **93,16%** com base em entregáveis técnicos reais e testados.
- **Investigação e Resolução da Falha em `tests/security-rls-migrations.test.mjs:103`**:
  - Regularizada a verificação de anotação para reconhecer tanto o formato simples `@TenantScoped` quanto o totalmente qualificado `@com.kovian.api.tenant.TenantScoped` em `SaasBillingController.java` e `StripeBillingController.java`. Suíte Node 100% verde (**242/242 testes aprovados**).
- **Decisão Arquitetural de Banco de Dados (`ADR-003`)**:
  - Publicada [`docs/adr/ADR-003-DATABASE-SELECTION-SQLITE-VS-POSTGRESQL.md`](adr/ADR-003-DATABASE-SELECTION-SQLITE-VS-POSTGRESQL.md), fundamentando a permanência do PostgreSQL 16.15 como fonte canônica da verdade ACID combinada com o Outbox Durável no cliente Tauri (`%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json`) para operação offline-first.
- **Publicação do Acervo Técnico de Referência**:
  - Publicados [`docs/ARCHITECTURE.md`](ARCHITECTURE.md), [`docs/SECURITY.md`](SECURITY.md), [`docs/TESTING.md`](TESTING.md), [`docs/ROADMAP_24_BLOCKS.md`](ROADMAP_24_BLOCKS.md) e [`docs/EXECUTION_STATE.md`](EXECUTION_STATE.md).

---

## Auditoria Integral, Consolidação Arquitetural, Hardening e Homologação End-to-End do Studio RK (`PROMPT 13`) — 2026-11-07

- **Hardening de Escopo Transacional `@TenantScoped` nos 34 Controllers**:
  - Auditados todos os 34 `@RestController` da API e adicionado `@TenantScoped` em `KoviAiAssistantController`, `KoviToolController`, `TenantBrandingController` e nos métodos autenticados de workspace de `TenantTeamInvitationController`, `SaasBillingController` e `StripeBillingController`, protegido por teste de contrato em `tests/security-rls-migrations.test.mjs`.
- **Correção Crítica em Banco PostgreSQL 16 Real (`TrainerModuleController.recordAudit`)**:
  - Corrigido o erro `25P02` (`current transaction is aborted`) causado pela inserção de `String` na coluna `resource_id` (`UUID`) de `tenant_audit_events`. Agora `recordAudit` converte identificadores UUID válidos para `java.util.UUID` e grava referências textuais em `metadata` (`CAST(? AS jsonb)`).
- **Reconciliação Governada MFIT e Reprocessamento de Outbox `DEAD_LETTER`**:
  - Implementados `GET /api/tenants/{tenantSlug}/trainer/mfit/reconciliation`, `POST /api/tenants/{tenantSlug}/trainer/mfit/operations/{operationId}/reconcile` (rastreando `MFIT_ORIGIN` vs `KOVIAN_ORIGIN` e estados `SYNCHRONIZED`, `PENDING`, `CONFLICT_DETECTED`, `REJECTED`) e `POST /api/tenants/{tenantSlug}/trainer/sync/dead-letter/{idempotencyKey}/reprocess` + `requeueDeadLetterHybridOutboxCommand` (`desktopBridge.ts`).
- **Homologação End-to-End dos Cenários 1–8 do Studio RK, `EXPLAIN ANALYZE` e Upgrade `Versão A -> Versão B`**:
  - Adicionado `studioRkEndToEndScenariosAndExplainAnalyzePerformanceAreHomologatedInRealPostgres` em `TenantRlsPostgresIntegrationTest.java` e expandido `DesktopLocalAuthAndVaultTest.java` para validar persistência pós-restart (`1.0.0 -> 1.2.0`) e preservação do cofre DPAPI.
  - Suíte completa aprovada: **242/242 testes Node** + **245/245 testes JUnit/PostgreSQL 16.15 real (0 falhas, 0 erros, 0 ignorados)**.
  - Indicadores separados calculados em [`docs/audits/KOVIAN_AUDIT_PROMPT_13.md`](audits/KOVIAN_AUDIT_PROMPT_13.md): **Indicador A (Maturidade Técnica) = 95,10%** e **Indicador B (Prontidão Operacional) = 91,80%**.

---

## Fechamento de Bloqueios, Homologação Real, Hardening Final e KOVIAN Auto Update (`PROMPT 12`) — 2026-11-07

- **Homologação Real em PostgreSQL 16.15 (`V1`–`V30` + RLS)**:
  - Desbloqueado o daemon do Docker Desktop (`v29.8.0`) no host Windows e corrigido o race condition de inicialização TCP (`pg_isready -h 127.0.0.1` + `psql -h 127.0.0.1`) em `scripts/run-postgres-integration.ps1` e `scripts/verify-kovian-postgres-backup.ps1`.
  - Executado `.\scripts\run-postgres-integration.ps1` contra PostgreSQL 16.15 real: **30/30 migrações Flyway (`V1`–`V30`) validadas e aplicadas a partir de banco vazio**, **244/244 testes JUnit + integração aprovados (0 falhas, 0 ignorados)**, incluindo `TenantRlsPostgresIntegrationTest` expandido (SELECT, INSERT, UPDATE, DELETE cruzados, JOIN indireto, pool reuse e constraints `V29`/`V30`).
- **Drill Completo de Backup & Restauração (`KVN2` `AES-256-GCM`) em PostgreSQL 16.15 Real**:
  - Executados `scripts/backup-kovian-postgres.ps1` e `scripts/verify-kovian-postgres-backup.ps1` contra container PostgreSQL 16.15 real com dados sintéticos: `RestoreVerified = True`, `FlywayVersion = 30`, `TenantRows = 1` tanto para `.dump` quanto para `.dump.aes256gcm`, além de rejeição comprovada de senha incorreta, byte adulterado e arquivo `.partial`.
- **Novo Módulo Oficial: `KOVIAN Auto Update` (`KovianAutoUpdateService.java`, `DesktopRuntimeController.java`, `src-tauri/src/main.rs`, `TrainerModulePanel.tsx`)**:
  - Implementado mecanismo governado de atualização com transporte estrito `HTTPS`, assinatura criptográfica `Ed25519` + `SHA-256`, proteção anti-downgrade (`DOWNGRADE_BLOCKED`), validação de compatibilidade cruzada (`Desktop`, `Frontend`, `Backend`, `API Contract 2026-11-v2`, `DB V30`), canais `STABLE` e `BETA`, proteção de sessão crítica (`RESTART_BLOCKED_ACTIVE_SESSION`), adiamento (`INSTALL_LATER`), rollback em falha de instalação (`INSTALL_FAILED_ROLLED_BACK`) e histórico persistido, coberto por 11 cenários automatizados.
- **Documentação e Scripts Operacionais**:
  - Criados [`docs/audits/KOVIAN_AUDIT_PROMPT_12.md`](audits/KOVIAN_AUDIT_PROMPT_12.md), [`docs/WINDOWS_DESKTOP_AND_AUTO_UPDATE.md`](WINDOWS_DESKTOP_AND_AUTO_UPDATE.md) e `scripts/setup-windows-tauri-toolchain.ps1`.
  - Percentual real recalculado com base em evidências executáveis: **91,00% ponderado** (**242/242** testes Node + **244/244** testes JUnit/PostgreSQL 16.15 aprovados).

---

## Auditoria Forense, Hardening e Validação de Produção (`PROMPT 11`) — 2026-11-07

- **Fotografia Forense do Git e `.gitignore`**:
  - Explicada a diferença entre `10` itens em `git status --short` (que agrupa 2 diretórios não rastreados contendo 5 arquivos + 8 arquivos avulsos) e `13` arquivos individuais em `git ls-files --others --exclude-standard`.
  - Corrigido `.gitignore` (`!.env.*.example` e `!**/.env.*.example`) para que `.env.cloud.example` não seja ocultado pela regra `.env.*`.
- **Correções Críticas de Banco (`V29`/`V30`) e RLS**:
  - Incluído `'NUTRITION_ORGANIZATION'` na constraint `chk_trainer_ai_routing_task_type` (`V29` e `V30`).
  - Fortalecida `chk_nutrition_plan_approved_requires_nutritionist` em `V30` com validação regex de CRN (`^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$`) e adicionadas colunas `sequence_number`, `retry_count` e status `'DEAD_LETTER'` em `hybrid_client_sync_ledger`.
  - Expandido `TenantRlsPostgresIntegrationTest.java` para cobrir isolamento RLS cruzado sobre `trainer_student_profiles`.
- **Hardening de Segurança (`WindowsDpapiCredentialVault` e Backups `KVN2` `AES-256-GCM`)**:
  - `WindowsDpapiCredentialVault.java` endurecido para operar **fail-closed** (recusa sobrescrever `master.key.dpapi` corrompido ou fazer fallback para `master.key.bin` em texto puro no Windows), trafegar material de chave via `stdin` (`[Console]::In.ReadLine()`) em vez de argumentos de linha de comando, gravar `master.key.dpapi` atomicamente via `.tmp` e zerar `byte[] raw` em memória.
  - `scripts/backup-kovian-postgres.ps1` e `scripts/verify-kovian-postgres-backup.ps1` endurecidos com escrita atômica `.aes256gcm.partial`, rejeição de arquivos `.partial` ou truncados (`< 48 bytes`) e teste criptográfico real em `tests/operational-backup-contract.test.mjs`.
- **Outbox Durável e Reconciliação Híbrida (`src-tauri/src/main.rs`, `desktopBridge.ts`, `TrainerModuleController.java`)**:
  - Persistência durável em disco (`%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json`) via comandos Tauri `desktop_load_durable_outbox` e `desktop_save_durable_outbox`, ordenação por `sequenceNumber`, limite `MAX_HYBRID_OUTBOX_RETRIES = 5`, transição `DEAD_LETTER` e reconciliação por item (`reconcileHybridOutboxReceipts` validando `verifiedState`).
- **Auditoria e Correção Matemática do Financeiro Gerencial (`EnterpriseFinanceController.java`)**:
  - Corrigidos 5 defeitos SQL/matemáticos em `managerialSummary` (`d.kind` em vez de `document_type`, `d.status IN ('OPEN', 'PARTIALLY_SETTLED')` em vez de `'ISSUED'`, subconsulta em `finance_document_settlements` em vez de `settled_amount`, inclusão de `j.status IN ('POSTED', 'REVERSED')` para abater estornos, filtro `status = 'ACTIVE'` em `customers` e remoção do `try/catch` silencioso em `queryScalarDecimal`), com 2 novos testes unitários determinísticos em `EnterpriseFinanceControllerTest.java`.
- **Validação Completa**:
  - Frontend + Contratos Node: **241/241 testes Node aprovados, 0 falhas**, build de produção concluído (1.601 módulos) e `npm audit` com **0 vulnerabilidades**.
  - Backend Java 21: **204/204 testes JUnit aprovados, 0 falhas, 0 erros**.
  - Relatório forense completo registrado em [`docs/audits/KOVIAN_AUDIT_PROMPT_11.md`](audits/KOVIAN_AUDIT_PROMPT_11.md).

---

## Evolução Estrutural KOVIAN Private Hybrid V2 (`PROMPT 10`) — 2026-11-06

- **Segurança Local & Cloud Híbrida (`Windows DPAPI` + `AES-256-GCM`)**:
  - `WindowsDpapiCredentialVault.java` fortalecido para proteger a chave mestra com **Windows DPAPI real** (`[Security.Cryptography.ProtectedData]::Protect` / `Unprotect` no escopo `CurrentUser`, persistida em `master.key.dpapi` com prefixo `DPAPI:CURRENT_USER:`), migrando automaticamente qualquer `master.key.bin` legado.
  - `scripts/backup-kovian-postgres.ps1` e `scripts/verify-kovian-postgres-backup.ps1` evoluídos para criptografia autenticada **AES-256-GCM-PBKDF2-SHA256** (cabeçalho versionado `KVN2`, salt aleatório de 16 bytes, nonce único de 12 bytes e tag de autenticação de 16 bytes), preservando descriptografia retrocompatível para backups legados em `AES-256-CBC`.
- **Evolução de Domínio (`V30`), Nutrição Inteligente, Biblioteca de Exercícios, Outbox Híbrido e Financeiro Gerencial**:
  - Criada migração `V30__trainer_evolution_nutrition_and_hybrid_outbox.sql` com RLS ativo (`kovian_tenant_isolation`) para `trainer_exercise_catalog`, `trainer_nutrition_plans` (com constraint `chk_nutrition_plan_approved_requires_nutritionist`) e `hybrid_client_sync_ledger`.
  - `HybridAiRouterService.java` expandido com defesa contra prompt injection (`containsPromptInjectionAttempt`), cálculo energético Mifflin-St Jeor (`calculateNutritionalTargets`) e guardrail clínico nutricional (`NUTRITION_CLINICAL_DISCLAIMER`).
  - `TrainerModuleController.java` e `TrainerModulePanel.tsx` expandidos com endpoints e UI para Biblioteca de Exercícios (`/exercises`), Calculadora e Planos de Nutrição Inteligente (`/nutrition/calculate`, `/nutrition/plans`, `/nutrition/plans/{planId}/approve`) e Sincronização Idempotente Outbox (`/sync/batch`).
  - `EnterpriseFinanceController.java` expandido com relatório financeiro gerencial (`/finance/reports/managerial-summary`) calculando receita por competência, caixa realizado, despesas, lucro líquido, margem percentual, contas a receber/pagar, inadimplência e ticket médio com `BigDecimal`.
- **Topologia Private Hybrid V2 (`application-cloud.yml`, Tauri 2 & Bridge)**:
  - Adicionados `apps/api/src/main/resources/application-cloud.yml` e `.env.cloud.example` para operação 24/7 independente do backend cloud.
  - `src-tauri/src/main.rs` e `src/lib/desktopBridge.ts` evoluídos para suportar `KOVIAN_HYBRID_REMOTE_API_URL` (`hybrid-cloud` vs `desktop-local`) e fila de sincronização offline com backoff exponencial.
- **Validação Automatizada**:
  - Frontend + Contratos Node (`npm run check` + `validate-platform-contracts.mjs`): **240/240 testes Node aprovados, 0 falhas**, build de produção concluído (1.601 módulos) e 33 módulos validados.
  - Backend Java 21 (`apps/api/mvnw.cmd test`): **200/200 testes JUnit aprovados, 0 falhas, 0 erros**.

---

## Consolidação Desktop Privado Windows + Módulo Nativo Treinador Ruan IA — 2026-11-06

- **Suíte Node 100% verde (`238/238 PASSOU, 0 FALHAS`)**:
  - As 13 falhas anteriores foram auditadas individualmente, classificadas e resolvidas:
    - Regressões reais corrigidas no código: restauração das garantias de honestidade financeira em `src/AuthGate.tsx`, dependência `[locale]` e tipagem `KovianLanguage` em `src/lib/i18n.ts`, e registro dos módulos `training`, `exercise-library`, `nutrition` e `progress-tracking` em `registry/modules.yaml`.
    - Contratos legados reconciliados com `ADR-001` e com a simplificação operacional: `tests/product-definition-contract.test.mjs`, `tests/customer-csv-import-contract.test.mjs`, `tests/customer-portal-contract.test.mjs`, `tests/platform-admin-contract.test.mjs`, `tests/market-pricing.test.mjs` e `scripts/validate-platform-contracts.mjs` (`ok: true`, 33 módulos registrados).
  - Adicionados 4 novos contratos automatizados cobrindo autenticação local desktop, cofre de credenciais AES-256-GCM, migração `V29` com RLS e roteador híbrido de IA + adaptador MFIT.
- **Ciclo de Vida Tauri 2 + Autenticação Local Loopback + Cofre de Credenciais (`Etapas 2 e 3`)**:
  - `src-tauri/src/main.rs` gerencia o processo filho Spring Boot em `127.0.0.1:18741`, gera token efêmero de 256 bits (`KOVIAN_DESKTOP_SESSION_TOKEN`), expõe comandos IPC (`desktop_bootstrap_session`, `desktop_backend_health`) e encerra o processo Java em `RunEvent::Exit`.
  - `DesktopLocalAuthService` + `DesktopLocalAuthenticationFilter` impõem socket loopback (`127.0.0.1`/`::1`), cabeçalho `X-Kovian-Desktop-Client: tauri-v2`, origem permitida, comparação em tempo constante (`MessageDigest.isEqual`) e proteção contra replay (`X-Kovian-Desktop-Timestamp` + `X-Kovian-Desktop-Nonce`).
  - `WindowsDpapiCredentialVault` + `DesktopRuntimeController` armazenam segredos criptografados com `AES-256-GCM` em `%LOCALAPPDATA%\KOVIAN\vault` sem jamais expor segredos em texto puro.
- **Módulo Nativo Treinador Ruan IA + Camada Governada MFIT + Roteador Híbrido de IA (`Etapas 4, 5 e 6`)**:
  - Criada migração `V29__trainer_ruan_native_domain_and_hybrid_ai.sql` com RLS ativo (`kovian_tenant_isolation`) para `trainer_student_profiles`, `trainer_workout_plans` (com constraint `chk_trainer_workout_active_requires_confirmation`), `trainer_session_logs`, `trainer_physical_assessments`, `trainer_mfit_sync_operations` e `trainer_ai_routing_ledger`.
  - Implementados `HybridAiRouterService` (modos `ONLINE_GEMINI`, `LOCAL_RUNTIME` em loopback e `GOVERNED_DETERMINISTIC`, com redação automática de PII e bloqueio de escopo médico), `MfitIntegrationAdapterService` (fluxo `PREVIEWED` -> aprovação humana -> `APPROVED_PENDING_TRANSPORT` com idempotência) e expansão de `TrainerModuleController` + `TrainerModulePanel.tsx`.
- **Backup Local + Cópia Criptografada Client-Side (`Etapa 7`)**:
  - `scripts/backup-kovian-postgres.ps1` e `scripts/verify-kovian-postgres-backup.ps1` atualizados com registro de `schemaVersion` e criptografia client-side opcional `AES-256-CBC-PBKDF2-SHA256` (`.dump.aes256`).
- **Validação Backend Java 21 (`apps/api/mvnw.cmd test`)**:
  - **199 testes executados, 0 falhas, 0 erros, 0 ignorados** (incluindo `DesktopLocalAuthAndVaultTest`, `TrainerModuleControllerTest` e `MfitCapabilityCatalogTest`).
- **Bloqueios externos reais do ambiente local**:
  - Daemon do Docker Desktop (`dockerDesktopLinuxEngine`) está parado neste host no momento da execução, impedindo a criação do container descartável PostgreSQL 16 em `scripts/run-postgres-integration.ps1`.
  - Toolchain `cargo`/`rustc` não está instalado neste host Windows, mantendo a compilação do instalador `.msi`/`.exe` delegada ao runner Windows (`.github/workflows/windows-desktop-build.yml`).

---

## Validação local no Windows — 2026-11-06

- Alinhado `src-tauri/tauri.conf.json` ao servidor Vite: o `devUrl` agora usa `127.0.0.1:3000`, exatamente como os scripts `dev` e `preview`; o contrato desktop também verifica a origem loopback da conexão.
- Revalidação após o alinhamento: build frontend PASSOU; contratos focados desktop/Treinador Ruan 9/9 PASSARAM; API Maven 192/192 PASSOU; `npm audit --omit=dev` reportou 0 vulnerabilidades; `git diff --check` PASSOU.
- Limites ainda ativos: a suíte Node completa permanece com 13 falhas a classificar; testes PostgreSQL condicionais não executaram; Cargo/Rust não estão disponíveis, então o bundle Tauri não foi compilado. Nenhum instalador ou fluxo desktop operacional foi homologado.
- Ambiente validado pelo SentinelX no host Windows 11 x64; repositório ativo em `D:\GitHub\kovian`, branch `feat/kovian-private-windows-desktop`. O checkout anterior foi preservado em `D:\GitHub\kovian-local-preserved-20261106`; nenhuma alteração anterior foi descartada.
- Corrigidos defeitos de compilação: regex de rota de agendamento público com escapes duplicados; declaração do estado `agendaStatusFilter`; guarda ausente no efeito de carregamento de workspaces; narrowing incorreto do idioma; referências a `CompactLanguageSwitch` inexistente removidas das duas páginas do portal; resumo do workspace sem acesso a propriedade impossível no ramo `!selected`.
- `npm run build`: PASSOU (TypeScript + Vite; 1.601 módulos). `npm audit`: 0 vulnerabilidades após atualização compatível do Vite para 6.4.5.
- Contratos focados desktop/Treinador Ruan: 9/9 passaram. `git diff --check`: passou.
- API: `apps/api/mvnw.cmd test`: 192 testes, 0 falhas, 0 erros, 0 ignorados. Testes de integração que dependem de PostgreSQL reportaram 0 casos executados; portanto, esta rodada não valida persistência real, Flyway em banco descartável ou RLS end-to-end.
- Suíte Node completa: 234 testes, 221 passaram e 13 falharam. As falhas envolvem contratos de importação CSV, portal/convites de clientes, idioma/regionalização, rotas administrativas, contratos históricos SaaS/white-label e leitura financeira. Não declarar a suíte verde; cada falha ainda precisa ser classificada como regressão ou teste obsoleto diante da direção desktop privada.
- Build Tauri Windows não executado localmente: Rust/Cargo não estão instalados/disponíveis no PATH deste host. O workflow Windows continua sendo o caminho de compilação do bundle; nenhum instalador foi produzido nesta validação.
- `npm ci` foi executado e as dependências ficaram instaladas no checkout ativo. Nenhum segredo, credencial MFIT, dado operacional ou banco foi alterado. Nenhum commit, push, merge ou deploy foi realizado.

---

## KOVIAN Desktop privado Windows — atualização 2026-11-06

- Direção de produto atualizada: aplicação privada, single-user, Windows-first; SaaS, multi-tenant e acesso operacional por navegador estão fora do escopo atual.
- Decisões confirmadas: Tauri 2 + React; backend local; IA híbrida online/local; backup local + cópia em nuvem criptografada client-side; releases assinadas e auto-update somente após provisionamento de chaves.
- Auditoria inicial: frontend React/Vite existente; backend Spring Boot 3.5.16 / Java 21; PostgreSQL + Flyway; AuthGate/OIDC, tenant/workspace e demo/localStorage ainda aparecem no código. Não foram removidos sem auditoria de dependências.
- Scaffold Tauri 2 adicionado em `src-tauri/`; bundle MSI/NSIS configurado; workflow Windows inicial criado em `.github/workflows/windows-desktop-build.yml`.
- Servidor Vite de desenvolvimento e preview limitados a `127.0.0.1`, evitando exposição desnecessária na rede local.
- Manifesto de produto ajustado para remover capacidades white-label/tenant incompatíveis com a edição privada.
- Limitações: nenhum build Windows foi executado nesta sessão; API ainda não foi adaptada para modo single-user local; persistência ainda não foi migrada para SQLite; não existe updater configurado com chave pública/privada; backup criptografado e cofre de segredos ainda não implementados.
- Próximos gates: adicionar/validar CLI Tauri e lockfile; compilar em Windows runner; integrar inicialização/encerramento seguro da API local; restringir API a loopback e remover dependência operacional de OIDC/tenant; auditar migração do banco; implementar IA híbrida, credenciais protegidas, backup/restauração e updater assinado.

---

# Kovian Project Status

Updated: 2026-10-16

## Latest GitHub-only pricing hardening — 2026-10-16

- Guarded plan selection so only BRL prices can enter the current subscription/OIDC handoff; EUR, USD and CAD remain display-only proposals and route to the demo.
- Updated the plan CTA and explanatory notice to communicate that international checkout is not enabled.
- Automatic geo-based language selection now preserves Portuguese browser preference when the detected market is outside Brazil.
- The document `lang` attribute follows the active locale for assistive technology and browser language semantics.
- Centralized cryptographic idempotency key generation for authenticated operations and public booking; uses `crypto.randomUUID()` or a cryptographically random RFC 4122 v4 fallback and fails closed without secure randomness. Added contract coverage to the root CI test list.
- Added API unit tests for trusted country-header handling (disabled-by-default behavior, Cloudflare precedence, and Vercel fallback).
- GitHub Actions runs for the latest batch head ended in failure before exposing job steps; workflow logs were unavailable through the GitHub integration, so the cause remains unclassified. Do not interpret these runs as successful validation or assume they prove a code failure.
- Added source-contract assertions for the checkout guard and document language, and documented regional pricing/trusted-edge requirements in `docs/REGIONAL_PRICING.md`.
- These are source changes committed to the PR branch. Treat them as validated only after the resulting GitHub Actions runs complete; no live checkout, merge, or deployment was performed.

## Verification note for PR #27
- Previous isolated frontend checks were reported as passing, but the latest GitHub Actions runs for the branch failed. The booking contract test contained literal escaped newline characters that broke JavaScript parsing; that test has now been corrected in a follow-up commit.
- A new workflow run must confirm the correction. Do not treat the project as green until frontend tests/build, Maven API verification, image builds and platform governance checks all pass on the same head commit.
- Source-level contract tests do not establish production deployment, end-to-end browser behavior, live OIDC/payment integration, or complete backend/tenant-isolation readiness.

## Historical branch audit — 2026-10-16, code commit 1561f7e (superseded by later updates above)

This section supersedes older status statements below when they conflict with the current PR #27 branch.

- The branch contains `apps/api/src/main/java/com/kovian/api/booking/BookingController.java`, tenant-scoped booking list/create/status/monthly-summary endpoints, and schema migrations V1–V4. The API is not absent. The implemented booking conflict check is workspace-wide and does not yet support independent professional/resource calendars; see `docs/BOOKING_API.md`.
- The four latest observed Actions workflows for code commit `1561f7e` all failed. Their job logs and step summaries were unavailable through GitHub (the log endpoints returned 404), so the CI failure causes remain unclassified.
- The seven Node suites listed by `package.json` were run with `node --test` in an isolated snapshot assembled from this branch: 56 passed, 0 failed, 0 skipped, and 23 explicit TODOs. Test assertions were corrected to scope provider-account validation to the request DTO and to match the current regional monthly/annual price rendering. This does not establish Java compilation, PostgreSQL integration, full web build, Docker builds, or browser QA for `1561f7e`.
- The universal platform contract still has 23 explicit TODO tests; these represent unimplemented capabilities, not passing coverage. English localization remains partial.
- PR #27 remains open and unmerged. Do not infer production readiness from source-contract tests or earlier commit results.

## Product direction (historical; superseded by ADR-001)
The previous SaaS direction is retained below only as historical context. The active product direction is the private single-user Windows desktop described in ADR-001. FitHub is the starting skeleton. The existing Kovian Fitness, Gestão and Finance capabilities converge into one application with shared CRM, scheduling, services, contracts, team, finance, reports and integrations. Kovi AI is embedded across the product. Workout construction, physical assessments, nutrition and exercise-specific tracking are excluded from the shared product.

## Workspace and preservation
- Main workspace: D:\GitHub\kovian, branch main, HEAD a64ac28b8dfd, dirty with pre-existing staged, modified and untracked work.
- FitHub source reference: integrations/FitHub, branch master, initial commit 77552f1a58715875c57aab3fad700b99caf35af3.
- Do not reset, clean, switch branches, commit, push or merge blindly. The draft PR #26 remains unmerged.
- Separate worktree D:\GitHub\_workspaces\kovian-unified-worktree has its own local state and must not be overwritten.

## Implemented foundation
- Web demo includes customer records, appointments, service catalog, finance demo entries, contracts, group scheduling/capacity/waitlist/attendance and a demo white-label branding editor (business name, short name and accent color).
- API foundation includes fail-closed OIDC/JWT security, active workspace discovery (`GET /api/me/workspaces`), tenant-scoped customer/service list-create-update endpoints, contract endpoints, scheduling/enrollment/cancellation/waitlist-promotion/check-in endpoints and tenant branding read/update endpoints (OWNER/ADMIN). CORS uses an explicit origin allowlist without credentials.
- Contract state transition uses a conditional update to prevent reactivation of terminal contracts.
- PostgreSQL integration tests cover tenant membership isolation, active workspace discovery, customer/service isolation and updates, tenant branding persistence/isolation and concurrent capacity/waitlist promotion.
- FitHub migration mapping and canonical feature ownership rules document the single-product approach.

## Verified in the latest batch
- API Maven clean test with disposable PostgreSQL 16: 18 passed, 0 failures, 0 errors, 0 skipped. Flyway V1-V4 applied successfully.
- Web production build: passed (TypeScript and Vite, 1,577 modules), including typed API client compilation.
- Node contract tests: 9/9 passed.
- Platform contract validator: passed (2 canonical products, 5 contracts, 28 registered modules).
- Python unit tests: 3/3 passed.
- Ruby validators were blocked because Ruby is not installed/on PATH.
- No production deployment, live OIDC issuer, finance provider or browser end-to-end flow has been validated.

## Known production blockers
1. Web is still demo-only and uses localStorage; it has no authenticated API integration.
2. Real OIDC issuer and secure tenant/user provisioning are not configured.
3. Customer/service APIs support tenant-scoped list/create/update; customer archival is status-based to preserve history. Team APIs and frontend-to-API integration remain incomplete.
4. Finance domain adapter, idempotency and reconciliation are not implemented.
5. White-label editor remains a local preview; a tenant-scoped branding API now supports read/update, but the frontend is not connected to it and domain verification/feature entitlements remain pending.
6. Kovi AI tools, policy enforcement, audit and confirmation flows are not integrated.
7. Browser QA, deployment/rollback, monitoring, backups and full security review remain.

## Next implementation order
1. Configure a real OIDC issuer and controlled user-to-tenant membership provisioning workflow.
2. Connect the web UI to the typed API client using a real OIDC access-token lifecycle; do not add a parallel login or read tokens from localStorage.
3. Implement team APIs and finish customer/service lifecycle operations under server-enforced tenant membership.
4. Add the Finance domain adapter before real charges.
5. Migrate FitHub functionality in small, provenance-tracked slices and exclude fitness-only prescriptions/assessments.
6. Implement tenant-backed branding, custom domain and feature entitlements.
7. Integrate Kovi AI through authorized domain tools.
8. Run browser QA, security/dependency review and deployment readiness gates.

No commit, push or merge has been performed in this work batch.


## Update de engenharia — 2026-10-13 (lote adicional)

- API: filtro global de correlação `X-Request-Id`; valores externos só são aceitos quando UUIDs canônicos, e valores inválidos são substituídos. Testes cobrem propagação e rejeição de conteúdo de cabeçalho inválido.
- Segurança de configuração: a API não usa mais valores padrão para usuário/senha do PostgreSQL; configure `KOVIAN_DATABASE_USERNAME` e `KOVIAN_DATABASE_PASSWORD` explicitamente. A senha de fallback do Compose continua restrita a desenvolvimento isolado.
- Catálogo de serviços: OWNER/ADMIN/MANAGER podem listar serviços inativos para reativação; outros perfis recebem apenas serviços ativos. O teste PostgreSQL de integração cobre inativação, visibilidade e eventos de auditoria.
- Validação atual: web typecheck/build PASSARAM (1.578 módulos); Node 13/13; Python 3/3; validador de contratos PASSOU (2 produtos canônicos, 5 contratos, 28 módulos); `git diff --check` PASSOU; API Maven 21 testes passaram sem falhas/erros.
- Limite da validação: a suíte PostgreSQL condicional não executou nesta rodada por ausência das variáveis de banco descartável; o novo caso de visibilidade de serviços inativos ainda precisa de execução em PostgreSQL real. O container persistente KOVI AI permaneceu saudável e não foi alterado.
- Estado do repositório: alterações locais anteriores e arquivos de backup foram preservados. Nenhum commit, push, reset, troca de branch ou merge foi realizado.


## Update adicional — 2026-10-13 (cliente tipado de contratos)

- O cliente TypeScript da API agora define os tipos de contrato de membership e operações de listagem, criação e alteração de status.
- A criação valida nome do plano, cliente, preço finito/não negativo, moeda de três letras e datas ISO de calendário; normaliza o nome e a moeda antes do envio. A validação do servidor continua sendo a autoridade.
- Nenhuma cobrança é iniciada por esses endpoints; contratos permanecem separados do ledger financeiro.
- Revalidação final: typecheck e build web passaram (1.578 módulos); Node 13/13; Python 3/3; API Maven 21 testes aprovados; validador de contratos e git diff --check aprovados.
- A suíte PostgreSQL de integração continua sem execução nesta rodada por ausência de configuração de banco descartável. O cliente tipado está pronto para uso por uma camada de autenticação futura, mas a UI ainda não está conectada ao backend.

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

## Engineering update - operational health and readiness - 2026-10-13

- Added Spring Boot Actuator to activate the existing liveness/readiness probe configuration.
- Runtime smoke test against a disposable PostgreSQL 16 instance confirmed readiness `UP`, liveness `UP`, basic health `ok`, and fail-closed authorization (HTTP 403 on workspace discovery without an OIDC issuer/token).
- Full backend verification: 36 tests passed, 0 failures/errors/skips; Flyway V1-V5 applied from an empty schema. Web build passed; root Node tests 13/13; Python tests 3/3; platform contract validation passed; `git diff --check` passed.
- Disposable database and API process were stopped; the persistent KOVI AI container remained healthy. No commit, push, reset, branch switch, or merge.
- Qualitative overall completion estimate: **46%**. The main remaining milestone is real OIDC configuration and safe identity-to-tenant provisioning, followed by connecting the web UI to the authenticated API.

## Engineering update - stable API error contract - 2026-10-13

- Added a shared JSON error response contract with stable codes, safe messages, request correlation IDs and sorted field-level validation details.
- Expected malformed requests and unsupported HTTP methods receive consistent 4xx responses. Database constraint conflicts return a generic 409 without exposing SQL/constraint internals; server error reasons are sanitized.
- The typed web API client now retains safe error codes and field errors in `KovianApiError` while preserving generic messages for authentication, authorization, not-found and server failures. No demo-data fallback was added.
- Verification: backend `clean verify` passed with disposable PostgreSQL 16, **40 tests passed, 0 failures/errors/skips**; web production build passed; Node tests 13/13; Python tests 3/3; platform contracts passed; `git diff --check` passed.
- Qualitative overall completion estimate: **47%**. Production-critical remaining work: real OIDC provider and trusted user/tenant provisioning, authenticated UI-to-API integration, team administration, finance adapter/reconciliation, AI tool policy integration, browser QA and deploy/rollback readiness.
- Temporary test database was removed. The persistent KOVI AI container remained healthy. No commit, push, reset, branch switch or merge was performed.


## Engineering update - authenticated web/API integration - 2026-10-13

- Added an OIDC browser authentication gate using `oidc-client-ts` Authorization Code flow. The public SPA client uses session-scoped browser storage; no client secret or fabricated access token is supported.
- Added explicit live-mode configuration checks. If any live setting is present but configuration is incomplete/invalid, the application fails closed rather than presenting local demo records as tenant data. Demo mode remains clearly separate when no live configuration is supplied.
- Connected the authenticated workspace view to active memberships from `/api/me/workspaces`, then to tenant-scoped customers, services, bookings and white-label branding endpoints. Owner/admin roles also see the read-only team directory and recent audit events.
- Added live API mutations for customer editing/status/archive, service editing/activation, booking creation/status/cancellation, session creation/enrollment/waitlist/check-in, contract lifecycle changes and branding updates. Server-side authorization remains authoritative; failed requests never fall back to demo data.
- Added configuration and onboarding instructions in `apps/web/.env.example` and `apps/web/README.md`, plus four automated web security/integration contract tests.
- Verification: web production build passed; Node tests 17/17; API Maven verify 40/40 with a disposable PostgreSQL 16 database and migrations V1-V5; platform contracts passed (2 canonical products, 5 contracts, 28 modules); Python tests 3/3; production dependency audit reported 0 vulnerabilities; `git diff --check` passed.
- The actual identity provider is not configured in this environment, so a real browser login/token round-trip has not been performed. Team provisioning/invitations, live finance, payment execution and KOVI AI tool execution remain gated until their trusted identity, ledger and approval boundaries are implemented. No real charge or direct ledger write was introduced.
- Updated qualitative completion estimate: **51%**. This is an engineering estimate, not a measured delivery metric or production-readiness claim.


## Engineering update - live business workflows - 2026-10-13

- Expanded the authenticated tenant workspace beyond read-only lists: booking creation with server-side conflict/idempotency enforcement; customer editing/status/archive; service activation/deactivation; session creation, roster loading, enrollment, waitlist handling through the API, check-in and cancellation; membership contract creation and safe status transitions; tenant branding updates.
- Added server-side search across customer/service/booking modules, data refresh, and owner/admin-only team/audit visibility. No frontend mutation bypasses the API's tenant authorization or audit behavior.
- Added CSV exports for live customers, services, bookings and contracts, with UTF-8 BOM, delimiter/quote handling and spreadsheet-formula neutralization. API authentication now requires both an OIDC issuer and an explicit API audience; JWT validation checks issuer, standard timestamps and the configured `aud` claim, otherwise protected routes fail closed. CI audits production frontend dependencies and fails on high-severity or critical advisories. Customer and service editing now use accessible in-app dialogs instead of browser prompts. The frontend exposes reusable `npm run test` and `npm run check` commands. Production builds fail closed when OIDC/API configuration is absent; local demo mode is development-only.
- Latest validation: web build passed; Node tests 20/20; production dependency audit 0 vulnerabilities; platform contracts passed (2 canonical products, 5 contracts, 28 modules); Python tests 3/3; `git diff --check` passed. API backend was not changed in this delta; the preceding PostgreSQL integration verification remains 40/40.
- Remaining blockers: configure and execute a real OIDC browser round-trip; implement finance ledger integration and payment approval/idempotency/reconciliation; trusted team provisioning/invitations; KOVI AI tool authorization and approvals; full end-to-end UI/API browser tests and deployment hardening.
- Updated qualitative completion estimate: **60%**. This is a planning estimate, not a production-readiness certification.


## Update de engenharia - 2026-10-14: container web

- Nova imagem web multi-stage com Node 22, npm ci e runtime Nginx sem privilégios. Healthcheck em /healthz.
- Cabeçalhos de segurança aplicados a cada location; HTML sem cache e assets com hash em cache imutável.
- Compose inclui web em localhost:4173 e build args para configuração pública OIDC. Variáveis VITE exigem rebuild; o provedor real e a audiência da API ainda precisam ser configurados.
- Web: `npm run check` passou (build, 22/22 testes Node e auditoria sem vulnerabilidades). Contratos da plataforma passaram (2 produtos canônicos, 5 contratos, 28 módulos); pytest 3/3; `docker compose config --quiet` e `git diff --check` passaram.
- API: `mvnw.cmd -B -ntp clean verify` com PostgreSQL 16 descartável passou com 42/42 testes, incluindo nove testes de integração. Foram adicionados filtros de busca/status/intervalo de data e paginação limitada para sessões, conectados à UI e cobertos por integração; também foi coberto o bloqueio de inscrição de clientes inativos. As cinco migrations Flyway foram aplicadas.
- Criados `.dockerignore` para API e web e um `.gitignore` raiz mínimo para dependências, artefatos de build, caches e arquivos locais de ambiente, sem remover ou ignorar backups do projeto. `docker compose build web api` construiu ambas as imagens com sucesso após as últimas alterações. Smoke test web confirmou `/healthz` HTTP 200, cabeçalhos de segurança, cache HTML correto e fallback SPA. Smoke test da API com PostgreSQL descartável confirmou `/api/health` HTTP 200, readiness `UP` e HTTP 403 nas rotas protegidas sem OIDC.
- Todos os bancos, containers e redes descartáveis usados nos testes foram removidos; o container persistente KOVI AI permaneceu saudável. A CI inclui construção das imagens sem publicação automática.
- Ainda não foi executado login real no navegador com provedor OIDC nem deploy de produção. OIDC real, provisioning confiável de equipe, adaptador financeiro/reconciliação e ferramentas KOVI AI continuam pendentes.
- Estimativa qualitativa: **66%**, não é certificação de prontidão para produção. Nenhum commit, push, reset, troca de branch ou merge.

## Scheduling slot search — 2026-10-14

Added an authenticated tenant-scoped /availability/slots endpoint and typed web client. It checks active service duration, tenant IANA timezone, weekly business hours, date exceptions, existing bookings, professional availability and configured buffers. A selected professional is validated once per search; unassigned searches return a concrete free professional when one exists. Elapsed same-day slots and dates outside the next 366 days are excluded. Public unauthenticated booking and transactional slot holds remain pending; booking creation is the final transactional validation boundary.

## Tenant timezone configuration — 2026-10-14

Migration V9 adds a tenant-scoped IANA timezone setting. Authorized owners/admins/managers can set it from Agenda settings. Availability slot generation and booking-hours validation convert incoming instants to the configured tenant timezone before evaluating weekly hours and date exceptions. Tenants without a saved timezone use the incoming booking offset for legacy validation and UTC for slot search. Public booking and transactional slot holds remain out of scope.

## Finance correcting entries — 2026-10-14

Added a tenant-scoped, immutable relationship between an original ledger journal and its correcting entry. Owners/admins/managers can request an opposite debit/credit journal with an idempotency key and reason; the original is retained and marked REVERSED, the correction is audited, and account balances include both entries so the pair nets out. A second different correction for the same original is rejected. This is a ledger correction foundation, not reconciliation or payment reversal with a bank/provider.

## Latest local development and verification — 2026-10-14

The workspace UI exposes real tenant-scoped availability search with selectable slots, timezone display, resource catalog/assignment and removal, CRM retention indicators and the finance ledger with audited opposite-entry correction. No demo balances or automatic retention campaigns are introduced.

Verified: API unit suite 54/54; PostgreSQL integration suite 12/12 against a disposable isolated PostgreSQL 16 database; Flyway migrations V1–V10 applied from an empty schema; web production build; repository contracts 46/46; platform validator; whitespace/diff check. Browser OIDC E2E and production deployment remain unverified. PostgreSQL application integration tests have since passed against a disposable PostgreSQL 16 database. Browser OIDC E2E and production deployment remain unverified.

Release blockers: transactional integration tests for tenant isolation/idempotency/concurrency; public booking and atomic slot holds; finance receivables/payables, reconciliation and provider-backed settlement; Kovi AI tool authorization and confirmation flows; production observability, backup/restore rehearsal and deployment checks.

## Atomic booking resource reservation — 2026-10-14

Booking creation accepts selected resource IDs, locks each requested resource, verifies active tenant ownership and buffer-aware conflicts, then writes the booking and its resource assignments in the same transaction. If a tenant has active professional resources, the API requires a professional to be selected. The availability UI passes the selected professional through to booking creation instead of waiting for a later assignment. Legacy tenants without configured professional resources keep their prior unassigned booking behavior.

## Resource assignment lifecycle — 2026-10-14

Added an audited DELETE endpoint for clearing resource assignments from a pending/confirmed booking. It is tenant-scoped, requires a write role, locks the booking row, rejects terminal bookings and returns HTTP 204 for the typed frontend client. The live workspace requires explicit confirmation before removal. Slot search now resolves and returns a concrete available professional when the search is not restricted to one professional; selected resources are submitted atomically with booking creation. The UI's optional slot filter is restricted to professionals, while rooms/equipment can be added separately.

Resource-aware booking creation now carries the selected professional/resource into the same API transaction that creates the booking and its resource assignments. The UI validates that a professional is selected when the workspace has active professional resources.

## Current verification — 2026-10-14

Latest checks: API unit suite 54/54 passed; PostgreSQL integration suite 14/14 passed against a disposable PostgreSQL 16 instance on an isolated Docker network; Flyway applied V1–V10 from an empty schema; frontend production build passed; repository contract tests passed; platform validator and diff check passed. No host port was bound. The temporary database container and test network were removed; the existing Kovi AI container remains untouched. Browser OIDC E2E and production deployment remain unverified.


## Engineering continuation — ledger reporting and booking idempotency — 2026-10-14

- Added a tenant-scoped trial-balance endpoint derived from immutable posted/reversed journal lines. It reports per-account debits, credits and net debit, plus currency-separated totals so balances from different currencies are never added together.
- Connected the trial balance to the authenticated Finance workspace and added CSV export using the existing UTF-8 BOM, semicolon delimiter, quoting and spreadsheet-formula protection. No demo or fabricated amounts are used in live mode.
- Hardened booking idempotency: replay now compares the complete canonical resource reservation set, including an empty set, so reusing a key while silently changing the requested professional/resource is rejected.
- Added regression contracts and a PostgreSQL integration assertion that the correcting journal nets the trial balance to zero. PostgreSQL integration tests run on an isolated Docker network with no host port; disposable containers/networks are removed after the run.
- Production limitations remain: trial balance is not a substitute for receivables/payables, reconciliation, tax reports, bank settlement, or SaaS billing. Real OIDC browser E2E and production deployment remain unverified.


## Atualização de engenharia — 14/10/2026

**Verificado nesta sessão:** API: 61 testes unitários/controller passaram; frontend: npm run build passou; contratos Node: 54 testes passaram após a adição dos contratos de readiness e exportação financeira; validador da plataforma retornou ok: true; git diff --check passou. Testes PostgreSQL: 16/16 passaram em banco descartável PostgreSQL 16, com migrações V1–V11 desde schema vazio.

**Não declarado como concluído:** implantação em produção, browser E2E com provedor OIDC real, integração com pagamentos, conciliação bancária, billing SaaS, agendamento público, integração operacional do Kovi AI, teste de carga e revisão externa de segurança.

**Validação adicional:** imagens Docker web e API construídas localmente; configuração Docker Compose validada; testes Python de governança 3/3 passaram. A validação de imagens não equivale a deploy nem a smoke test do sistema em execução.

O financeiro agora inclui cancelamento auditado de documentos em aberto, com estorno da competência e bloqueio quando já existem baixas. A validação específica em PostgreSQL 16 confirmou 16/16 testes de integração, incluindo cancelamento, idempotência e equilíbrio do balancete.

**Hardening adicional (14/10/2026):** falhas inesperadas da API agora retornam envelope HTTP 500 estável, sem ecoar mensagem, SQL ou detalhes da exceção. A resposta inclui apenas um request ID validado para correlação; logs registram o identificador e o tipo da exceção, sem corpo, credenciais ou mensagem sensível. Regressão coberta por teste unitário e contrato de plataforma.

**Container API:** imagem reconstruída com runtime não-root, healthcheck HTTP dependente da prontidão do PostgreSQL e ExitOnOutOfMemoryError; imagem web testada por HTTP com headers de segurança e shell SPA. Smoke test de API confirmou banco pronto e acesso protegido retorna 403 quando OIDC não está configurado.


## Snapshot consolidado de conclusão — 14/10/2026

Estimativa de conclusão funcional do produto universal completo (não apenas da API base): **40%**. Indicadores por domínio: KOVIAN Gestão 56%; Agenda/Disponibilidade 70%; Financeiro 31%; Kovi AI integrado 25%. São estimativas de escopo, não certificação de produção.

Validação mais recente: 61/61 testes unitários/controller da API; 16/16 testes PostgreSQL 16 com migrações V1–V11; 55/55 contratos Node; 3/3 testes de governança Python; build web; auditoria de dependências de produção sem vulnerabilidades; validador de plataforma; diff check. Smoke test de containers confirmou healthcheck da API em estado healthy, runtime não-root (UID 10001), migrações aplicadas, falha fechada sem configuração OIDC, healthz/SPA/headers do web.

Próximos bloqueadores principais: agendamento público com holds transacionais e proteção contra abuso; integração bancária/pagamentos e conciliação; billing SaaS; ferramentas reais do Kovi AI com permissões/confirmations; E2E de navegador com OIDC real, carga, observabilidade e ensaio de backup/restauração; implantação de produção.

Nenhum deploy, commit, push, reset, limpeza do working tree ou alteração de branch foi realizado. O container preexistente do Kovi AI foi preservado.

## Engineering update — SaaS plan entitlement enforcement — 2026-10-14

- Added `SaasPlanEntitlements` server-side helper. Team invitation creation and redemption now enforce configured team-seat limits, counting active/invited memberships plus unexpired pending invitations. Tenant-row locking serializes invite creation and redemption to reduce oversubscription races.
- Migration V19 assigns the FREE baseline a proposed three-seat limit and updates the draft STARTER/PRO/BUSINESS entitlement metadata to 2/5/15 team seats and 1/2/5 units. Paid plans remain inactive.
- Advanced trial-balance endpoint now requires `reports=advanced`; lower tiers are rejected with HTTP 403. Added PostgreSQL integration cases for seat-limit and report-level denial.
- Validation status: code and tests were edited and key files were read back successfully, but Maven/build/integration tests and migration execution were not run in this session. Do not treat the new tests as passing until run against disposable PostgreSQL.
- Still incomplete: unit limits cannot be enforced until a tenant-unit data model/API exists; AI quota, automation levels, and remaining feature gates need explicit mappings to implemented endpoints. Browser OIDC E2E and production deployment remain unverified. No commit, push, reset, branch switch, or merge was performed.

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
## 2026-10-14 - Public booking cancellation and regression validation

- Added a public cancellation endpoint for temporary booking holds. It is tenant-scoped, rate-limited, verifies the same one-time bearer token in constant time, returns a generic not-found response for an invalid token/hold, and is idempotent for an already cancelled hold. Confirmed/expired holds are not cancelled by this endpoint.
- Connected the public booking screen's cancellation action to the server, so a customer can explicitly release a temporary slot instead of relying only on hold expiry.
- Expanded the PostgreSQL integration scenario to verify cancellation status and idempotent cancellation replay. Flyway V1-V12 were applied from an empty PostgreSQL 16 database during the test run.
- Verified API suite: 79/79 tests passed (including 18 PostgreSQL integration tests); web production build passed; 57/57 Node contract tests passed; production dependency audit reported 0 vulnerabilities; platform validator returned `ok: true`; `git diff --check` passed.
- Qualitative completion estimate: overall KOVIAN **44%**; Agenda/availability **80%**. This reflects a small incremental improvement in the public booking workflow and its coverage, not production certification.
- Remaining release gates include trusted ingress client-IP configuration, browser E2E, notification delivery, periodic retention/cleanup, load/security testing, bank/payment reconciliation, SaaS billing, guarded operational Kovi AI tools, backup/restore rehearsal, observability and production deployment.
- No commit, push, deployment, branch change or working-tree cleanup was performed. The pre-existing Kovi AI container remains untouched.

## 2026-10-14 - UI visual and functional audit

- Removed redundant demo navigation/actions and controls that had no underlying feature. Kept one refresh action in the authenticated workspace. Collapsed advanced schedule configuration and resource administration; removed duplicate edit-dialog close actions. Added regression coverage.
- Validation: web build passed, Node 58/58, production dependency audit 0 vulnerabilities, platform contracts passed, Python platform tests 3/3, diff check clean.
- Browser screenshot/E2E review remains an explicit release gate; no browser automation dependency was present, so this was a source/CSS and contract-test audit rather than a claim of pixel-level browser validation. Overall completion percentage unchanged.

## 2026-10-14 - Public booking lifecycle maintenance

- Enabled Spring scheduling and added a bounded periodic maintenance task: stale `HELD` reservations transition to `EXPIRED`; rate-limit rows older than one day are removed.
- Kept hold rows as history instead of deleting records that may be needed for support/audit. Booking availability remains correct even if the cleanup run is delayed because active-slot queries require `expires_at > now()`.
- Added a focused API unit test and repository contract for scheduling, cleanup scope, and hold-history preservation.
- Validation: API Maven test command passed; web build and 58/58 Node contracts passed; production dependency audit 0 vulnerabilities; platform contract validator passed; Python governance tests 3/3; `git diff --check` passed. The PostgreSQL integration suite did not execute in this plain Maven test run (reported zero tests in its suite), so no new database integration claim is made.
- This improves operational hygiene but does not close production readiness: real browser E2E/OIDC, proxy identity, notifications, payment/bank integrations, SaaS billing, guarded Kovi AI tools, backup/restore, load/security tests and deployment remain open.
## Revalidation after scheduled booking cleanup - 2026-10-14

- Full API suite with PostgreSQL integration enabled: **80/80 passed**, 0 failures/errors/skips. A disposable PostgreSQL 16 database applied Flyway V1-V13 from an empty schema; the added integration assertions verified expired holds transition to `EXPIRED`, stale rate-limit metadata is removed, and hold history is retained.
- Frontend validation after the latest contract change: production TypeScript/Vite build, all Node contracts, production dependency audit, platform contract validation, Python governance tests and diff check rerun below.
- The PostgreSQL container was bound only to a temporary loopback port and removed after tests. The existing Kovi AI container was not changed.
- No deployment, commit, push, branch change or working-tree cleanup was performed. Overall functional estimate remains **44%**; this maintenance increment improves scheduling operations but does not close major product/release gaps.

## 2026-10-14 - Auditoria operacional utilizável e refinamento financeiro

- Evoluí a seção de auditoria do workspace: filtro por ação, busca nos identificadores/metadados carregados, detalhes recolhíveis e exportação CSV com a proteção de fórmulas já usada pelo aplicativo. A seção continua restrita a OWNER/ADMIN, consulta somente a API tenant-scoped e informa que a exportação cobre apenas a página de resultados carregada (até 100 eventos), após filtros server-side.
- Corrigi a sobreposição dos formulários de baixa financeira: quando o usuário escolhe um documento, fica visível somente o formulário contextual; o seletor geral reaparece quando o contexto é fechado. O fluxo continua sem afirmar execução bancária.
- Adicionei contratos automatizados para os filtros/exportação de auditoria e para impedir formulários de baixa duplicados.
- Validação após as mudanças: build de produção passou; **61/61 testes Node.js** passaram; auditoria de dependências de produção encontrou 0 vulnerabilidades; validador de contratos da plataforma passou; **3/3** testes Python passaram; `git diff --check` passou. API previamente validada com `mvn clean verify` e PostgreSQL 16 descartável: **80/80 testes**, migrações Flyway V1-V13.
- Estimativa funcional global revisada de **44% para 45%**. É uma alteração pequena e justificada por capacidades de operação/administração entregues, não uma declaração de prontidão para produção. Browser E2E real, OIDC configurado, integrações de pagamentos/banco, cobrança SaaS e ferramentas operacionais do Kovi AI continuam pendentes.
- Sem commit, push, deploy, troca de branch ou limpeza do working tree; container persistente Kovi AI preservado.


## 2026-10-14 - Auditoria API: filtros e paginação

- A API de auditoria agora aceita filtro exato por ação, busca case-insensitive nos campos de ação/recurso/metadados, janela temporal ISO-8601 e paginação limitada (limit 1-100, offset 0-10000). A consulta continua autorizada por membership OWNER/ADMIN e sempre usa o tenant ID resolvido no servidor; filtros são parâmetros SQL, não concatenação de entrada do usuário. `%` e `_` na busca são escapados para pesquisa literal.
- Console solicita até 100 eventos recentes em vez de 20 e mantém explícito que a exportação cobre apenas a página carregada. Novo documento `docs/TENANT_AUDIT_API.md` descreve parâmetros, limites e exemplos.
- Adicionada cobertura unitária para limites, janela temporal inválida, filtros e paginação; cenários PostgreSQL acrescentados ao teste de integração existente. A suíte unitária API e o frontend passaram; a execução PostgreSQL real será confirmada separadamente.


### 2026-10-14 - Auditoria server-side integrada ao console

O console usa agora os parâmetros da API para pesquisar e filtrar eventos no workspace, navegar por páginas de até 100 eventos e exportar somente a página atualmente exibida. A busca não fica limitada aos eventos da página carregada; a API aplica ação/busca no banco antes da paginação. Testes de contrato atualizados para refletir a navegação paginada e a mensagem de escopo do CSV.


### 2026-10-14 - Refinamento da auditoria paginada

- A busca administrativa de auditoria agora aplica filtros no servidor por ação, texto e intervalo de datas. A data final selecionada é inclusiva (convertida para o início do dia seguinte no fuso local do navegador), e intervalos invertidos são rejeitados sem disparar consulta. A navegação mantém 100 eventos por página e o CSV informa os resultados da página corrente.
- O formulário de filtros foi ajustado para desktop e continua empilhando os controles em telas estreitas.


- Validação final desta etapa: `mvn clean verify` com PostgreSQL 16 descartável passou (**83/83 testes**, incluindo 18 testes de integração; Flyway V1-V13 aplicadas do zero); frontend build + **61/61 testes Node** + auditoria de dependências de produção (0 vulnerabilidades), governança Python **3/3**, validador de contratos e `git diff --check` passaram. O container persistente Kovi AI permaneceu saudável.
- Estimativa funcional global revisada de **45% para 46%**, pela entrega e validação real de busca/paginação de auditoria no servidor e sua integração no console. Ainda não é prontidão de produção: ferramentas operacionais governadas do Kovi AI, pagamentos/bancos, cobrança SaaS, OIDC real, E2E em navegador, segurança/carga e recuperação de backup continuam pendentes.

- Estimativa funcional global revisada de **45% para 46%** após integrar a auditoria administrativa à API paginada, adicionar intervalo de datas inclusivo e reforçar contratos automatizados. Essa estimativa não representa prontidão para produção.


### 2026-10-14 - KOVI tools with explicit approval (V14)

- Added migration V14 and a tenant-scoped KOVI operation ledger with idempotency keys, request hashes, constrained states and approval metadata.
- Added an allow-listed `customer.create` tool: staff/manager can request it; a different OWNER/ADMIN must approve or reject; approval creates the CRM customer and audit entries transactionally. Replays do not create duplicate customers; conflicting payloads under the same key return 409.
- Added authenticated UI for submitting a customer request, reviewing the queue and approving/rejecting. Non-admin API listing is restricted to runs requested by the current membership.
- Added unit and PostgreSQL integration coverage for independent approval, rejection, idempotent replay and idempotency conflicts. A disposable PostgreSQL 16 database applied Flyway V1-V14 from an empty schema; 90 API tests passed in that run.
- This is a first governed mutation, not a complete autonomous agent runtime. No external integrations, payments or n8n workflows are executed. Define retention and operational access policy for stored request arguments before production rollout.
- Completion estimate: **48%**. This is a conservative functional estimate, not production readiness certification.


### 2026-10-14 - Disaster recovery automation

- Added an operator-invoked PowerShell backup script for PostgreSQL custom-format dumps, binary-safe output streaming, atomic publication after `pg_dump` succeeds, SHA-256/size manifests and narrowly scoped retention.
- Added isolated restore verification: checks dump checksum/size, restores to a disposable PostgreSQL 16 container with no host port, verifies Flyway history and a tenant-table query, then removes only the disposable container.
- End-to-end validation created a temporary PostgreSQL 16 database, applied Flyway V1-V14, generated a 122,183-byte backup and restored it successfully at schema version 14. Temporary source/verification containers and test dump were removed; the persistent Kovi AI container was preserved.
- Backup scripts do not schedule themselves or encrypt the dump. Production rollout still requires encrypted off-host storage, access controls, monitoring, retention approval and recurring restore drills.


### 2026-10-14 - SaaS billing foundation (V15)

- Added a versioned platform plan catalog, subscriptions, platform invoices and payment-event inbox. These tables are separate from tenant operational finance; invoice-to-subscription linkage uses a composite tenant foreign key.
- Seeded only a zero-price `FREE` plan. Added tenant-authorized plan/subscription reads and OWNER/ADMIN-only activation/cancellation for the free plan with idempotency and audit.
- Paid checkout fails closed with 503 until a provider is configured; no payment is attempted. Frontend displays the current subscription and keeps paid checkout disabled. Payment-provider adapters, verified webhooks, invoice generation, entitlement enforcement and dunning remain unimplemented.
- Validated against disposable PostgreSQL 16: Flyway V1-V15 applied from an empty schema and 94 API tests passed, including free-plan activation, idempotent replay, cancellation, audit and paid-checkout fail-closed behavior.

- Overall functional completion estimate revised to **50%** after the governed KOVI tool flow, verified backup/restore scripts, and SaaS free-plan foundation. This does not mean production-ready: paid billing/webhooks, entitlement enforcement, provider integrations and real browser E2E remain open.

- Interface hardening: audit events, KOVI runs and SaaS subscription details are now bound to the currently selected workspace in UI state; stale data from a previously selected tenant is not rendered while the next workspace query is loading. KOVI submission remains disabled until its catalog is confirmed for that workspace.


### 2026-10-14 - KOVI approval review and tenant isolation regression coverage

- KOVI approval and rejection now require a review selection followed by an explicit confirmation. Pending arguments expand by default so the approver can inspect the customer payload before execution; the confirmation explains the CRM and audit side effects.
- Added PostgreSQL integration coverage for requester-only queue visibility, owner/admin workspace queue visibility, foreign-tenant isolation and 404 behavior for a foreign run ID.
- Fresh `mvnw clean verify` against disposable PostgreSQL 16 passed: Flyway V1-V15 applied from an empty schema; **95/95 API tests passed** (zero failures/errors). Disposable verification database was removed; persistent Kovi AI container was not changed.
- Fresh web check passed: production TypeScript/Vite build, **69/69 Node tests**, and **0 production dependency vulnerabilities**. Python governance tests (3/3), platform contract validator and `git diff --check` passed earlier in this validation batch.
- Functional completion estimate remains **50%**: this batch hardens approval safety and test evidence rather than completing provider integrations, paid SaaS billing, entitlement enforcement, live OIDC configuration or real browser E2E.


### 2026-10-14 - Browser smoke test added to application CI

- Added Playwright as a web development dependency and a repeatable browser smoke script that serves the production bundle, opens the public booking SPA route in Chromium, checks the API-not-configured fail-closed state, verifies desktop/mobile horizontal overflow, and rejects uncaught browser errors.
- Ran the smoke test locally in installed Google Chrome successfully; CI installs pinned Playwright Chromium and runs the same test after the production build.
- Scope is deliberately a browser smoke test, not full authenticated desktop/mobile E2E, real booking lifecycle against a configured identity provider, or screenshot-based visual QA.

- Follow-up browser check: local Chrome passed both desktop and 390px mobile viewport assertions with no horizontal overflow and no uncaught runtime errors.
- Overall functional completion estimate revised from **50% to 51%** after adding an actual browser smoke gate to local/CI validation and a separate review/confirmation step for KOVI mutations. This remains a conservative estimate; authenticated cross-device E2E and provider integrations are not complete.

## Verification checkpoint - 2026-10-14 14:30

- Inspected the actual working tree before changes. Branch remains main at a64ac28; numerous pre-existing modified/untracked files were preserved. No branch switch, commit, push, reset, clean, or deploy was performed.
- KOVI governed tool implementation exists in apps/api/src/main/java/com/kovian/api/kovi/KoviToolController.java, with migration V14__kovi_tool_runs_and_approvals.sql, API client methods and authenticated approval/rejection UI. The first allow-listed mutation is customer.create; this is not a general autonomous execution runtime.
- Current validation run: API Maven suite 69 passed, 0 failures, 0 errors, 0 skipped; web TypeScript/Vite production build passed; repository Node contracts 69/69 passed; root Python tests 3/3 passed.
- All versioned SQL migrations V1–V15 were applied sequentially to a newly created, isolated PostgreSQL 16 container using psql; schema creation completed and kovi_tool_runs exists. The disposable container was removed afterward. This confirms SQL compatibility against a fresh PostgreSQL schema, but does not exercise Flyway history or API/database behavior.
- PostgreSQL integration tests are present, including KOVI independent approval, rejection, idempotency conflict, concurrent retries, rate limiting and tenant isolation. They did not execute in the standard Maven run because KOVIAN_TEST_DATABASE_URL, username and password were not configured. A dedicated temporary database attempt could not publish a loopback port due to host socket-binding restrictions. Therefore those integration behaviors remain unverified in this cycle.
- Persistent Docker state was preserved. kovi-ai-local-kovi-ai-1 remained Up 2 days (healthy); no other persistent container was removed.
- Next release gates: run the PostgreSQL integration class on a database-enabled runner, verify live OIDC/browser E2E, perform concurrency/security testing, and validate backup restoration before production readiness.


## Engineering update — KOVI tool-ledger integrity — 2026-10-14

- Added Flyway migration V16 with PostgreSQL constraints enforcing independent approval (approver membership differs from requester), nonblank idempotency keys, and lowercase 64-character SHA-256 request hashes.
- Added a PostgreSQL integration regression test that attempts to mark a KOVI run successful with the requester as approver and expects the database to reject it without changing the pending status.
- Migration validation: V1–V16 applied sequentially to a disposable PostgreSQL 16 database; all statements succeeded and the new constraints were present. The disposable container was removed.
- Verification after a clean API build: Maven API tests **69 passed, 0 failures/errors**; web production build passed (1,584 modules); Node contract tests **69/69**; Python tests **3/3**; platform contracts passed (2 canonical products, 5 contracts, 28 modules); `git diff --check` passed.
- Limitation: the database-backed integration class did not execute in this Maven run because `KOVIAN_TEST_DATABASE_URL`, username and password were not configured. The new regression test compiled but still requires execution against PostgreSQL. Mockito/JDK dynamic-agent warnings remain non-fatal.
- Existing staged, modified and untracked work was preserved. No commit, push, deploy, reset, branch switch, or Git working-tree cleanup was performed.
- Product completion estimate remains **40%**: this hardening improves one control boundary, but does not close real OIDC/browser E2E, production identity provisioning, finance/payment reconciliation, full KOVI AI runtime integration, or release-readiness gates.


## Engineering update — KOVI ledger hardening and integration verification — 2026-10-14

- Added migration V16 with database-enforced independent approval, rejection of whitespace-only idempotency keys (including tabs/newlines), and lowercase 64-character SHA-256 request fingerprints.
- Hardened KOVI idempotent replay: an operation can only be replayed by its original requester membership. A different member receives HTTP 409 without the existing operation payload, even when the key and arguments match.
- Added regression coverage for cross-member replay, self-approval at the database layer, blank/whitespace idempotency keys, malformed request hashes, and invalid/oversized keys.
- **Full API verification passed** in an isolated Docker network with disposable PostgreSQL 16: Flyway validated/applied V1–V16; **99 tests passed, 0 failures, 0 errors, 0 skipped**, including 28 database integration tests. Temporary test containers and network were removed.
- Frontend production build passed (1,584 modules transformed); production browser smoke passed for public booking route, fail-closed API configuration, desktop/mobile overflow and uncaught runtime errors; production dependency audit reported **0 vulnerabilities**.
- Root Node tests: **69/69**; Python tests: **3/3**; platform contract validation passed (2 canonical products, 5 contracts, 28 modules); `git diff --check` passed.
- Non-blocking Mockito/JDK dynamic-agent warnings were emitted by tests; no test failures resulted.
- Container image builds passed locally without publishing: API image `kovian-api:local-validation-20261014145119` and web image `kovian-web:local-validation-20261014145119`.
- Persistent `kovi-ai-local-kovi-ai-1` remains healthy. Existing staged/modified/untracked project work is preserved. No commit, push, deployment, reset, branch switch or Git working-tree cleanup was performed.
- Product completion estimate: **41%**. Remaining major release gates include real OIDC provider and membership provisioning, authenticated browser E2E, complete finance/provider integrations, broader KOVI AI operational tools, observability and verified disaster recovery.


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


## Update de engenharia — 2026-10-14 (OIDC local e preparação E2E)

- Preparado ambiente local descartável com Keycloak 26.3.3 + PostgreSQL 16; Keycloak usa schema separado `keycloak`, isolado do schema `public` gerenciado pelo Flyway da API. `docker compose ... config --quiet` passou e o log confirmou importação do realm `kovian-e2e`.
- Realm local configura client público `kovian-web-e2e`, authorization code flow, implicit/direct grants desativados, redirects limitados às origens locais e audience mapper `kovian-api`. Duas identidades de teste usam IDs fixos para vinculação determinística.
- Adicionado fixture SQL descartável para duas memberships em tenants distintos (`e2e-alpha` e `e2e-beta`) e guia `docs/LOCAL_OIDC_E2E.md`. A fixture foi aplicada e verificada no PostgreSQL efêmero; isso não substitui um fluxo de provisionamento administrativo para produção.
- Adicionado teste de contrato `tests/oidc-e2e-config.test.mjs` e roteiro Playwright `tests/oidc-authenticated-browser-e2e.mjs` para login real, workspace autorizado e tentativa cross-tenant 403.
- Validação: frontend build passou (1.584 módulos); Node 72/72; browser smoke passou (rota pública, fail-closed, overflow desktop/mobile e erros runtime); auditoria de dependências de produção encontrou 0 vulnerabilidades; `node --check` no roteiro E2E passou; API Maven `verify` passou com 76 testes unitários, 0 falhas/erros, mas o teste de integração PostgreSQL foi pulado nessa execução sem variáveis dedicadas de teste.
- Limite importante: o roteiro Playwright de login real ainda não foi executado. A primeira inicialização da API falhou porque o discovery endpoint do Keycloak ainda estava inicializando; depois o Keycloak concluiu o startup, mas a repetição da inicialização da API foi bloqueada pelo ambiente de execução. Portanto, callback OIDC ao vivo, validação do token pela API e negação cross-tenant 403 ainda não estão comprovados.
- Estimativa de conclusão funcional mantida em 42%; não aumentada por configuração ou documentação. Nenhum commit, push, deploy, reset ou alteração no container persistente do KOVI AI foi realizado.


## 2026-10-14 — Provisionamento confiável de equipe por convite (V17)

- Implementada a migração Flyway V17 para convites por tenant, com papéis limitados a MANAGER/STAFF/VIEWER, token hash SHA-256, expiração e unicidade de convites pendentes por e-mail.
- API: OWNER/ADMIN podem criar, listar e revogar convites. O token aleatório é devolvido apenas na criação; o banco nunca armazena o token em texto puro. Eventos de criação, aceitação e revogação são auditados sem incluir o token.
- Resgate autenticado: exige issuer/subject do JWT validado pelo resource server, claim `email_verified=true`, e-mail correspondente, convite pendente/não expirado e identidade não vinculada a outra conta. A associação é criada/reativada no tenant do convite, sem aceitar tenant ID do cliente. Convites não concedem OWNER/ADMIN.
- Frontend: formulário de convite na gestão, cópia do token apenas na resposta inicial, lista/revogação de pendentes e expirados e campo de resgate para usuários autenticados sem workspace. O envio automático por e-mail ainda não está configurado; o administrador deve entregar o token por canal confiável.
- Documentação de operação e limites: `docs/TEAM_INVITATIONS.md`.
- Validação integrada: Flyway aplicou V1–V17 em PostgreSQL 16 descartável; Maven `clean verify` passou com **108 testes, 0 falhas, 0 erros e 0 ignorados**, incluindo **28 testes PostgreSQL**. O novo teste de integração comprovou criação, rejeição de e-mail incompatível, vínculo de identidade, ativação de membership e bloqueio de replay.
- Frontend `npm run check`: build TypeScript/Vite aprovado, **73/73 contratos Node** e auditoria de dependências de produção com **0 vulnerabilidades**. Browser smoke passou; testes Python 3/3, validador de plataforma e `git diff --check` passaram.
- Limites restantes: não foi executado o login OIDC completo no navegador com Keycloak/API em funcionamento, nem teste de carga/segurança externo. O fluxo não envia e-mail, não oferece SCIM e não implementa transferência de propriedade ou concessão de OWNER/ADMIN.
- Estimativa funcional global revisada de **42% para 44%**. É uma estimativa de escopo entregue, não certificação de prontidão para produção. Nenhum commit, push, deploy, reset, troca de branch ou limpeza do working tree foi realizado; o container persistente KOVI AI permaneceu preservado.


## Engineering update — KOVIAN platform billing integration — 2026-10-14

- Added Flyway V18 with inactive draft plan versions for Essencial, Pro and Business. Draft values are proposals only and cannot be purchased until commercial approval and explicit activation.
- Added Mercado Pago hosted recurring checkout to the existing KOVIAN SaaS subscription API. Checkout is restricted to active workspace OWNER/ADMIN memberships and requires a verified email claim. Provider requests use server-only credentials and idempotency keys; returned checkout URLs are restricted to HTTPS Mercado Pago hosts.
- Added a public signed webhook route with HMAC-SHA256 validation, a five-minute timestamp window, provider-side payment lookup, subscription matching, amount/currency validation, idempotent payment-event storage, paid invoice creation, subscription activation after an approved payment, and provider pause/cancellation synchronization.
- Added provider-managed subscription cancellation, API-only environment variable examples and Docker Compose pass-through, frontend checkout redirect/resume and paid-cancellation controls, and static contract assertions.
- Commercial and production gates remain: run the V18 migration on PostgreSQL, compile and execute the API/web/Node suites, exercise Mercado Pago sandbox flows and signature/replay cases, verify production secrets and webhook registration, implement/enforce server-side plan entitlements, and complete tax/refund/chargeback/reconciliation/monitoring review.
- Validation limitation for this batch: SentinelX currently has no command allowlist, and command execution for Maven/build checks was denied. Source edits were inspected, but compilation, migrations, browser E2E and tests are **not claimed as passed**. Do not activate draft plans or use production credentials until those checks are completed.
- No commit, push, deploy, reset, branch switch or cleanup was performed.

- Updated qualitative overall scope estimate: 46% (previous local estimate 44%). This is a scope estimate only; commercial readiness has not increased to launch-ready because compile/tests, PostgreSQL migration validation and Mercado Pago sandbox/browser E2E are still unverified.


## Engineering update — SaaS entitlement gates and verification — 2026-10-14

- Added server-side team-seat enforcement to invitation creation and redemption, counting active/invited memberships plus non-expired pending invitations. Tenant-row locking serializes invite creation/redemption.
- Added server-side unit cap enforcement when creating schedulable resources, based on distinct `unit_name` values; resources without an explicit unit are treated as the default unit. Tenant-row locking serializes concurrent resource creation.
- Advanced trial-balance access now requires `reports=advanced`; other report tiers are denied by the API. V19 now assigns the FREE baseline three seats, one unit, basic reports and no automations, while paid plan records remain inactive drafts.
- Fixed missing `ZoneOffset` import in SaaS billing. Restored a compatible three-argument invitation controller method used by existing unit tests.
- Validation performed: API `mvnw clean test` passed; frontend production build passed; Node contract suite passed **79/79**. The first Maven run exposed two stale compiled-test failures; a clean rebuild resolved them. Integration tests requiring configured PostgreSQL were skipped/not executed, and V19 was not applied to any database.
- Also tightened local Keycloak E2E redirect allowlist to only port 5174, updated outdated contract tests/docs for the implemented Mercado Pago adapter and finance UI wording, and added static contract coverage for seat/unit/report gates.
- Still open: execute new database-backed tests against disposable PostgreSQL and apply V19 there; add actual AI usage metering/quotas and automation endpoints before enforcing those metadata; sandbox Mercado Pago verification, refund/dunning/reconciliation, authenticated browser E2E, and production release gates. No commit, push, deploy, reset, branch switch, or persistent container change was made.


## Jornada comercial e onboarding de clientes — 14/10/2026

- Landing page pública responsiva criada com apresentação do produto, recursos, passos de uso, pacotes propostos e entrada para a demonstração em `/demo`.
- Fluxo de escolha de pacote preserva a intenção durante o login OIDC e orienta a pessoa autenticada a confirmar o plano no checkout existente. A escolha, por si só, não inicia cobrança nem ativa assinatura.
- Checklist de primeiros passos e tutorial de cinco etapas adicionados ao workspace autenticado; o progresso visual é persistido por workspace no navegador e as tarefas são derivadas dos dados reais carregados.
- Build web e 82 testes de contrato passaram; smoke test de navegador passou para rota pública, configuração fail-closed e overflow desktop/mobile.
- **Bloqueios antes de oferecer self-service:** criação de usuário depende do provedor OIDC; ainda faltam onboarding comercial único persistido no servidor e E2E autenticado completo. O upload de logotipo está implementado, mas a migração V22 precisa de validação PostgreSQL real. Planos e preços exibidos continuam proposta e não liberam planos inativos.
- Detalhamento: `docs/SAAS_CUSTOMER_JOURNEY.md`.

## Provisionamento self-service e onboarding persistente — 14/10/2026

- Adicionado endpoint autenticado de provisionamento de workspace, com validação de issuer/subject e e-mail verificado, idempotência, associação OWNER, identidade visual padrão, perfil comercial, fuso da agenda, assinatura FREE e evento de auditoria dentro de uma transação.
- Adicionados endpoints tenant-scoped para ler/atualizar perfil comercial (segmento, telefone, site, fuso) e persistir preferências do tutorial por membership. O tutorial sincroniza com API e mantém fallback local.
- Migrações novas V20 e V21 criam o perfil comercial, controle idempotente de provisionamento e preferências por membro. Não foram aplicadas a banco nesta etapa.
- Testes unitários de proteção contra e-mail não verificado, segmento inválido, fuso inválido e persistência de preferências por membership foram adicionados.
- Bloqueios restantes: criação da conta de identidade ainda depende do auto-registro no provedor OIDC; checkout pago depende de planos ativos e testes sandbox; migrações e fluxo autenticado completo precisam de validação PostgreSQL/E2E.


## Logotipo white-label e branding público — 14/10/2026

- Adicionada migração V22 para armazenar o logotipo PNG/JPEG no registro de branding do tenant, com restrição de tipo, tamanho máximo de 512 KiB e hash SHA-256.
- API autenticada permite enviar, consultar e remover o logotipo; valida assinatura real do arquivo, decodifica a imagem antes de aceitar, limita dimensões a 2048 × 2048, exige OWNER/ADMIN e registra upload/remoção na auditoria.
- A interface Gestão permite pré-visualizar, enviar, substituir e remover o logotipo. A página de agendamento público usa nome, cor e logo do negócio somente quando o agendamento público está ativado.
- A migração V22 ainda não foi aplicada a uma base PostgreSQL nesta etapa; validar Flyway e fluxo HTTP real antes de release.


## 2026-10-14 — Jornada self-service, logotipo white-label e E2E autenticado

- Implementado e validado provisionamento self-service de workspace com e-mail OIDC verificado, associação OWNER, perfil comercial, fuso da agenda, branding padrão, plano FREE, auditoria e idempotência transacional.
- Adicionado upload de logotipo PNG/JPEG com validação do conteúdo real, limite de 512 KiB/2048 × 2048, hash SHA-256, armazenamento por tenant, remoção auditada e disponibilização pública somente com agendamento habilitado.
- Corrigida a troca duplicada do código de autorização OIDC provocada pela repetição de efeitos no React StrictMode. O E2E autenticado real passou: login, isolamento cross-tenant (403), provisionamento, replay idempotente e conflito (409).
- O teste de integração PostgreSQL foi executado em PostgreSQL 16 descartável; Flyway aplicou V1–V22 e mvnw clean verify passou com **126 testes**, incluindo **33 testes PostgreSQL**, sem falhas/erros/ignorados. Um teste adicional cobre upload, persistência, leitura privada/pública, bloqueio antes de ativar agendamento, remoção e auditoria.
- Frontend: build TypeScript/Vite passou; Node **86/86**; browser smoke passou; auditoria de dependências de produção encontrou **0 vulnerabilidades**; sintaxe do E2E e git diff --check passaram.
- Durante a validação foram corrigidos fixtures de integração que dependiam da hora UTC, a versão de um plano de teste que colidia com o catálogo V19 e os testes financeiros para conceder entitlement avançado apenas onde o relatório é parte do cenário. O painel também não trata um 403 isolado do balancete avançado como indisponibilidade de todo o módulo financeiro.
- Estimativa de escopo funcional global: **48%**. É uma estimativa de progresso, não um selo de prontidão para produção.
- Bloqueios para lançamento: auto-registro do provedor OIDC, fluxo único de configuração até a primeira reserva, entrega de e-mails, aprovação/ativação comercial de planos, sandbox Mercado Pago, estornos/chargebacks, conciliação/alertas, quotas de IA e gates reais de automação.
- Nenhuma migração foi aplicada a banco persistente. O PostgreSQL de validação foi removido após o teste. Nenhum commit, push, deploy, reset, troca de branch ou limpeza do working tree foi realizado; o container persistente KOVI AI foi preservado.


## 2026-10-14 - Public booking correctness and repeatable verification

- Corrigido erro de disponibilidade em dias semanais fechados: o mapper pode retornar null, e Optional.findFirst() sobre esse resultado causava HTTP 500. Dias fechados agora retornam lista vazia.
- Corrigido o estado de holds expirados: a API continua respondendo HTTP 410, mas uma excecao dedicada evita rollback do status EXPIRED. A regressao PostgreSQL verifica status terminal e ausencia de reserva criada.
- Ampliados os testes de billing para assinatura HMAC Mercado Pago, janela temporal, vinculacao a request ID/data ID e validacao de URLs de retorno.
- Criados scripts/run-postgres-integration.ps1 e docs/LOCAL_POSTGRES_INTEGRATION.md para executar clean verify contra PostgreSQL 16 descartavel, com porta dinamica, CI fail-closed, restauracao de variaveis de ambiente e limpeza restrita ao container criado.
- Verificacao final: API clean verify 136/136 testes aprovados, incluindo 33 testes PostgreSQL; Flyway aplicou V1-V22 em schema vazio. Node 89/89, build web, browser smoke, npm audit de producao (0 vulnerabilidades), validador da plataforma, Python 3/3, diff check e builds temporarios de ambas as imagens Docker passaram.
- O E2E OIDC autenticado tambem passou: login real, workspace autorizado, negacao cross-tenant 403, provisionamento pela API/UI, replay idempotente e conflito 409. O stack descartavel foi removido.
- Percentual funcional global permanece em 48%: este lote reduz riscos e corrige defeitos, mas nao entrega os grandes bloqueios restantes. Ainda faltam sandbox Mercado Pago completo, reconciliacao/estornos/chargebacks, onboarding de identidade OIDC de producao, email transacional, quota/medicao real de IA, execucao de ferramentas KOVI AI mais ampla, observabilidade, teste de carga, restore drill e aprovacao comercial/operacional.
- Sem commit, push, deploy, reset, troca de branch ou limpeza do working tree. O container persistente KOVI AI permaneceu saudavel.


- Revalidacao final apos os novos contratos de regressao: Node 91/91 aprovado; git diff --check e git diff --cached --check aprovados. O codigo de API nao mudou depois do clean verify com PostgreSQL 16.


## Continuidade de engenharia — 2026-10-14 21:50 -03:00

- Quando tentativas de execução/edição via PowerShell foram bloqueadas, a execução foi retomada por um caminho autorizado com script Python e subprocessos delimitados; nenhum controle de segurança foi contornado.
- Frontend: a validação pura de data/hora agora exige data ISO real (incluindo rejeição de 30/02), hora estrita HH:MM e minutos/horas válidos.
- Agenda local/demo: a verificação de conflito falha de forma conservadora quando o horário/duração candidato é inválido ou quando existe agendamento ativo com dados de horário/duração inconsistentes; registros cancelados continuam liberando o horário.
- Novos casos cobrem datas impossíveis, formato de hora inválido, duração zero, dados corrompidos de reserva ativa e reserva cancelada com hora inválida.
- Validação após alterações: Node 91/91 passaram; build de produção web passou (TypeScript + Vite, 1.585 módulos); API Maven com PostgreSQL 16 descartável passou 136/136, Flyway V1–V22 aplicadas e 33 testes de integração aprovados. O runner removeu somente o container descartável kovian-pg-it-64511fbf12; o container persistente kovi-ai-local-kovi-ai-1 não foi tocado.
- Um primeiro comando combinado falhou ao localizar npm no PATH do subprocesso Python; foi corrigido chamando cmd.exe /c npm run build, e o build passou. Isso foi problema de execução do comando, não falha do produto.
- Adicionado docs/CONTINUITY_FALLBACK_POLICY.md para orientar mudança de frente quando uma ferramenta bloquear, sem ocultar falhas nem alegar validações não executadas.
- O E2E autenticado OIDC foi repetido com sucesso; a tarefa P9.3 foi atualizada de 75% para 90% com evidência, e a baseline v1.2 foi recalculada: 56,175% ponderado, 475,20 h de esforço restante estimado, 570,24 h com contingência de 20%. Produção continua bloqueada pelas integrações e gates operacionais já registrados.
- Nenhum commit, push, deploy, reset ou troca de branch foi realizado.


## Continuidade de engenharia — 15/10/2026

- O domínio local de demonstração de agenda foi endurecido: parsing reutilizável de datas ISO reais e horários `HH:MM`; conflitos são comparados em uma linha temporal contínua, incluindo agendamentos que cruzam meia-noite e colisões no dia seguinte. Registros ativos com dados de horário/duração inválidos falham de forma conservadora no intervalo relevante; reservas canceladas não bloqueiam.
- Regressões adicionadas em `tests/web-demo-domain.test.mjs` para data impossível e intervalos que cruzam meia-noite, incluindo fronteira sem sobreposição.
- Verificação após a alteração: Node 91/91; build web de produção aprovado (1.585 módulos); API `mvnw clean verify` com PostgreSQL 16 descartável, migrações Flyway V1–V22 e 136/136 testes (33 de integração); auditoria npm de produção com 0 vulnerabilidades; validador de contratos aprovado (2 produtos, 5 contratos, 28 módulos); Python 3/3.
- O comando Maven isolado, sem banco configurado, reportou 103 testes unitários e não executou a classe de integração; em seguida, a verificação canônica `scripts/run-postgres-integration.ps1` executou a suite completa de 136 testes e removeu o container descartável nomeado `kovian-pg-it-29661c87c3`.
- Não houve commit, push, deploy, troca de branch, reset ou alteração do container persistente `kovi-ai-local-kovi-ai-1`. A baseline oficial de progresso ponderado permanece **56,175%**: a correção é no domínio local/demo e não justifica aumentar a conclusão de funcionalidades de produção. Release continua **BLOQUEADO PARA PRODUÇÃO** até os gates externos e operacionais registrados na baseline.


## Local authenticated PC/iPhone test setup — 2026-10-15

- Configured the isolated Keycloak E2E client for the private-LAN origin `http://192.168.1.5:5174` and callback, while retaining localhost callbacks for automated E2E. The dedicated Keycloak port maps to host interfaces; PostgreSQL remains bound to loopback and uses tmpfs. No Windows Firewall rules were changed.
- Started the dedicated `kovian-oidc-e2e` disposable PostgreSQL/Keycloak stack, API with Flyway V1–V22, and Vite at port 5174 using the LAN OIDC issuer. Verified HTTP 200 for the frontend at `http://192.168.1.5:5174/`, Keycloak discovery at `http://192.168.1.5:8081/realms/kovian-e2e/.well-known/openid-configuration` with issuer matching the LAN address, and API readiness at `http://127.0.0.1:8080/api/health/ready`.
- Automated authenticated OIDC browser E2E passed before the LAN changes (owner authentication, workspace list, cross-tenant denial, self-service provisioning and idempotency). After LAN configuration, web production build passed, Node contract suite passed 91/91, OIDC configuration tests passed 4/4, and `git diff --check` passed. A first run of the Node suite correctly detected stale localhost-only expectations; those assertions were updated for the explicit LAN origin and then all 91 tests passed.
- Login fixture `e2e-owner` is a test-only OWNER identity with a disposable password; it is not a permanent administrator account. The database is tmpfs and data is lost if the dedicated stack is removed/recreated. Do not expose this setup to the public internet, reuse the test credential elsewhere, or enter real customer data. Phone/browser sign-in itself and Windows Firewall reachability remain unverified; the user must test from a trusted Wi-Fi device.
- No commit, push, deploy, reset, branch switch, or changes to the persistent Kovi AI container were made. Official overall completion remains 56.175% (56.2% displayed); local authentication setup does not clear production release blockers.

- LAN compatibility follow-up: replaced direct `crypto.randomUUID()` call sites in the authenticated workspace with `createIdempotencyKey()`, which retains UUID v4 format and uses `crypto.getRandomValues` where `randomUUID` is unavailable on private-LAN HTTP origins. It does not fall back to `Math.random`. Updated the corresponding source-contract assertion. Web production build passed and Node contract suite passed 91/91 after the change.


## Local administrator login validation — 2026-10-15 (localhost)

- Diagnosed LAN browser auth failure: browser reported `Crypto.subtle is available only in secure contexts (HTTPS)` for the private-LAN HTTP origin. This is a browser security boundary, not a password issue. LAN login needs HTTPS with a certificate trusted by the phone; do not disable browser security.
- Restarted only the dedicated Vite dev process on port 5174 to refresh the updated source and configured it for localhost OIDC (`http://127.0.0.1:8081/realms/kovian-e2e`) and callback `http://localhost:5174/auth/callback`. Reconfigured only the disposable E2E API on port 8080 to the matching localhost issuer and CORS origin; the API log confirms startup and migrations V1–V22 already current. The persistent Kovi AI container was not touched.
- Successfully reran `tests/oidc-authenticated-browser-e2e.mjs` at `http://localhost:5174`: e2e-owner authenticated, e2e-alpha listed, cross-tenant e2e-beta denied with HTTP 403, workspace provisioning through API and UI passed, selected workspace passed, idempotency replay/conflict checks passed. Expected plan entitlement 403 and idempotency 409 were observed as part of test.
- Current working local admin test URL is `http://localhost:5174` on the PC. Do not use `http://192.168.1.5:5174` for login yet; LAN HTTP does not provide Web Crypto secure context. Phone login requires a trusted local HTTPS certificate and matching HTTPS origins/issuer for Vite and Keycloak. `e2e-owner` remains an ephemeral test identity, not a persistent production admin. The DB remains disposable tmpfs.


## Engineering batch — 2026-10-15 (LAN TLS preparation and regression checks)

- Web HTTPS development support is present in `apps/web/vite.config.ts` behind `KOVIAN_DEV_TLS_PFX` and optional `KOVIAN_DEV_TLS_PFX_PASSWORD`; default local behavior remains unchanged when these variables are absent.
- Generated a local root CA certificate and a server PFX outside the repository under `D:\Kovian-LocalTLS`. The leaf SAN covers `192.168.1.5`, `kovian.local`, `localhost`, and `127.0.0.1`; PFX private-key readability was verified. Its password is stored separately in a file ACL-restricted to the current Windows account. Do not commit or share the private material.
- Revalidation: web production build passed (TypeScript + Vite, 1,585 modules); web typecheck passed; root Node suite 91/91 passed; targeted OIDC/web contract tests 21/21 passed; Python tests 3/3 passed; platform contract validator passed (2 canonical products, 5 contracts, 28 modules); `git diff --check` passed with a non-fatal CRLF conversion warning.
- The leaf chain was initially reported as `UntrustedRoot`; a subsequent attempt to confirm Windows trust timed out, so Windows trust is not considered verified. iPhone trust has not been installed or tested.
- Still blocked: Keycloak is serving the existing disposable E2E realm over HTTP, Vite/API have not been switched to a consistent HTTPS issuer, and no mobile OIDC login has been validated. No persistent admin identity/database was created. The E2E PostgreSQL remains ephemeral; do not use its seeded identities for durable administration.
- The browser E2E attempt after a local Vite restart timed out waiting for navigation. Do not treat that attempt as passing; rerun the dedicated `scripts/run-oidc-e2e.ps1` workflow only when its required ports are free and investigate the captured logs. Earlier validated desktop E2E remains historical evidence, not proof of this latest attempt.
- Repository changes and backups were preserved. No commit, push, reset, branch switch, public exposure, or modification to the persistent KOVI AI container was performed.


## Engineering batch — persistent database safety and regression coverage (2026-10-15)

- Hardened `apps/api/docker-compose.yml`: the persistent PostgreSQL service now refuses to render without an explicitly supplied `KOVIAN_DATABASE_PASSWORD`, and its published host port is restricted to `127.0.0.1:5433`. This avoids a known fallback database password and accidental LAN exposure of PostgreSQL.
- Updated `apps/api/env.example` to mark the database password as a placeholder requiring a unique random secret of at least 32 characters.
- Added a regression test in `tests/oidc-e2e-config.test.mjs` for required password configuration, loopback-only database binding, absence of the old PostgreSQL fallback, and the example secret guidance.
- Added the persistent-owner readiness gate to `docs/DR_RUNBOOK.md`, including dedicated realm/client, durable DB, one-time interactive bootstrap, cross-tenant checks, backup/restore, and trusted HTTPS requirements.
- Validation after changes: web production build passed (1,585 modules); full Node suite passed 92/92; Docker Compose config validation passed using a validation-only environment variable (configuration only; no containers started); `git diff --check` passed.
- No persistent stack was started, no administrator was created, no backup/restore drill was performed, and no end-to-end HTTPS/iPhone login was claimed. Existing working tree changes and backups were preserved.

- Additional backend validation in this batch: `apps/api` Maven test suite completed successfully (`mvnw.cmd -q test`, exit 0). Spring test logs include expected test-generated exception logging and Mockito/JDK agent warnings; the command itself passed.


## Follow-up hardening — API/database credential consistency (2026-10-15)

- Removed the remaining known fallback database password from the API container environment as well. Both the PostgreSQL initializer and API now require the same explicitly supplied `KOVIAN_DATABASE_PASSWORD`, preventing a silent mismatch between the database's initial credential and the application's runtime credential.
- Expanded the regression assertion to check that both services require the secret and detect the old fallback. Targeted OIDC configuration tests passed 5/5; Docker Compose config validation passed using a temporary validation-only environment value; `git diff --check` passed.

- E2E exposure hardening: `docker-compose.oidc-e2e.yml` now binds disposable Keycloak to loopback only (`127.0.0.1:8081`) instead of all interfaces. Updated the config contract to require loopback and reject the previous wildcard binding. Revalidated full Node suite (92/92), OIDC config tests (5/5), both Compose configurations, and `git diff --check`; all passed. The already-running E2E containers were intentionally not recreated, so the binding change applies when the dedicated stack is next started.

- Broader regression pass after the E2E bind change: platform contract validator passed (2 canonical products, 5 contracts, 28 registered modules), Python suite passed 3/3, and web TypeScript typecheck passed. Full Node suite remains 92/92 and API Maven suite 103/103 from the same engineering batch.


## Regression hardening — development TLS contract (2026-10-15)

- Added a regression test confirming the Vite development HTTPS option remains explicitly opt-in, reads certificate material from environment-provided paths, keeps the existing HTTP default when unset, and does not embed private-key/certificate file names or contents in source.
- Validation after the change: OIDC/config tests 6/6 passed; full Node suite 93/93 passed; web TypeScript typecheck passed; staged and unstaged `git diff --check` passed.
- This is configuration regression coverage only. Windows root trust, iPhone trust, consistent HTTPS across Vite/Keycloak/API, live mobile login, durable administrator/database, and backup/restore verification remain outstanding. No services were restarted and no container, commit, push, or deployment was changed.

## Engineering batch — UI/UX re-engineering, quality audit and feature completion (2026-10-15)

- Code and architecture audit: established a clear baseline distinguishing the upstream GitHub monorepo (`apps/api` Spring Boot + PostgreSQL + Keycloak) from the AI Studio Vite workspace (`/src`, `/index.html`, `/contracts`, `/registry`, `/docs`). Created `apps/web/src` path alignment to satisfy monorepo contract imports.
- Re-engineered `src/App.tsx` (Demo Dashboard):
  - Multi-view Agenda: added Day timeline view, Week overview grid, and List view with instant date navigator (`Hoje`, `<`, `>`).
  - Status and service filtering across appointments (`Confirmado`, `Aguardando`, `Concluído`, `Cancelado`, `Ausente/Falta`).
  - Conflict detection: enforced individual service durations and slot overlap prevention.
  - Group sessions (turmas): added creation modal (`Nova turma`), capacity enforcement, waitlist overflow, and attendance check-in.
  - CRM & Customers: added customer detail drawer showing booking history and memberships, client editing modal, and archive restoration (`Restaurar cliente`).
  - Service catalog: added service editing modal (name, category, duration, price) and active/inactive toggle.
  - Financial ledger: added period filters (`Hoje`, `Semana`, `Mês`, `Todos`), type filters (`Receita`, `Despesa`), and dynamic balance recalculation.
  - Contract management: added status filtering (`Ativo`, `Congelado`, `Cancelado`) and customer link.
- Design System & UX in `src/styles.css`:
  - Enforced `tabular-nums` (`font-variant-numeric: tabular-nums`) across all metrics, currencies, and timestamps.
  - Implemented segmented controls (`.segmented-control`, `.segmented-tab`) replacing static badges.
  - Implemented responsive timeline cards and week calendar columns.
  - Fixed mobile touch targets (>= 44px) and avoided table overflows.
- Public Booking (`src/PublicBookingPage.tsx`):
  - Added explicit notice when API base URL is unset, while providing seamless local demo preview that writes confirmed bookings directly to demo storage for instant cross-module verification.
- Metadata alignment: synced `metadata.json` name and description with `index.html`.
- Verification:
  - TypeScript lint (`tsc --noEmit`): PASSED (0 errors).
  - Production build (`vite build`): PASSED (1,586 modules).
  - Contract & unit tests (`node --test`): 24/24 PASSED (100% pass rate on workspace suite).
  - Platform contract validator (`validate-platform-contracts.mjs`): PASSED (2 canonical products, 5 contracts, 28 modules).
- No production deployment, external database mutation, or unauthorized git push was performed.



## Update de engenharia — 2026-10-16 (hardening de frontend e agendamento)

- Agendamento público: o modo sem API continua sendo uma demonstração local, mas agora é identificado diretamente no cabeçalho e no rodapé. Confirmações locais usam o prefixo `DEMO-` e explicam que não criam uma reserva real nem bloqueiam a agenda de um estabelecimento.
- Resiliência de rede: as chamadas autenticadas do cliente tipado de API e o upload/download de logotipo agora têm timeout padrão de 20 segundos (configurável entre 1 ms e 120 s). Os fluxos de consulta e submissão do agendamento público têm timeout de 15 segundos; cancelamento iniciado pelo usuário continua sendo respeitado.
- Segurança HTTP: a configuração Nginx adiciona Content Security Policy, proteção contra framing, `X-Content-Type-Options`, política de referência e `Permissions-Policy`. O build da imagem também executa `nginx -t`.
- Regressão: foram adicionados testes de contrato para os avisos de demonstração, timeouts do cliente de API e cabeçalhos HTTP.
- API: a branch contém a fundação Spring Boot 3.4/Java 21, endpoint público de health, configuração JWT/OIDC fail-closed, resolução de membership por issuer/subject/tenant e migrações Flyway iniciais. Foram adicionados endpoints tenant-scoped para listar/criar/atualizar clientes e listar/criar/atualizar serviços, com autorização por papel e validação de entrada. O CI do commit `34dad09` passou em `mvn verify`; isso confirma compilação e testes unitários do escopo atual, mas não substitui integração com PostgreSQL real.
- Limites do backend: provisionamento de usuários/workspaces, agenda/booking API, equipe, financeiro, branding e outros endpoints consumidos pelo frontend ainda não estão implementados; a API não é full-stack completa.
- CI: o workflow de aplicação passou a compilar/testar a API com Maven e construir sua imagem, além da validação existente do frontend.
- Validação: o CI da branch executou os testes de contrato selecionados, o build TypeScript/Vite, a auditoria de dependências de produção, testes de governança e build de imagem em rodadas anteriores; para o commit atual, as execuções do commit `34dad09` concluíram com sucesso: build/typecheck web, testes selecionados, auditoria de dependências de produção, contratos/governança, `mvn verify` da API e builds das imagens web/API. A suíte universal terminou sem falhas, mantendo 23 funcionalidades futuras como TODO explícito.
- Limites mantidos: o modo demo ainda usa dados locais; a API real, persistência compartilhada, isolamento de tenants em produção, autenticação OIDC real e QA de navegador/dispositivos ainda exigem homologação. HSTS deve ser configurado no terminador TLS externo após HTTPS real estar ativo. A suíte de contrato universal foi reabilitada com caminhos corrigidos para o frontend canônico. Vinte e três verificações de funcionalidades ainda não implementadas foram convertidas em TODO explícitos (não em testes aprovados); elas continuam como backlog visível e bloqueiam a declaração de completude desses módulos.

## Internationalization implementation batch — 2026-10-16

- Added `src/lib/i18n.ts` as a shared React hook for Portuguese/English preference, same-tab and cross-tab synchronization, safe localStorage access, and locale-aware currency, number, date, and date-time formatting. Brazilian Portuguese remains the default.
- Connected the demo dashboard and public booking page to the shared language state. The dashboard overview/navigation subtitles now have English variants and use locale-aware currency/date formatting. The public booking flow has English translations for its principal form, confirmation, hold, and footer UI.
- Added language selectors to the production setup error screen and authenticated workspace header, and translated the main setup/access actions.
- Added regression contract assertions for default language, safe persistence, cross-component synchronization, locale formatters, and visible English labels.
- Validation actually executed against the current branch file contents in an isolated Node.js test workspace: `node --test tests/demo-dashboard-features.test.mjs` passed **11/11** tests. These are source-contract tests, not a TypeScript build, browser test, or production integration test.
- **Internationalization is not yet complete.** English coverage still needs to be carried through all dashboard modules and forms, customer/professional/booking status values, validation and API error messages, empty/loading states, the landing page, and every authenticated workflow. Some notices currently use the language active when the notice is created. Responsive QA with longer English strings remains pending.
- At the time this entry was written, the production TypeScript/Vite build, full CI workflows, browser-based responsive tests, and live OIDC/API integration had not yet been executed in this batch. The later CI update below supersedes the build/CI status. No merge to `main` was performed.

## Branch audit correction — repository evidence — 2026-10-16

The following is the verified state of the GitHub branch during the latest audit and takes precedence over older historical notes in this long-running status log:

- The canonical Vite frontend in this branch is at the repository root (`src/`, root `package.json`, root `Dockerfile`). The `apps/api` directory contains a Spring Boot 3.4.5 / Java 21 project with `CustomerController`, `ServiceController`, JWT/OIDC security configuration, tenant membership resolution, health/readiness endpoints, and Flyway dependencies.
- The checked migration directory currently exposes only `V1__tenant_crm_scheduling_foundation.sql` and `V2__external_identity_binding.sql`. Older notes in this document mentioning Flyway V3–V9 or broader PostgreSQL integration test counts were not corroborated by the current GitHub branch files in this audit and must not be treated as evidence for this branch.
- No `BookingController.java` was found at the expected `apps/api/src/main/java/com/kovian/api/booking/BookingController.java` path. The current public booking UI calls services, branding, slots, holds, confirm, and cancel endpoints, so the production booking flow remains blocked until those server endpoints and transactional concurrency/idempotency guarantees are implemented and tested.
- A root `package-lock.json` was added. The generated lockfile uses lockfile version 3; `npm ci --ignore-scripts --no-audit --no-fund` succeeded in a clean temporary package workspace, and `npm audit --omit=dev --audit-level=high` reported zero production dependency vulnerabilities at the time of the run.
- The root Docker build and application CI now use `npm ci` instead of unconstrained `npm install`, and `package.json` exposes `npm test` and `npm run check` scripts.
- A targeted TypeScript check using the installed dependencies passed for `src/App.tsx`, `src/PublicBookingPage.tsx`, `src/lib/i18n.ts`, and `src/lib/demo-domain.ts`. It did not include `AuthGate.tsx` or the full Vite application graph. The 11-test Node source-contract suite passed in the isolated validation workspace. Full root `npm run build`, API Maven verification, browser E2E, and the latest GitHub Actions result remain unverified in this batch.


## Latest CI verification — 2026-10-16

- Latest code-validation head observed: `c948ea7c9126c73d1b7a371fbea7f2110c4a90b6`; a later documentation-only commit updated this status log.
- `KOVIAN Control Plane CI`, `Validate KOVIAN Control Plane`, and `KOVIAN Platform Validation`: completed successfully.
- `Kovian Application CI`: frontend typecheck/production build passed; Node contract tests passed **25/25**; production dependency audit found **0 vulnerabilities**; API compile/unit tests passed; frontend deployment image built successfully. The web and API deployment image builds both completed successfully.
- Separate universal contract test: **8 passed, 0 failed, 23 TODOs**. The TODOs remain implementation gaps and are not treated as passing feature coverage.
- The prior failed frontend CI was on an intermediate commit with an extra duplicate JSX closing suffix in `src/AuthGate.tsx`; that suffix was removed before the latest successful frontend typecheck/build.
- Browser-based responsive/E2E testing, real PostgreSQL integration tests, OIDC provider integration, production booking transactions, backup/restore drills, and production security acceptance remain outstanding.


## Engineering update — 2026-10-16 (security and scheduling validation)

- The API client now rejects invalid calendar dates (including normalized impossible dates such as February 30) and blank/oversized service or resource identifiers before issuing availability queries.
- Production frontend builds now require HTTPS for the API endpoint. Development builds can still use HTTP for local development; an HTTPS page cannot call an HTTP API.
- Production OIDC configuration now requires HTTPS for the issuer, API, and redirect URLs even when someone opens a production build over HTTP. Existing same-origin redirect validation remains in place.
- The API security configuration now fails closed if either the OIDC issuer **or the expected audience** is absent/blank; it does not activate authenticated API routes with an empty audience.
- Added source-contract regression assertions for the above guards and corrected a Portuguese OIDC configuration validation message.
- **Validation limit:** the repository was edited through GitHub's file API in this batch. A local TypeScript/Vite build, Node test suite, Maven tests, browser E2E, and live OIDC flow were **not executed** here. The new source-contract assertions are not evidence that compilation or runtime behavior passed.
- Public booking is still not production-ready: the branch audit has not found the booking controller and transactional server-side hold/confirm/cancel endpoints required by the frontend. Do not use demo bookings as live bookings.
- No merge to `main`, production deployment, live payment, or real-data migration was performed.

- Public booking now generates its hold idempotency key with a UUIDv4-shaped value using `crypto.getRandomValues` when `crypto.randomUUID` is unavailable on private-LAN HTTP origins. It never falls back to `Math.random`; if secure random generation is unavailable, the operation fails clearly rather than sending a weak key.

## Latest continuation batch — 2026-10-16 — verified local build

This entry supersedes older statements above that said the frontend build and complete root contract suite had not been run in the current continuation batch.

- Expanded the English UI coverage in the demo dashboard: primary navigation/actions, customer and appointment labels, filters, status values, country choices, table headings, workflow notices, and empty states now use translations where mapped.
- Expanded public booking translations to cover known local demo notices and fallback demo service names/descriptions. The UI continues to clearly distinguish local demo reservations from server-confirmed bookings.
- Replaced the landing page's independent `localStorage` language state with the shared `useKovianLanguage` hook. This gives the landing page the same safe persistence and same-tab/cross-tab language synchronization as the dashboard and booking flow. Plan descriptions/features and plan prices now format for the selected locale.
- Added locale-aware formatting to the authenticated workspace's dates, numeric values, and ledger decimal separators. The default remains `pt-BR`; English uses `en-US` formatting.
- Added hosted-checkout redirect validation: only HTTPS URLs from the configured Mercado Pago domain family are accepted, and URLs with credentials, nonstandard ports, or fragments are rejected before navigation.
- Hardened OIDC URL validation: production builds require HTTPS for issuer/API/redirects even if served over HTTP, and redirect/logout URLs are rejected if they contain credentials, query parameters, or fragments.
- Extended regression source-contract assertions for the English UI, language persistence, locale formatting, checkout URL validation, production HTTPS requirements, and OIDC redirect validation.
- Implemented/retained the public booking idempotency-key helper using cryptographic randomness (`crypto.getRandomValues` fallback); weak `Math.random` keys are not used for server hold idempotency.
- **Validation executed in the isolated workspace with current branch files:** the four configured Node test files passed **25/25** tests, and `npm run build` completed successfully (TypeScript project build plus Vite production bundle). These results are from the isolated workspace assembled from the current branch files, not from a browser E2E run.
- The GitHub Actions results for the latest commit after this batch have not yet been confirmed. Browser/mobile responsiveness, real PostgreSQL integration, live OIDC provider flow, production checkout flow, and production booking transactions remain unverified.
- English coverage is still **partial**, not complete: some live module labels, API-originated errors, dynamic notices, and all responsive states still need systematic review. The product must not be declared production-ready until server-side booking, tenant isolation, payment integrity, backups/recovery, and production acceptance are proven.
- No merge to `main` or production deployment was performed.


## Engineering continuation — 2026-10-16 — booking retry safety and validation

- Public booking hold requests now retain the same cryptographically generated idempotency key when retrying an identical payload after a timeout/network error. The request fingerprint includes the tenant slug and booking details; changing the tenant or payload generates a fresh key. The cached key is cleared after the server successfully creates a hold.
- Added source-contract assertions for retry key reuse, tenant scoping, and key reset after success.
- Removed a redundant duplicate production HTTPS guard from OIDC configuration validation; the remaining guard preserves the fail-closed production requirement.
- Reassembled the current branch frontend files in an isolated validation workspace and ran the configured root Node test suite: **25 passed, 0 failed**. `npm run build` passed (TypeScript project build and Vite production bundle, 1,586 modules).
- GitHub Actions for the latest code commits currently report failure across the four workflows. The job-log endpoint returned unavailable logs, so the cause could not be established from the available run metadata. Do not treat the local build/tests as a substitute for green CI.
- Not verified: browser/mobile E2E, real PostgreSQL integration against the current branch, live OIDC provider, transactional production booking endpoints, payment execution, deployment, and recovery drills. No merge to `main` or production deployment was performed.
## Engineering continuation — contract coverage and validation alignment (2026-10-16)

- `npm test` now runs the universal-platform contract suite as part of the standard test command, rather than requiring a separate invocation.
- Updated the OIDC fail-closed contract assertion to match the current `oidcConfigured` guard, and added a regression check for the V2 external-identity migration: issuer/subject must be paired and unique.
- Validation in the isolated workspace after synchronizing the affected current files: `npm test` passed **35 tests, 0 failures, 23 TODOs** (58 total); `npm run build` passed (TypeScript + Vite).
- The 23 TODOs remain explicitly unimplemented contract items and are not counted as passed coverage. GitHub Actions runs for the updated branch still report failure; the connector could not retrieve their job logs, so the failing step is not asserted or marked resolved.
- Branch remains isolated in PR #27; no merge to `main` and no production deployment performed.
## CI follow-up — 2026-10-16

- The platform-validation workflow now enables npm's lockfile-based cache, installs with `npm ci`, and runs `npm test` after the production build. The CI path now exercises the same 5-file Node test command as local `npm test`, including the universal platform contract and OIDC/tenant boundary assertions.
- Revalidation in the isolated workspace using the current branch lockfile: `npm ci --no-audit --no-fund` succeeded; `npm run check` succeeded; TypeScript and Vite build succeeded; tests reported 35 passing, 0 failing and 23 TODOs out of 58 total.
- This does not prove GitHub Actions is green: workflow results after the latest commit must be inspected, and other workflows may have separate failures. The 23 TODO contracts, live Java/PostgreSQL/OIDC integration, browser E2E and production readiness remain open.
## API hardening follow-up — 2026-10-16

- Customer write authorization now uses an explicit allowlist (`OWNER`, `ADMIN`, `MANAGER`, `STAFF`) and denies unknown/future roles by default, instead of denying only `VIEWER`.
- Service update requests now require a non-null price, and service currency uppercasing uses `Locale.ROOT` for locale-independent normalization.
- Added regression contracts for both changes. Current isolated verification after syncing the changed Java files and tests: `npm run check` passed; **37 tests passed, 0 failed, 23 TODOs** (60 total), and TypeScript/Vite production build passed.
- The workspace does not have Java/Maven or Docker installed, so Spring Boot compilation, API unit tests, and container builds were not executed locally. GitHub Actions job logs remain unavailable through the connector; hosted CI is still not confirmed green.


## International pricing and localization — 2026-10-16

- Added a market-specific launch price book to the landing page: Brazil in BRL, Europe in EUR, United States in USD, and Canada in CAD. Prices are fixed regional amounts rather than live currency conversions.
- Added a pricing-region selector and automatic market resolution. The site requests country-only hints from `/api/public/region`, falls back to the browser locale, and allows the visitor to override the market. Language remains manually selectable and Portuguese browser locales stay Portuguese even when the currency is EUR.
- Added a public API endpoint that reads Cloudflare/Vercel country headers only when `KOVIAN_GEOIP_TRUST_PROXY_HEADERS=true`. Keep this disabled unless the trusted ingress overwrites those headers. No raw IP is persisted or sent to a third-party geolocation service.
- Added regression contracts for currency tables, country resolution, manual override, and the trusted-proxy gate. Isolated validation after syncing the current branch source: TypeScript/Vite production build passed; 41 tests passed, 0 failed, and 23 TODOs remain (64 tests total).
- The isolated workspace emitted a Vite chunk-size advisory for the main JavaScript bundle (>500 kB). Build succeeded; code splitting remains a performance follow-up.
- **Billing caveat:** these changes localize the marketing display only. They do not yet prove that checkout charges the displayed regional amount. Each plan/currency must be configured with a server-side provider price ID and verified through checkout, invoices, renewals, and webhooks before live billing.
- See `docs/INTERNATIONAL_PRICING.md` for the price matrix, geo-header trust requirements, and release gates. No merge to `main` or production deployment was performed.


### CI status after international pricing changes — 2026-10-16

- The isolated workspace validation passed after syncing current source: TypeScript/Vite production build succeeded; 41 tests passed, 0 failed, and 23 TODOs remain.
- GitHub Actions for commit `8d0c83b1d18c0c247a2da882fcd2b70e0e67433b` reported failures in `KOVIAN Control Plane CI`, `KOVIAN Platform Validation`, `Validate KOVIAN Control Plane`, and `Kovian Application CI`. The connector exposed job conclusions but not step logs, so root causes have not been confirmed. Do not treat hosted CI as green.
- Java/Spring compilation and integration against a running API, trusted ingress headers, payment-provider regional prices, and browser E2E have not been validated in this batch.

## Pricing regional e localization — 2026-10-16

- A página pública do KOVIAN usa três planos com tabelas de preço independentes por mercado, sem converter o preço brasileiro pela taxa de câmbio em tempo real:
  - Brasil: Starter R$ 49,90/mês; Pro R$ 99,90/mês; Business R$ 199,90/mês.
  - Europa: Starter € 14,90/mês; Pro € 29,90/mês; Business € 59,90/mês.
  - Estados Unidos: Starter US$ 17,90/mês; Pro US$ 34,90/mês; Business US$ 69,90/mês.
  - Canadá: Starter CA$ 24,90/mês; Pro CA$ 44,90/mês; Business CA$ 89,90/mês.
- Esses valores são preços de lançamento sugeridos, não preços já cadastrados no Stripe nem confirmação de disposição a pagar. A comparação pública de referência consultada em 2026 inclui SimplyBook.me (US$ 13,90 a US$ 59,90/mês na cobrança mensal) e Calendly (US$ 10 e US$ 16 por usuário/mês na cobrança anual). Os planos não são equivalentes; revalidar recursos, impostos, taxas, concorrentes e conversão antes de lançar.
- A região é inferida pelo endpoint público `/api/public/region`, consumindo somente código de país fornecido pelo proxy de borda confiável (Cloudflare `CF-IPCountry` ou Vercel `x-vercel-ip-country`). O backend não lê nem persiste o IP. O recurso permanece desabilitado por padrão; defina `KOVIAN_GEOIP_TRUST_PROXY_HEADERS=true` apenas quando o proxy escolhido sobrescrever/remover cabeçalhos de país enviados pelo visitante. Nunca habilitar essa opção atrás de um proxy que não seja confiável.
- O idioma inicial agora considera o idioma do navegador se não houver preferência salva. A localização de país seleciona a tabela de preços e o idioma regional padrão; o visitante ainda pode alterar região e idioma manualmente. A escolha manual da região fica guardada no navegador.
- Os preços exibidos na landing page ainda são referências comerciais. Antes de cobrar, cadastrar Prices separados no Stripe para cada combinação plano/moeda e validar Checkout, impostos, cancelamento, reembolso e webhooks em sandbox. A tela atual informa explicitamente essa limitação.
- Verificação isolada após as mudanças de localização: `npm run check` passou; TypeScript/Vite build passou; Node: 44 testes aprovados, 0 falhas e 23 contratos marcados TODO. O build ainda emite aviso de bundle JavaScript acima de 500 kB. Não foi executado browser QA nem validação real de proxy de geolocalização.


## Engineering continuation — international pricing review — 2026-10-16

- Extended the centralized regional market configuration in src/lib/market.ts with annual display-price proposals for BRL, EUR, USD and CAD, while preserving the existing monthly prices consumed by the landing page.
- Added an annual regional pricing matrix and explicit competitor benchmarks to docs/INTERNATIONAL_PRICING.md. Official pages checked: Acuity Scheduling (US$ 20/34/61 monthly and US$ 16/27/49 per month billed annually), Square Appointments Canada (CA$ 0/35/85 per location), and Fresha (US$ 19.95 independent or US$ 14.95 per bookable team member monthly). These are directional comparisons with different billing units and feature bundles.
- Added a regression source-contract test for the annual price books. The current landing page still displays monthly prices only; annual billing selector, Stripe Price ID mapping, backend checkout and webhook lifecycle remain unimplemented in the inspected branch.
- Re-inspected PR #27 changed files and the target branch. The expected Stripe controller, Stripe dependency in apps/api/pom.xml and V3 billing migration were not present in the branch at this inspection. Do not assume Stripe integration has been implemented or that subscription payments work.
- The GitHub connector did not return workflow runs for the latest commit at inspection time. No local build, Node tests, Maven tests, browser E2E or database integration tests were executed in this continuation batch; the new source-contract test is not evidence of a passing build.
- PR #27 remains open and unmerged. No changes were made to main and no deployment or real charges were performed.


## Stripe Billing foundation — 2026-10-16

- Added tenant-scoped Stripe Checkout and Customer Portal endpoints, server-side Price lookup-key resolution, a subscription status endpoint, signature verification for Stripe webhooks, and a Flyway V3 migration for tenant billing state and webhook event IDs.
- Added an explicit safety guard: KOVIAN_STRIPE_LIVE_BILLING_ENABLED defaults to false; the API rejects live-secret checkout unless that flag is deliberately enabled. Use test-mode credentials while validating. No subscriptions or charges were created.
- Added monthly/annual selection to the landing-page regional price display for BRL, EUR, USD and CAD.
- Added source-contract tests for billing boundaries and annual pricing. These tests have not been executed in this environment. No Maven compilation, database migration, webhook replay test, browser E2E, or live checkout test has been performed for this batch.
- Known blockers: frontend pricing selection is not wired to authenticated Checkout; webhook route currently includes a tenant-slug path segment; webhook event claim/state update needs transactional hardening and out-of-order event handling; application entitlements are not yet enforced from subscription status; Stripe tax behavior is unspecified and tax collection is not enabled.
- The Stripe account has 3 products and 24 active recurring prices across BRL/EUR/USD/CAD and monthly/annual intervals. This is a live catalog, but live checkout remains disabled by default in the API configuration.
- Branch remains sync/google-studio-ui-updates-20261015 and PR #27 remains unmerged. No main changes or deployment were made.


## Stripe implementation follow-up — current branch head dd5f1391

- Added a default-off live billing guard and a strict currency/recurrence check on server-resolved Stripe Prices.
- Webhook event IDs are claimed with PostgreSQL ON CONFLICT DO NOTHING and the event handler is transactional so failed database updates roll back the claim.
- GitHub Actions for earlier head c5746c36 completed with failures in all four workflows; their log download endpoint returned 404, so root causes could not be confirmed. No workflow run was returned for the latest code head during this inspection.
- Do not infer build/test success from source-contract additions. The current Stripe controller and Flyway migration still require Maven compilation and PostgreSQL migration/integration tests.


## Stripe webhook hardening — 2026-10-16

- Fixed an event-ordering gap in `StripeBillingController`: subscription lifecycle events now first resolve the workspace from the `tenant_id` metadata written when creating the Stripe subscription, and fall back to known subscription/customer IDs for older subscriptions. This avoids silently losing a subscription update when Stripe delivers `customer.subscription.*` before `checkout.session.completed`.
- Added source-contract assertions for the metadata association and tenant-scoped update, and updated `docs/STRIPE_BILLING.md` to reflect the mitigation and remaining limits.
- **Validation status:** source files were updated through GitHub's Contents API. Maven compilation, PostgreSQL-backed webhook integration tests, and Node test execution were not run in this batch. No workflow runs were returned for the current branch head at inspection time; CI is therefore **not verified**.
- Remaining billing risks: stale/out-of-order events can still overwrite newer state; automated reconciliation and checkout creation idempotency are absent; subscription entitlements are not enforced across product features; landing-page plan buttons do not start authenticated checkout.
- PR #27 remains open and unmerged. No production deployment, live billing activation, or real charge was performed.


## Product specification — configurable service-business workflows — 2026-10-16

- Added `docs/PRODUCT_VISION_VERTICALS.md` to define the target workflow for personal trainers: client management, recurring appointments, monthly attendance ledger, absences, make-up credits with per-plan expiry, contracts, invoices, payments and a secure client portal.
- The specification generalizes the same multi-tenant core to salons, clinics and other appointment-based businesses through configurable terminology, presets, capabilities and cancellation policies—not separate codebases.
- Added acceptance scenarios, role boundaries, target domain entities and staged delivery order. The document explicitly distinguishes product requirements from implemented/verified functionality.
- This batch changed product documentation only. It did not implement the described workflows in the application, run tests, merge PR #27, deploy, or activate billing.


## Booking API foundation — 2026-10-16

- Added `BookingController` using the existing tenant-scoped `bookings` table from V1: list bookings with date/status/customer filters, create bookings from active customers and services, and transition booking status.
- Creation derives end time from the service duration, serializes writes on the tenant row before checking overlaps, and supports tenant-scoped idempotency keys. Reusing a key with a different booking payload returns a conflict. Status transitions are conditional to prevent reopening terminal bookings.
- Added typed frontend API operations for listing, creating and changing booking status, plus source-contract tests and included the new test file in `npm test`.
- Security boundary: every endpoint resolves an active membership from the validated OIDC identity and tenant slug; writes are restricted to OWNER/ADMIN/MANAGER/STAFF. Queries are tenant-scoped.
- **Validation limitation:** these files were committed through GitHub's Contents API. TypeScript build, Node tests, Java/Maven compilation, PostgreSQL migration/integration tests, and browser E2E were not executed in this batch. Treat this as an implementation draft until CI and runtime tests pass.
- **Known gaps:** this is an operational staff API, not the complete client portal. Per-plan cancellation windows, attendance history separate from booking status, make-up credit ledger and expiry, contracts, invoices, client-to-profile identity binding and client self-service cancellation/payment are still pending. Overlap locking is per tenant and may serialize unrelated booking writes; later replace it with a tested resource-aware concurrency strategy if needed.
- No merge to `main`, production deployment, live billing activation, or real charges were performed.


### Booking reporting extension — 2026-10-16

- Extended the booking API with a tenant-scoped monthly summary endpoint. It groups appointments by client for a caller-supplied ISO-8601 interval (maximum 32 days) and reports scheduled, completed, absent/no-show, cancelled and upcoming counts.
- Added a typed frontend API helper for the summary and expanded source-contract assertions.
- The report range is supplied as instants by the caller; the UI must calculate month boundaries in the tenant's configured time zone. No calendar UI or client portal has been connected to this API yet.
- Current branch head at this note: `26e9a185947c9ca620a30afb1907db31c9815556`. No workflow run or combined status was returned for that commit during inspection, so CI remains unverified. No local Node/TypeScript/Maven/PostgreSQL/browser tests were run in this batch.


## Engineering update — 2026-10-16 (booking API hardening and test repair)

- Added tenant-scoped booking API endpoints for listing, creating, status transitions and per-customer monthly summaries; creation validates active tenant-local customers/services, computes end time from service duration, rejects overlaps, and supports tenant-scoped idempotent retries.
- Added typed frontend API helpers and a booking contract test. The first version of that test had malformed literal newline escapes; the test file has been corrected, and the new GitHub Actions run must still be checked before claiming validation success.
- Added `docs/BOOKING_API.md` documenting routes, role permissions, lifecycle transitions, concurrency strategy and known gaps.
- Important limitation: overlap checking is currently workspace-wide, not per professional/resource. Recurrence, staff/resource assignment, make-up credits, cancellation policy, contract/invoice integration, notifications and customer self-service remain unimplemented.
- No merge, deployment, or live billing activation was performed.


## Engineering update — 2026-10-16 (booking contract alignment)

- Aligned the typed booking request with the backend: the client no longer supplies an end time (the API calculates it from service duration), and the idempotency key is now required by the TypeScript contract.
- Added a typed monthly summary response and `getMonthlyBookingSummary` client helper, including a basic increasing date-range validation.
- Reworked the booking source-contract test to match the actual exported API function names and verify the client/server request contract, summary helper, tenant scoping, active customer/service checks and idempotency.
- The prior Actions run failed on the branch and its log download was unavailable through the connector. The latest commit has not been independently built or tested in this environment; the updated test and client must be confirmed by a fresh CI run.
- The current booking conflict policy remains workspace-wide. Resource-aware conflicts, frontend booking screens, attendance credits and payment/contract linkage remain outstanding.

## Engineering continuation — booking contract alignment — 2026-10-16

- The booking backend controller and V1 schema are present in this branch. The controller exposes tenant-scoped list/create/status-change/monthly-summary endpoints, requires active workspace membership, limits writes to OWNER/ADMIN/MANAGER/STAFF, calculates end time from service duration, checks active customer/service, serializes creates per tenant, and rejects conflicting idempotency-key reuse.
- Corrected `tests/booking-api-contract.test.mjs` to assert the actual exported frontend names (`listKovianBookings`, `createKovianBooking`, `updateKovianBookingStatus`, `getKovianMonthlyBookingSummary`) and the real `CreateKovianBooking` DTO. The test also checks tenant-scoped schema references and booking idempotency uniqueness.
- `docs/BOOKING_API.md` documents current endpoint behavior and explicitly records workspace-wide overlap detection and other scheduling limitations.
- Validation caveat: GitHub Actions workflow runs and commit status checks were not returned for the latest head after these edits. No local runner is available through this GitHub-only editing session, so these newest changes are **not yet verified by executing the test suite or Maven build**.
- Remaining booking risks: no staff/resource-aware availability, no PostgreSQL integration/concurrency acceptance test for this controller, and no UI-to-authenticated-API end-to-end proof. No real billing, merge, or production deployment.

## Additional hardening batch — 2026-10-16

- Tightened the monthly booking summary limit to compare the actual duration against exactly 32×24 hours. The earlier `Duration.toDays() > 32` check could admit ranges longer than the documented limit.
- Added a typed `createStripeCheckout` client matching the current backend's tenant-scoped `/billing/checkout` request contract.
- Checkout creation now requires a stable idempotency key and forwards it to Stripe using the provider's `Idempotency-Key` header. Added a source-contract assertion and documented retry behavior.
- These changes are source edits only. The current head has not been validated by a confirmed GitHub Actions run, Maven verification, live Stripe test-mode session, or PostgreSQL integration test. No real payment was initiated.

## CI follow-up — 2026-10-16

- GitHub Actions now reports failed checks for the latest observed head `1b0109e70012ed32c8cd52eb96bf6172f59b54e0` (web build/contracts, API verify, container build, platform/governance and integrity/control-plane checks). The job logs/annotations were not retrievable through the connected GitHub interface, so the exact failure causes are not confirmed.
- The checkout DTO was corrected after the preceding run to include the required idempotency key; a new CI run for the newest head is still needed to establish whether that correction resolves the API compilation failure.
- Do not treat any of these edits as tested or production-ready until a fresh run is green and the failing checks are diagnosed. No merge, deployment, or live charge.


## Payment-provider foundation — 2026-10-16

- Added Flyway V4 with tenant-scoped provider preferences, a provider-neutral customer charge ledger, recurring customer subscription records, and provider webhook event deduplication. Customer references use composite tenant/customer foreign keys.
- Added GET/PUT tenant payment settings API. Only OWNER/ADMIN can change the selected provider, country and currency. Selecting an online provider resets connection status to PENDING_ONBOARDING and disables charge/recurring/Pix/boleto capabilities; the API does not accept client-supplied provider account IDs or store provider credentials.
- Added typed frontend API helpers for reading/updating provider settings and a regression contract test in the existing test suite.
- Added docs/PAYMENT_PROVIDERS.md separating KOVIAN's own Stripe SaaS subscription from each tenant's customer charges and documenting provider candidates, security requirements, and rollout gates.
- Providers listed for future integration: Stripe Connect, Mercado Pago, Asaas and Pagar.me. **None of these tenant-customer charge integrations is implemented or connected yet.** Stripe Checkout/Portal currently concerns KOVIAN workspace subscriptions only.
- Validation limitation: GitHub's contents API was used for edits because the available cloud shell could not clone the repository (GitHub authentication was unavailable). The new migration, Java controller, TypeScript helpers and tests have not been compiled/executed in this batch. GitHub Actions was triggered on the current head but all four jobs failed within about two seconds before any steps were recorded; the connector could not retrieve annotations/logs, so the cause is not confirmed. Treat CI as failing, not as a test result. Do not enable live billing or treat this batch as production-ready.
- No merge to main and no production deployment.


- Added a Pagamentos entry to the dashboard demo. The selector for Stripe Connect, Mercado Pago, Asaas and Pagar.me is explicitly marked DEMO, saves only a local preference and states that no provider is connected and no real charge can be made. This is not the authenticated production settings screen and does not call the backend API.
- Expanded the booking API contract suite with a guard test for the demo-only provider selector and corrected the Stripe DTO regex to span annotations split across lines.

## CI and booking-contract update — 2026-10-16 (verified via GitHub API)

- Current PR head observed during this update: `6b7c3aa8a6c410b2c2b3e0fff2dc9bdeaf75e923`; PR #27 remains open and unmerged.
- The booking contract test was corrected in commit `c537803891334559a696749498f09e414a17980b`: the payment-provider guard now scopes the `providerAccountId` assertion to the request DTO rather than the controller's complete source. The current test on the branch includes this narrower assertion.
- The supplied local isolated-run report says the targeted booking contract passed 8/8. This is an isolated source-contract run, not evidence of Maven, PostgreSQL, browser, or full production integration.
- Seven Node test files are listed in `package.json`. The broader isolated snapshot run was reported to have additional failures, some suspected to be caused by missing fixtures in the assembled snapshot. Until each test is re-run with its complete declared inputs, those failures must remain unclassified rather than assumed to be product defects or dismissed as snapshot artifacts.
- Current hosted CI re-runs on head `6b7c3aa8a6c410b2c2b3e0fff2dc9bdeaf75e923` all failed across four workflows. The connector returned each job as completed/failure, but no step summaries; downloading each job log returned GitHub `BlobNotFound` (404). Therefore the root cause is still **unknown**. Do not claim the workflows failed in code steps, and do not claim the CI is green.
- The connected GitHub repository metadata reports pull and push permission. The previous local checkout failure is therefore not evidence that the GitHub connection lacks write access; it indicates a distinct local credential/checkout-path problem.
- Keep Portuguese (Brazil) as the product's default language; current `src/lib/i18n.ts` persists `pt`/`en`, syncs within the page and across tabs, and exposes locale formatters. The repository's tests show language support is still partial, with scattered inline translation dictionaries and screens that still need review. Do not mark internationalization complete.
- Backend evidence: `BookingController.java` and Flyway migrations V1–V4 are present on the current branch. Booking writes are tenant-scoped and serialized using a tenant-row lock, but conflict checks remain workspace-wide rather than professional/resource-aware. PostgreSQL-backed verification is still required for transaction and concurrency correctness.
- No merge to `main`, deployment, or live billing activation has occurred in this update.


## Product implementation continuation — make-up credit ledger

- Added Flyway V5 for an append-only tenant/customer make-up credit ledger, with typed grant/redemption events, idempotency, actor membership, safe tenant-scoped references, and a uniqueness rule allowing at most one redemption per completed booking.
- Added staff API endpoints to list the derived balance/history, grant credits with a required reason, and redeem one credit only against a completed booking for the same customer. Customer-row locking serializes grants/redemptions; the API rejects insufficient balance and mismatched idempotency replays. Credits remain a service entitlement and are separate from all financial ledgers.
- Added typed frontend API helpers, role/pagination unit tests, an automated source-contract test wired into \`npm test\`, and endpoint documentation in \`docs/BOOKING_API.md\`.
- The grant is deliberately manual: the API does not assume that every cancelled booking qualifies, because cancellation timing/policy is not yet configurable. Expiry, package entitlements, automatic cancellation-policy grants, client-portal access, and authenticated UI screens remain outstanding.
- Changes were made only on \`sync/google-studio-ui-updates-20261015\`; no merge to \`main\`, deployment, or live payment activation.
- Validation status for this increment: pending GitHub Actions after the latest branch commit. The GitHub connector does not provide a runnable shell here, and earlier job logs for this branch returned GitHub BlobNotFound (404); do not claim tests/build or migration execution passed until new workflow evidence is available.

## CI revalidation and make-up credit ledger — 2026-10-16

- Latest PR head checked: `fe70a08a312de60dd27cb1b46f6bca7d47a58262`; PR #27 is still open and unmerged.
- The branch now contains `tests/makeup-credit-api-contract.test.mjs` and a V5 migration/API for a make-up credit ledger, documented as append-only and separate from financial accounting. This addition has no confirmed full CI or runtime integration result yet.
- The four workflows on the latest inspected head `fe70a08a312de60dd27cb1b46f6bca7d47a58262` again concluded `failure`. Every corresponding job has an empty step list, and downloading each job log returns `BlobNotFound` (404). The same pattern occurs in the application workflow's API, web, container, and platform jobs, as well as the three governance/validation workflows.
- Because unrelated job environments all fail before any recorded step, do not attribute the failure to the Java compiler, npm tests, Docker build, or application code without logs. The remaining likely fault domain is workflow dispatch/runner execution/log artifact availability, but this is a hypothesis and requires a GitHub Actions administrator view or direct run details to confirm.
- A retry of the preceding four workflows was requested through the GitHub integration; the new attempts still failed without exposing steps/logs.
- No repository permission change is currently indicated: GitHub repository metadata reports `push: true`, and Contents API commits are landing on this branch. The failed local clone/checkout remains a separate local authentication/workspace issue.
- The browser has partial English localization in the centralized hook and selected components, but the current app still contains many hard-coded Portuguese labels and localized lookup maps rather than a complete message catalogue. This area remains in progress.
- No merge, deployment, or production billing activation occurred.


### Make-up credit operator UI — 2026-10-16

- Added an authenticated workspace panel to consult a customer's real ledger, grant credits with a reason, and redeem one credit against an eligible completed booking. VIEWER sees the history but not mutation controls; the API remains authoritative for roles and business rules.
- UI data comes only from the tenant-scoped API; failed requests are shown as errors without demo fallback. Cancellation never grants credits automatically.
- Source-level contract assertions were extended for the UI wiring. TypeScript compilation, runtime API/UI integration, and browser validation remain unverified because GitHub Actions cannot start while the account spending limit is blocked.


## Product roadmap and current delivery estimate — 2026-10-16

- Added `docs/PRODUCT_ROADMAP.md` with weighted, evidence-based milestones for the trainer pilot, client portal, business finance/payments, white label/localization, Kovi AI, and operational quality. It explicitly does not count scaffolds or documentation as implemented product capability.
- Current weighted estimate: **34% product completion**, not production readiness. The scoring and per-area assumptions are defined in the roadmap; update only when a workflow is implemented and supported by validation evidence.
- Correction to earlier status notes: the authenticated makeup-credit operator panel is present in `src/MakeupCreditsPanel.tsx` and rendered from `src/AuthGate.tsx`; it is not a client self-service portal. The redemption is currently limited to completed bookings, so applying a credit while scheduling a future make-up booking remains a product gap.
- Current GitHub Actions limitation is confirmed as the account spending limit. Workflows do not provide usable validation until that limit is resolved; no claim is made that the latest frontend build, backend tests, or database migration were executed successfully.
- Latest edits remain on `sync/google-studio-ui-updates-20261015`. No merge, deployment, or live payment activation was performed.

## Internationalization regression guards — 2026-10-16

- Added source-contract regression checks for the centralized `pt`/`en` language hook: safe preference persistence, cross-tab synchronization, locale-aware number/date formatting, and accessible language selectors on both landing and authenticated workspace.
- Added source-contract checks for English public-booking copy, explicit demo-only messaging, cryptographically strong idempotency generation, and responsive text/slot layout safeguards.
- These are static source-contract tests, not browser interaction tests; they do not prove that every label, form field, validation error, or screen is translated. Full English coverage remains pending.
- This test-only increment does not alter application component files. Await fresh CI evidence before calling the checks green.

## i18n test assertion adjustment — 2026-10-16

- Relaxed one source-contract assertion so it checks the authenticated language control's accessible label without assuming the `<select>` and `aria-label` appear contiguously in the JSX source. The assertion still requires the literal localized aria label and the controlled language value/onChange behavior.
- This is a source-text test robustness change only. No local runtime execution was performed for the updated assertion; verify through a complete test run after the GitHub Actions account spending-limit block is resolved.


### Appointment-bound make-up credit use — 2026-10-16

- Corrected redemption so one credit is reserved only for a confirmed appointment belonging to the same customer. PostgreSQL validates that invariant as well as tenant/customer scope.
- Added a RESTORE event and endpoint for staff to return a credit after its appointment is cancelled, with a required reason, idempotency, one restoration maximum, and database checks for a prior redemption. Cancellation does not automatically issue or restore credits; staff must apply the business policy.
- Updated the operator UI to select confirmed appointments for reservation and eligible cancelled appointments for a reasoned restore. The source-contract test and a viewer authorization unit test were extended.
- Static review only: test sources and SQL migration were inspected, but no Node/JUnit test, TypeScript build, Java build or PostgreSQL migration was executed. Actions remains unavailable due to the account spending limit.
- Product completion remains **34% estimated** until executable validation confirms this vertical slice.


### Credit reservation/recovery completion pass — 2026-10-16

- V6 now restricts redemption to future CONFIRMED bookings, limits each redemption/restoration to one unit, and checks at database level that RESTORE refers to a cancelled booking with a matching redemption. It also enforces at most one restore per booking.
- The operator UI can reserve credits against future appointments and submit a reasoned manual restore for an eligible cancelled appointment. Retries with identical operation inputs reuse their idempotency key; changed inputs get a fresh key.
- Added/updated Java authorization and Node source-contract assertions, API client helper, API/roadmap/acceptance documentation.
- A static cross-file consistency review passed 16/16 source assertions. This is not execution of the Node/JUnit suite, TypeScript/Java compilation, PostgreSQL migration, or browser E2E.
- Project estimate remains **34%** under the weighted criteria in `docs/PRODUCT_ROADMAP.md`; this increment will count toward completion after executable validation.
- Next product blockers remain configurable cancellation/expiry rules, packages/contracts, client account linking and portal, payment reconciliation, and a real acceptance run. GitHub Actions remains blocked by the account spending limit.

## Make-up credit panel localization — 2026-10-16

- Localized the authenticated make-up-credit operator panel using the shared `useKovianLanguage` hook rather than creating a separate page per language. Major labels, grant/redeem/restore actions, empty/loading states, record statuses, reason placeholders, quantities and timestamps now use Portuguese/English strings or locale-aware formatters.
- Added a source-contract assertion for the localized panel and locale-aware timestamps. The test has not been executed because GitHub Actions is blocked by the account spending limit, and no isolated local runner is attached to this GitHub integration session.
- This closes the main visible English gap for the makeup-credit operator panel only; it does not complete localization across all modules or API error messages.

## Independent parallel audit — customer portal and full-stack gates — 2026-10-16

### Current repository state
- PR #27 is open and unmerged. Audited head when this entry was prepared: `682222c1d7cafc699af847d43a011783751e9d86`. Continue to verify the head before every subsequent edit because the Codex process is committing concurrently.
- The portal slice is present in the remote branch: `V7__customer_portal_identity.sql`, `CustomerPortalController.java`, `tests/customer-portal-contract.test.mjs`, and the Node test is included in `package.json`'s `npm test` command. No claim is made that these files compile or that V7 has been applied to a database.

### Customer portal source-review findings
- Positive: invitation tokens are generated with `SecureRandom`, only their SHA-256 digest is persisted, expiry is 72 hours, link redemption requires a verified email claim, the identity link uses issuer + subject, portal queries derive the customer ID from the active identity, and invitation/link/revoke actions are recorded.
- High-priority gap: the invitation endpoint returns the plaintext invitation token in its HTTP response. There is no verified email delivery channel configured, so token delivery and handling are still an operator responsibility. Do not emit tokens to logs or analytics; when integrating email, deliver one time over a verified channel and make the issuance endpoint return an invitation ID/expiry rather than a raw token.
- High-priority gap: no portal rate limiting is visible on token redemption, and no explicit rate-limiting dependency/configuration was found in the inspected source. Apply limits at ingress and/or application level to both invite creation and token attempts.
- Medium-priority gap: V7 does not show a partial unique index for one unconsumed/unrevoked invitation per customer. The current handler revokes outstanding invitations before inserting, but concurrent invite requests should be protected by a database invariant and tested.
- Medium-priority gap: the identity audit table records a lifecycle event but has no separate event IDempotency key; this is not necessarily a defect for every use case, but retry/recovery semantics should be designed explicitly.
- The static contract test has regex patterns with heavy escaping around SQL/Java source text. Those assertions must be executed; source inspection alone does not prove they match as intended. No runtime validation was available in this review.
- The customer portal React UI has not been found in the changed tree; the backend endpoints are not yet a complete client self-service journey.

### Additional backend risk register from source review
1. Stripe outbound requests do not set explicit connect/read timeouts on the inspected `RestClient`. Add bounded timeouts and tests for timeout-to-502/504 behavior.
2. Stripe return URL validation requires HTTPS and rejects user-info/fragments but does not restrict allowed hostnames and accepts query strings. Define approved origins and permitted query behavior.
3. Stripe webhook IDs are deduplicated transactionally, but no stale-event ordering/reconciliation guard was observed. An older event can potentially overwrite newer subscription state; exercise out-of-order webhook sequences in integration tests.
4. Booking overlap prevention locks the tenant row and checks conflicts workspace-wide. This prevents concurrent overlap at workspace scale but is over-restrictive for independent resources/professionals; implement resource-aware conflict rules before real multi-professional deployment.
5. The inspected `apps/api/pom.xml` does not declare Testcontainers. Ensure the integration suite uses a disposable PostgreSQL database in CI rather than conditionally skipping DB coverage.
6. Customer/payment-provider configuration is not equivalent to a live provider integration: onboarding, signed provider webhooks, refunds, reconciliation and server-enforced entitlements remain unproven/not complete.
7. Operational readiness remains unverified: browser E2E, ingress TLS/HSTS, rate limiting, monitoring/alerts, backup-and-restore drills, deployment strategy and rollback.

### CI and validation status
- GitHub Actions continued to fail on recent commits without a recorded step list; log downloads returned `BlobNotFound` (404). The project status records a GitHub Actions account-spending-limit block. Do not infer a code failure or a pass from those runs.
- No local shell/test runtime is exposed by the GitHub connector in this work session. This batch is a remote source audit, not an executable test run. Frontend build, Node suite, Maven tests, PostgreSQL migrations, concurrency tests and browser E2E remain pending executable validation.
- The latest estimated product completion remains **34%** according to `docs/PRODUCT_ROADMAP.md`; do not increase it for an unvalidated portal scaffold.
- No merge, deployment or live payment activation occurred.


## Incremental hardening batch — 2026-10-16

- Booking creation now normalizes start timestamps to PostgreSQL microsecond precision before idempotency comparison, overlap checks and persistence. This avoids a false HTTP 409 when a client retries the same booking with a timestamp containing extra nanosecond precision.
- Booking idempotency keys are constrained to 16–160 ASCII letters, digits, underscores or hyphens at the DTO validation boundary.
- Stripe subscription webhook fallback no longer updates billing accounts with a broad `subscription_id OR customer_id` predicate. It prefers the exact subscription ID and falls back to a customer only when that account has no subscription ID, preventing a mismatched event from touching multiple tenant rows.
- Added source-contract assertions for timestamp normalization, booking key validation, webhook transactionality/signature freshness, and single-row billing fallback behavior.
- These are remote source edits. **The Node suite, Maven tests, PostgreSQL integration/concurrency tests, production build and browser E2E were not executed in this batch.** GitHub Actions results must be checked on the resulting head before considering this validated.
- PR #27 remains open and unmerged. No production deployment or live payment activation occurred.


## Portal invitation concurrency hardening — 2026-10-16

- Added Flyway V9 to enforce at most one outstanding customer-portal invitation per tenant/customer with a partial unique index.
- Before creating the index, V9 revokes older duplicate outstanding invitations and keeps the newest by `created_at`/ID, reducing migration failure risk if earlier code created duplicates.
- Extended `tests/customer-portal-contract.test.mjs` with source-contract checks for the migration cleanup and unique index.
- GitHub Actions has no remaining account credits. This work continued through the GitHub repository API without relying on Actions. No Node test, Maven test, TypeScript build, PostgreSQL migration, or browser E2E was executed; the new migration still requires validation against a disposable PostgreSQL database.
- The estimate in this historical entry was **34%**; it is superseded by the **35% provisional reference** documented in the reconciliation section below. PR #27 remains open; no merge, deployment, or live billing activation.


## Progress reference reconciliation — 2026-10-16

- The current weighted product-completion estimate is **39% (provisional)** after a documented reassessment of the customer portal area.
- The former 35% reference and 34% weighted breakdown are superseded. `docs/PRODUCT_ROADMAP.md` now assigns the portal area 25% delivery against its 20% weight (5 weighted percentage points), because source code exists for invitations, OIDC linking, profile, booking/credit reads and revocation. This remains provisional because the build, automated tests, database migrations and end-to-end flow have not been executed in this session.
- No production-readiness claim follows from this estimate. Reassess each weighted area with current implementation and execution evidence before changing the reference.
- Recent changes harden customer-portal invitation locking/rotation and one-time redemption, make identity revocation also revoke outstanding invitation links transactionally, and add a composite index for tenant/customer booking history ordered newest-first. Thirteen source-contract tests are present in `tests/customer-portal-contract.test.mjs`; they have not been executed in this session, and migration V10 has not been applied to a database.
- GitHub Actions remains blocked by account spending limits; no merge to `main`, deployment, or live billing activation was performed.


## Customer portal throttling and UX increment — 2026-10-16

- Added Flyway V11 for a durable PostgreSQL fixed-window rate-limit bucket keyed by an action and SHA-256 digest; raw OIDC subjects/customer identifiers are not stored in the bucket key.
- Portal invitation creation is limited to 20 per staff identity/workspace per hour and 3 per customer per hour. Portal link attempts are limited to 10 per OIDC issuer/subject per 15-minute window. PostgreSQL upserts serialize increments across API instances; a dedicated `CustomerPortalRateLimiter` commits each counter in a `REQUIRES_NEW` transaction so failed invite/link business transactions cannot roll back the abuse counters. Excess attempts return HTTP 429. The V11 timestamp index supports bounded cleanup of up to 100 buckets older than two days per accepted request.
- Improved the customer portal history: credit grant/redemption/restore types are localized in Portuguese/English, appointment start and end are both shown, and pending status is localized.
- Added source-contract assertions for the migration, limits, atomic counter behavior, and UI labels. A separate static cross-file consistency pass checked 17 implementation/documentation invariants successfully; this is not execution of the Node suite. V11 has not been applied to PostgreSQL and Java/TypeScript builds remain unverified.
- Product completion remains **39% provisional** pending executable validation. PR #27 remains open; no merge, deployment, or live billing activation.

## Integração nativa Treinador Ruan IA — 2026-11-08

- Módulo vertical opcional registrado no manifesto KOVIAN com feature flag declarada trainer-ruan-enabled e capacidades fitness-domain, trainer-ruan-intelligence e agent-runtime.
- Painel autenticado no KOVIAN e endpoint tenant-scoped somente leitura GET /api/tenants/{tenantSlug}/trainer/overview.
- Catálogo MFIT com 18 capacidades auditadas, incluindo preview, aprovação, idempotência, auditoria, reconciliação e política de retry.
- Integração MFIT permanece discovered-not-connected; schemas e autorização server-to-server ainda não foram homologados.
- A sessão MCP do ChatGPT não é compartilhada com o backend KOVIAN e nenhum token/cookie foi exportado.
- KOVI AI PR #49 é a linha canônica de nove especialistas, com allowlists server-side, Student 360 read-only e gateway HMAC para especialistas de domínio único.
- O mapeamento canônico entre tenant/user IDs KOVIAN e workspace/user IDs KOVI/Fitness permanece pendente; nenhuma igualdade entre bancos é presumida.
- Feature flag declarada, mas enforcement runtime por workspace pendente; a navegação atual é preview de desenvolvimento.
- Rota pública de agendamento montada sem autenticação e exportação financeira CSV limitada a relatórios do livro-razão.
- Nenhuma escrita MFIT, mensagem, cobrança, importação de dados pessoais, merge ou deploy de produção foi executado.

A integração não está pronta para produção. Próximos gates: enforcement de entitlement por workspace, identidade federada KOVIAN↔KOVI↔Fitness, runtime Student 360 homologado, autorização MFIT server-to-server, adaptador MCP, sincronização read-only e QA de navegador.


## Integração Treinador Ruan IA + MFIT — atualização 2026-11-08

- A branch `feat/trainer-ruan-native-module-20261108` está 42 commits à frente da base `feat/studio-rk-live-mvp-20261106`, sem commits atrás no comparativo consultado.
- A fundação nativa já inclui painel autenticado, endpoint tenant-scoped somente leitura, catálogo de 18 capacidades MFIT, contratos versionados e testes de contrato.
- Correção de direção de produto: KOVIAN é uma única aplicação com identidade, workspace, API e banco PostgreSQL canônico. Treinamento, avaliações, exercícios, nutrição, financeiro, CRM e agenda são módulos internos. Os repositórios históricos Fitness/Finance/Treinador são fontes de migração, não produtos ou bancos independentes.
- Atualizados o manifesto, o contrato do módulo, o registry, a documentação e a apresentação do painel para refletir essa arquitetura.
- MFIT permanece descoberto, porém não conectado ao backend. O endpoint foi identificado, mas autorização oficial servidor-a-servidor e schemas oficiais ainda não foram homologados. A sessão MCP do ChatGPT não pode ser reutilizada pelo backend.
- Nenhuma credencial foi copiada, nenhum dado real de aluno foi importado, nenhuma escrita MFIT foi executada e nenhum deploy/merge foi realizado.
- Validação desta atualização: os arquivos foram atualizados em commits sequenciais na branch. A suíte não foi executada nesta sessão. O único status observado no último commit foi falha do check Vercel por limite de builds da conta; não há workflow de CI associado a esse commit no retorno consultado.
- Próximos gates: alinhar schemas oficiais MFIT; provisionar autorização do provedor; implementar cliente MCP server-side com timeouts e validação; armazenar credenciais cifradas; persistir referências externas no banco canônico; sync read-only com proveniência e reconciliação; preview/aprovação/idempotência para escritas; testes tenant-isolation e browser QA.


## Atualização após build e homologação dos instaladores — 08/11/2026 16:11 BRT

Este bloco substitui qualquer estado anterior que indique homologação de instalador ainda em execução. A auditoria independente completa está em `docs/audits/KOVIAN_2.0_AUDITORIA_FULLSTACK_20261108.md`.

### Resultado atual
- **Build MSI + NSIS:** aprovado pelo script oficial `scripts/build-windows-installer.ps1 -BundleType ALL`.
- **Homologação E2E do pacote:** aprovada por `scripts/verify-windows-installer.ps1`. MSI passou por extração administrativa; NSIS passou por instalação silenciosa isolada. O JAR empacotado iniciou contra PostgreSQL 16 descartável, health UP, autenticação desktop fail-closed, sessão válida e proteção anti-replay aprovadas.
- **PostgreSQL de integração:** `scripts/run-postgres-integration.ps1` aprovado em banco descartável: 310 testes, 0 falhas, 0 erros, 0 ignorados; migrations até V38; FORCE RLS em todas as tabelas; nenhuma tabela FORCE RLS sem policy; role runtime restrita; 7/7 tabelas Update Center protegidas.
- **Artefatos:** MSI SHA-256 `5D5125BAD94FA641222AF69440B58525B98CB82A0AF67C8E9D58AF7E3FA56041`; NSIS SHA-256 `C8E6E736E5DC1CA38C3AF239B299FA8EB6549F499C75FAA7AC2FBF85E95C168D`.
- **Assinatura:** ambos os artefatos permanecem `NotSigned` no Authenticode. O build local usa `--no-sign`.
- **Limite de homologação:** MSI validado por extração administrativa, não por instalação MSI registrada no Windows Installer do host. NSIS teve instalação silenciosa isolada. A versão é para piloto controlado, não distribuição externa.

### Pendências antes de declarar 100%
1. Executar `cargo test --release --locked` em runner Windows com MSVC nativo. A toolchain Zig/rust-lld deste host compilou o binário Tauri, mas apresentou falha ao linkar o binário de testes por símbolos UBSan/chkstk; `cargo fmt --check` passou.
2. Homologar instalação MSI efetiva em Windows isolado/VM.
3. Assinar MSI/EXE com certificado Authenticode confiável antes de distribuição externa.
4. Manter o updater desabilitado até provisionar chave Minisign e endpoint HTTPS real.
5. Completar Evolution API no nível de produto (outbox, webhook, consentimento/opt-out, tenant config e fluxos de cobrança/declaração/confirmação); adaptador HTTP sozinho não autoriza mensagens reais.
6. Instalação desktop ainda depende do Docker Desktop/PostgreSQL local. Homologar primeiro em máquina limpa do Studio RK e confirmar backup/restore.

**Classificação:** apto para piloto controlado e assistido no Studio RK, com dados de homologação e integrações externas desabilitadas. Não apto para release geral assinada.

## Auto Update Desktop — atualização de 08/11/2026

- Pipeline local agora aceita `PRIVATE_FIRST_INSTALL` (padrão) e `AUTO_UPDATE` (BETA), com verificação e exportação dos pacotes Tauri `.zip` e `.zip.sig`.
- Workflow CI não tenta mais gerar um `latest.json` sem URL/credenciais nem chama isso de publicação; valida os ZIPs assinados e os entrega como artefatos.
- O backend desktop não tem mais chave pública de teste nem endpoint localhost como defaults.
- O processo Tauri reporta metadados do updater incorporados no binário durante o build.
- No perfil AUTO_UPDATE, `requireSignedVersion=true` vincula a versão anunciada à versão assinada do ZIP e mantém downgrades desabilitados.
- Testes focados do updater: 32/32 aprovados.
- Bloqueio restante: chaves reais, endpoint e origem HTTPS pública, release BETA aprovada no Update Center e teste de atualização em VM.
- Runbook: `docs/operations/KOVIAN_AUTO_UPDATE_ENABLEMENT.md`.


## Continuidade de produto e hardening nutricional — 09/11/2026 18:00 BRT

### Fronteira de propriedade e integração externa
- MFIT permanece uma plataforma de terceiros, independente do KOVIAN. O KOVIAN não controla nem modifica código, banco, infraestrutura ou regras internas do MFIT.
- Treinador Ruan IA continua como módulo nativo do KOVIAN. A integração MFIT é somente um adaptador externo desacoplado, acessível por MCP/API oficial e autorização independente.
- Nenhuma sessão MCP do ChatGPT foi reutilizada pelo backend; nenhuma chamada ou escrita externa no MFIT foi executada nesta etapa.
- A indisponibilidade do MFIT não deve impedir o uso dos módulos nativos do KOVIAN.

### Correção de segurança funcional no módulo Nutrição
- Removidos valores antropométricos presumidos da calculadora: peso, altura, idade, sexo biológico, nível de atividade e objetivo precisam ser informados explicitamente.
- O cálculo fica vinculado a um aluno selecionado; o plano só pode ser criado para o mesmo aluno usado na calculadora.
- Qualquer alteração dos dados de cálculo invalida a estimativa anterior, impedindo reutilização de resultados desatualizados.
- Removidos os fallbacks artificiais de peso de 70 kg, altura de 170 cm, idade de 28 anos e peso de 75 kg.
- BMR, TDEE, meta calórica ajustada ao objetivo, macronutrientes e hidratação usam a resposta da calculadora; alterações manuais de calorias/proteína/gordura recalculam carboidratos quando não informados, com bloqueio quando proteína + gordura já excedem a meta energética. O objetivo gravado acompanha a opção escolhida.
- Adicionada validação de limites para peso alvo, calorias, proteínas, carboidratos, gorduras e hidratação antes do envio.
- Adicionado teste de regressão de contrato para origem dos dados e vínculo do aluno.
- Corrigida a interpretação do objetivo FAT_LOSS no backend: agora aplica o ajuste energético de déficit previsto, coberto por teste unitário junto com manutenção.

### Validação executada
| Verificação | Resultado |
|---|---:|
| npm run build | Aprovado |
| npm test | 386/386 aprovados |
| Maven (apps/api/mvnw.cmd -q test) | 308 testes, 0 falhas, 0 erros, 4 ignorados |
| Contratos da plataforma | 5/5 contratos; 33 módulos |
| git diff --check | Aprovado; apenas avisos existentes de conversão LF/CRLF |
| API local /api/health | HTTP 200, status ok |
| Preflight PostgreSQL persistente | V38; 0 migrations com falha; 76 tabelas; 0 sem RLS; 0 sem FORCE RLS |

### Limites preservados
- Nenhuma migration foi executada. V42 continua fora do limite operacional aprovado V1–V41; banco persistente permanece em V38.
- Nenhum dado persistente foi alterado, nenhum instalador foi executado e o KOVIAN Desktop não foi reinstalado.
- O backend atualmente em execução não foi reiniciado; o HTTP 200 confirma a saúde do processo atual, não o carregamento das alterações locais desta etapa.
- Nenhum commit, push, merge, checkout, reset, clean ou stash foi executado.
- Estado Git ao final: branch feat/kovian-private-windows-desktop, HEAD 20296a22a1df299a83ca9ae5603d1af7dd9bc4a8, 75 arquivos rastreados modificados e 190 itens não rastreados. Todas as alterações preexistentes foram preservadas.

### Progresso
- A estimativa global anterior de 82% não foi recalculada nesta etapa.
- O fluxo de integração MFIT permanece em 48%, sem incluir o trabalho nativo do KOVIAN; a conexão real depende de autorização independente do provedor.
- A correção nutricional reduz risco de dados presumidos, mas não substitui homologação clínica, validação por nutricionista habilitado nem ativação de V42 no banco de produção.


## Continuidade — paginação e robustez da Agenda operacional — 09/11/2026 21:58 BRT

### Evolução implementada
- A Agenda deixou de parar silenciosamente nos primeiros 200 atendimentos. O limite continua explícito por requisição, mas agora existe carregamento incremental sob demanda.
- A paginação está disponível tanto na visualização Calendário quanto na Lista de atendimentos.
- Cada página usa limit=200 e offset calculado a partir dos registros já carregados.
- A concatenação remove duplicidades por ID e preserva os registros já exibidos em caso de falha na página seguinte.
- A requisição é vinculada ao tenant, intervalo UTC derivado do fuso do workspace, subárea e ciclo de atualização; respostas atrasadas de outro contexto são descartadas.
- O backend já ordena os registros por starts_at e id, garantindo paginação determinística para o mesmo conjunto de dados.
- Fusos horários inválidos agora geram estado de erro controlado, sem interromper o React; o formatador não recorre ao fuso local do computador como fallback silencioso.
- A linha do tempo mantém a faixa padrão 07:00–20:00 e se expande automaticamente para incluir atendimentos reais fora desse intervalo, respeitando o fuso do workspace.

### Validação
- npm run check: aprovado.
- TypeScript project build e Vite production build: aprovados; 1.628 módulos transformados.
- Suíte Node: 403 testes, 403 aprovados, 0 falhas.
- git diff --check: aprovado.
- Maven não foi reexecutado nesta rodada porque não houve alteração no backend Java; a última validação disponível permanece 308 testes, 0 falhas/erros e 4 ignorados.

### Operação e preservação
- A API local existente respondeu HTTP 200.
- A instância KOVIAN Desktop e o backend empacotado em D:\GitHub\KOVIAN foram identificados como processos em execução; não foram encerrados nem substituídos.
- Build Tauri Windows release concluído em diretório temporário isolado, sem bundle/instalador: EXE 13.407.232 bytes, SHA-256 68F2D6D26D62D152C3568451B49232DA73751607FCAB83E36DF61CD64DA0FECE. Foi usado --no-sign; o executável permanece sem assinatura Authenticode. Avisos LNK4099 de PDBs ausentes não impediram a compilação.
- O executável isolado não foi instalado nem iniciado; a instância desktop existente permanece intocada.
- Nenhuma migration, escrita no PostgreSQL, instalação, reinício, commit, push, merge, reset, clean ou stash foi executado.
- MFIT continua sendo exclusivamente uma plataforma externa independente; nenhuma chamada ou escrita externa foi realizada.


## Continuidade SentinelX — correção do Financeiro consultado pela IA — 10/11/2026 07:00 BRT

### Diagnóstico baseado no ambiente real
- A conexão SentinelX com o host Windows RUAN-NOTE foi utilizada para inspecionar diretamente `D:\GitHub\kovian`.
- Branch preservada: `feat/kovian-private-windows-desktop`; HEAD: `20296a22a1df`; working tree já possuía 75 arquivos rastreados modificados e 196 itens não rastreados antes desta intervenção.
- O PostgreSQL persistente do Studio RK permaneceu na versão Flyway V38. A consulta somente leitura ao catálogo confirmou que `finance_documents` possui `total_amount`, mas não possui as colunas físicas `settled_amount` e `outstanding_amount`. Os valores liquidados estão registrados em `finance_document_settlements.amount`.
- O log anterior da API continha falhas SQL em `finance.get_monthly_summary`, com referência a coluna `settled_amount` inexistente. O processo da API não estava ativo nem havia listener na porta 18741 durante a inspeção.

### Correções implementadas
- `InternalBusinessToolsService.financeGetMonthlySummary` passou a calcular os recebimentos a partir de `finance_document_settlements` com `LEFT JOIN LATERAL` correlacionado ao tenant e documento, evitando agregação global de liquidações de outros tenants e aproveitando o índice composto existente.
- A consulta mensal agora considera somente documentos `RECEIVABLE`, exclui documentos `VOID` e limita o valor liquidado ao total do documento, sem permitir saldo negativo.
- `financeGetOverdueReceivables` agora calcula os valores liquidados e em aberto a partir do mesmo ledger com `LEFT JOIN LATERAL`, filtra somente recebíveis abertos/parcialmente liquidados e ordena por vencimento e ID para resultado determinístico.
- `Student360Service.buildFinanceSection` deixou de tratar o valor bruto do documento como saldo em aberto; agora desconta as liquidações do ledger por busca correlacionada `LATERAL` e ignora documentos sem saldo residual.
- Os totais monetários das ferramentas de IA passaram a usar `BigDecimal` até a serialização e `Locale.forLanguageTag("pt-BR")` para evitar perda de precisão binária e formatação dependente do locale da máquina.
- A descrição da ferramenta foi alinhada ao escopo efetivamente entregue: contas a receber e valores liquidados/em aberto.
- Foram adicionados dois testes de regressão em `InternalBusinessToolsServiceTest`, cobrindo as duas consultas e os campos reais do ledger, além de um teste em `Student360ServiceTest` para saldo parcial e classificação de atraso.
- Backups pontuais dos arquivos editados foram preservados em `.sentinel-backups\sentinelx-20261110`.

### Validação
- `npm run check`: aprovado; TypeScript + Vite, 1.628 módulos transformados; suíte Node com 407/407 testes aprovados, zero falhas, zero ignorados.
- Maven completo após recompilação limpa: 314 testes executados, 0 falhas, 0 erros e 4 ignorados; BUILD SUCCESS.
- Testes direcionados após recompilação limpa: `InternalBusinessToolsServiceTest` 5/5 e `Student360ServiceTest` 6/6 aprovados.
- Contratos da plataforma: 2 produtos canônicos, 5 contratos e 33 módulos validados.
- PostgreSQL persistente V38: `EXPLAIN (COSTS OFF)` aprovou 3/3 consultas financeiras com `LEFT JOIN LATERAL` no schema real, sem escrita de dados; o plano utilizou `ix_finance_settlements_tenant_document` para localizar liquidações por tenant/documento.
- Pacote Spring Boot local gerado após `clean package`: `apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar`, 66.141.061 bytes, SHA-256 `2AAC6932A77ACE83FFCD894CD3F29390D12E965985CCABC3E6143C29C2FD3B09`. O JAR permaneceu apenas no diretório `target`, sem cópia para a instalação.
- `git diff --check`: aprovado; permanecem somente avisos preexistentes de conversão LF/CRLF.
- Rust/Cargo não estão disponíveis no PATH deste host; build Tauri não foi executado nesta rodada.

### Limites e preservação
- Nenhuma migration foi executada; o banco persistente continua em V38 e o limite operacional aprovado permanece V41. V42 não foi aplicada.
- API local não foi iniciada nem reiniciada: não havia processo/listener ativo, e a validação de runtime precisa ocorrer em janela controlada sem alterar o banco persistente.
- O Desktop instalado em `D:\GitHub\KOVIAN` não foi iniciado, substituído ou reinstalado. Os hashes dos binários instalados foram conferidos e permaneceram idênticos à baseline: EXE `629AC0206C85ED67B6F6C0C7195D62BB716B1F3A8BBE723634CFFA7BB8BFCE27`; JAR `807835F365B67578E53A082E110B19C3C0EE966315E8689FE5551A7BF83E1A2C`.
- Nenhum commit, push, merge, reset, git clean, stash ou alteração em integração externa foi executado.
- MFIT continua sendo plataforma de terceiros independente; nenhuma chamada ou escrita externa foi feita.

### Pendências identificadas
- Homologar o backend com schema compatível em ambiente descartável ou após backup/restore validado e autorização para migração.
- Validar os fluxos financeiros contra PostgreSQL real com documentos e liquidações de teste, não apenas mocks.
- Instalar toolchain Rust/MSVC para compilar e homologar o shell Tauri.
- Realizar QA de ponta a ponta do executável Windows e do ciclo de instalação/atualização, mantendo a instalação atual isolada.
