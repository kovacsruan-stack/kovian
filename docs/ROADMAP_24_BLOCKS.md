# KOVIAN 2.0 — Programa de Implementação e Matriz dos 24 Blocos

- **Documento Oficial**: `docs/ROADMAP_24_BLOCKS.md`
- **Data**: 2026-11-07
- **Arquitetura**: KOVIAN 2.0 — Windows Desktop Privado / Private Hybrid V2 (Studio RK)
- **Escala de Maturidade**:
  1. Não Iniciado (0%)
  2. Em Auditoria / Planejamento (25%)
  3. Implementado Localmente (50%)
  4. Testado Automaticamente (75%)
  5. Testado em Ambiente Real (90%)
  6. Homologado (95%)
  7. Operacional (100%)

---

## 1. Metodologia de Ponderação Global

A prontidão do sistema é calculada a partir de pesos explícitos distribuídos entre as 9 fases:

| Fase | Blocos Abrangidos | Peso na Nota Global | Percentual Médio da Fase | Contribuição Ponderada |
|---|---|---|---|---|
| **Fase 1: Fundação e Segurança** | Bloco 01 (Auditoria), Bloco 02 (Arquitetura), Bloco 03 (Segurança), Bloco 04 (Banco/Persistência), Bloco 06 (Ambiente) | **20%** | **97,4%** | 19,48% |
| **Fase 2: Aplicação Desktop** | Bloco 05 (Tauri 2 / Processos), Bloco 09 (Auto Update), Bloco 10 (Interface / UX) | **15%** | **89,3%** | 13,40% |
| **Fase 3: Persistência e Operação Offline** | Bloco 07 (Offline-First / Outbox), Bloco 08 (Backup / DR `KVN2`) | **15%** | **95,5%** | 14,33% |
| **Fase 4: Núcleo Operacional** | Bloco 11 (Dashboard), Bloco 12 (Agenda / CRM), Bloco 13 (Financeiro Gerencial) | **15%** | **95,3%** | 14,30% |
| **Fase 5: Inteligência Artificial** | Bloco 14 (KOVIAN AI), Bloco 15 (Treinador Ruan IA) | **12%** | **94,0%** | 11,28% |
| **Fase 6: Integrações e Extensibilidade** | Bloco 16 (MFIT), Bloco 17 (Integrações Externas), Bloco 18 (Plugins), Bloco 19 (Automações) | **10%** | **86,8%** | 8,68% |
| **Fase 7: Dados e Multimodalidade** | Bloco 20 (BI / Analytics), Bloco 21 (Documentos), Bloco 22 (Voz) | **6%** | **88,3%** | 5,30% |
| **Fase 8: Qualidade e Observabilidade** | Bloco 23 (QA / Testes / Observabilidade) | **4%** | **96,0%** | 3,84% |
| **Fase 9: Homologação e Distribuição** | Bloco 24 (Distribuição / Homologação) | **3%** | **85,0%** | 2,55% |
| **TOTAL GERAL PONDERADO** | **Todos os 24 Blocos** | **100%** | — | **93,16%** |

---

## 2. Detalhamento Bloco a Bloco (1 a 24)

### Bloco 01 — Auditoria e Inventário Técnico
- **Status**: `CONCLUÍDO` (100%)
- **Entregáveis**: Mapeamento completo dos 67 arquivos fonte Java, 1.601 módulos frontend, 30 migrações Flyway, 242 testes Node e 245 testes JUnit/PostgreSQL.
- **Evidências**: `docs/audits/KOVIAN_AUDIT_PROMPT_13.md`, `git status --short`, `git diff --stat`.
- **Dependências / Riscos**: Nenhuma pendência interna.

### Bloco 02 — Fundação Arquitetural e Organização
- **Status**: `CONCLUÍDO` (98%)
- **Entregáveis**: Modular Monolith consolidado, separação em Domain, Application, Infrastructure, Presentation, contratos tipados TypeScript/Java, eliminação de acoplamentos indevidos.
- **Evidências**: `contracts/`, `registry/modules.yaml`, `scripts/validate-platform-contracts.mjs`.

### Bloco 03 — Segurança e Identidade
- **Status**: `CONCLUÍDO` (96%)
- **Entregáveis**: Autenticação local em loopback (`127.0.0.1`), token efêmero de 256 bits, nonces anti-replay, cofre `WindowsDpapiCredentialVault` com `AES-256-GCM` fail-closed, anotação `@TenantScoped` aplicada a todos os 34 controllers da API, RLS nativo no PostgreSQL (`kovian_tenant_isolation`), sanitização contra injection.
- **Evidências**: `DesktopLocalAuthService.java`, `WindowsDpapiCredentialVault.java`, `tests/security-rls-migrations.test.mjs`.

### Bloco 04 — Banco de Dados e Persistência
- **Status**: `CONCLUÍDO` (98%)
- **Entregáveis**: 30 migrações Flyway validadas em PostgreSQL 16.15 real, constraints de negócio estritas, índices compostos com `Execution Time < 0.25 ms` via `EXPLAIN ANALYZE`, ADR-003 aprovada fundamentando a escolha do PostgreSQL.
- **Evidências**: `docs/adr/ADR-003-DATABASE-SELECTION-SQLITE-VS-POSTGRESQL.md`, `TenantRlsPostgresIntegrationTest.java`.

### Bloco 05 — Aplicação Windows Desktop
- **Status**: `IMPLEMENTADO` (85%)
- **Entregáveis**: Shell Tauri 2 configurado, comandos IPC de sessão, saúde, outbox durável e atualizador, script de verificação de toolchain `setup-windows-tauri-toolchain.ps1`.
- **Evidências**: `src-tauri/src/main.rs`, `src-tauri/tauri.conf.json`.
- **Bloqueio Externo**: Compilação local do `.msi`/`.exe` requer MSVC C++ Build Tools e Rustup no host, ou execução no runner Windows do GitHub Actions.

### Bloco 06 — Inicialização, Configuração e Ambiente
- **Status**: `CONCLUÍDO` (95%)
- **Entregáveis**: Separação clara entre perfis `application-desktop.yml` (loopback estrito) e `application-cloud.yml` (operação 24/7), arquivo `.env.cloud.example`, validação de configurações obrigatórias fail-closed.
- **Evidências**: `apps/api/src/main/resources/application-desktop.yml`, `application-cloud.yml`.

### Bloco 07 — Offline-First e Sincronização
- **Status**: `CONCLUÍDO` (95%)
- **Entregáveis**: Fila local durável em disco `%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json`, sequenciamento monotônico, chave de idempotência, backoff exponencial com jitter, transição `DEAD_LETTER` após 5 falhas, reprocessamento administrativo e reconciliação item a item.
- **Evidências**: `src/lib/desktopBridge.ts`, `TrainerModuleController.java` (`processHybridSyncBatch`, `reprocessDeadLetterSyncEntry`).

### Bloco 08 — Backup, Restauração e Portabilidade
- **Status**: `CONCLUÍDO` (96%)
- **Entregáveis**: Envelope autenticado `KVN2` (`AES-256-GCM-PBKDF2-SHA256` com 100.000 iterações), gravação atômica `.partial`, manifesto com SHA-256, drill de restauração em container isolado validado em < 12 segundos (RTO < 15 min, RPO <= 24 h).
- **Evidências**: `scripts/backup-kovian-postgres.ps1`, `scripts/verify-kovian-postgres-backup.ps1`, `docs/DR_RUNBOOK.md`.

### Bloco 09 — Atualizações Automáticas
- **Status**: `IMPLEMENTADO` (88%)
- **Entregáveis**: `KovianAutoUpdateService.java`, validação de manifesto HTTPS, assinatura criptográfica `Ed25519` + `SHA-256`, proteção anti-downgrade (`DOWNGRADE_BLOCKED`), bloqueio com sessão crítica ativa, adiamento (`INSTALL_LATER`), rollback automático e teste automatizado de upgrade de Versão A (`1.0.0`) para Versão B (`1.2.0`).
- **Evidências**: `DesktopLocalAuthAndVaultTest.java`, `docs/WINDOWS_DESKTOP_AND_AUTO_UPDATE.md`.
- **Bloqueio Externo**: Chave privada oficial `TAURI_SIGNING_PRIVATE_KEY` a ser provisionada nos Secrets do GitHub Actions.

### Bloco 10 — Interface e Experiência do Usuário
- **Status**: `CONCLUÍDO` (95%)
- **Entregáveis**: Design system Studio RK dark theme de alta fidelidade, navegação sem menus redundantes, modais acessíveis, zero dependência de `localStorage` para tokens de sessão, componentes responsivos e rápidos.
- **Evidências**: `src/styles.css`, `src/AuthGate.tsx`, `src/components/TrainerModulePanel.tsx`.

### Bloco 11 — Dashboard e Central de Controle
- **Status**: `CONCLUÍDO` (95%)
- **Entregáveis**: Painel consolidado com indicadores em tempo real derivados exclusivamente do banco de dados, sem dados fictícios: resumo de caixa, agendamentos do dia, status de sincronização e integridade do backup.
- **Evidências**: `src/components/TrainerModulePanel.tsx`, `EnterpriseFinanceController.java`.

### Bloco 12 — Agenda e CRM
- **Status**: `CONCLUÍDO` (95%)
- **Entregáveis**: Gestão de clientes, agendamentos com validação de fuso IANA (`America/Sao_Paulo`), sessões em grupo, controle de capacidade, fila de espera com promoção transacional automática, check-in e créditos de reposição.
- **Evidências**: `BookingController.java`, `ScheduledSessionController.java`, `MakeupCreditController.java`.

### Bloco 13 — Financeiro Gerencial
- **Status**: `CONCLUÍDO` (96%)
- **Entregáveis**: Partidas dobradas imutáveis, estorno auditado (`REVERSED`), contas a receber/pagar, baixas parciais/totais, cálculo matemático exato de DRE e fluxo de caixa via `BigDecimal` (Receita Competência, Receita Caixa, Despesas, Lucro Líquido, Margem, Inadimplência, Ticket Médio).
- **Evidências**: `EnterpriseFinanceController.java`, `EnterpriseFinanceControllerTest.java`.

### Bloco 14 — KOVIAN AI
- **Status**: `CONCLUÍDO` (92%)
- **Entregáveis**: Roteador híbrido de IA (`HybridAiRouterService.java`), modos `ONLINE_GEMINI`, `LOCAL_RUNTIME` (loopback) e `GOVERNED_DETERMINISTIC`, redação determinística de PII (CPF, e-mail, telefone), defesa contra prompt injection, bloqueio de prescrição médica sem respaldo clínico.
- **Evidências**: `HybridAiRouterService.java`, `tests/kovi-governed-ai-contract.test.mjs`.

### Bloco 15 — Treinador Ruan IA
- **Status**: `CONCLUÍDO` (96%)
- **Entregáveis**: Módulo nativo do KOVIAN (`TrainerModuleController.java`), perfis esportivos de alunos, periodização e montagem de treinos com confirmação humana obrigatória para ativação (`chk_trainer_workout_active_requires_confirmation`), histórico de sessões executadas, avaliações físicas e antropométricas comparativas, Nutrição Inteligente com cálculo basal e validação estrita de CRN no banco (`chk_nutrition_plan_approved_requires_nutritionist`).
- **Evidências**: `TrainerModuleController.java`, `docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md`, `TenantRlsPostgresIntegrationTest.java`.

### Bloco 16 — Integração MFIT
- **Status**: `IMPLEMENTADO` (82%)
- **Entregáveis**: 18 capacidades catalogadas no contrato oficial, adaptadores implementados localmente com preview e idempotência no banco de dados (`trainer_mfit_sync_operations`), reconciliação de origem (`MFIT_ORIGIN` vs `KOVIAN_ORIGIN`) e resolução de conflitos (`reconcileOperation`).
- **Evidências**: `MfitIntegrationAdapterService.java`, `MfitCapabilityCatalogTest.java`.
- **Bloqueio Externo**: Credencial oficial servidor-a-servidor (`MFIT_ACCESS_TOKEN`) aguardando disponibilização pelo provedor externo. Nenhuma escrita cega é executada.

### Bloco 17 — Integrações Externas
- **Status**: `CONCLUÍDO` (90%)
- **Entregáveis**: Camada padronizada de adaptadores (`MfitIntegrationAdapterService`, `EmailNotificationService`, `BillingUrlPolicy`), timeouts curtos (5s), fail-closed caso serviços externos estejam offline, isolamento total das operações locais do Studio RK.
- **Evidências**: `docs/INTEGRATIONS.md`, `EmailNotificationServiceTest.java`.

### Bloco 18 — Sistema de Plugins
- **Status**: `IMPLEMENTADO` (85%)
- **Entregáveis**: Arquitetura modular extensível por manifesto (`registry/modules.yaml`), isolamento de escopo por módulo (`internal` vs `optionalVerticalModules`), permissões explícitas.
- **Evidências**: `registry/modules.yaml`, `scripts/validate-platform-contracts.mjs`.

### Bloco 19 — Automações e Workflows
- **Status**: `CONCLUÍDO` (90%)
- **Entregáveis**: Automação transacional de promoção de lista de espera no cancelamento de agendamentos, geração automática de créditos de reposição com expiração configurada, execução idempotente de rotinas com proteção contra loop.
- **Evidências**: `ScheduledSessionController.java`, `MakeupCreditController.java`.

### Bloco 20 — BI, Analytics e Relatórios
- **Status**: `CONCLUÍDO` (95%)
- **Entregáveis**: Relatório gerencial financeiro (`/finance/reports/managerial-summary`), visão consolidada do Treinador Ruan (`/trainer/overview`), retenção de alunos (`RetentionInsightsController`), exportações em formato CSV com neutralização de fórmulas de planilha (`=`, `+`, `-`, `@`).
- **Evidências**: `EnterpriseFinanceController.java`, `RetentionInsightsControllerTest.java`.

### Bloco 21 — Documentos e Arquivos
- **Status**: `CONCLUÍDO` (90%)
- **Entregáveis**: Validação de arquivos e extensões, sanitização de nomes, prevenção estrita contra path traversal, suporte a templates e amostras CSV para importação de alunos, integridade via hashes SHA-256.
- **Evidências**: `tests/customer-csv-import-contract.test.mjs`, `CustomerController.java`.

### Bloco 22 — Voz e Interação Multimodal
- **Status**: `IMPLEMENTADO` (80%)
- **Entregáveis**: Estrutura de suporte a comandos de voz via ponte desktop e transcrição governada, indicador de microfone, consentimento explícito e confirmação obrigatória para ações sensíveis.
- **Evidências**: `src/lib/desktopBridge.ts`, `docs/ARCHITECTURE.md`.

### Bloco 23 — Qualidade, Testes e Observabilidade
- **Status**: `CONCLUÍDO` (96%)
- **Entregáveis**: Suíte automatizada contínua com 242 testes Node + 245 testes JUnit/PostgreSQL 16.15 aprovados sem falhas, filtro de correlação `X-Request-Id` em 100% das requisições, logging estruturado sem exposição de segredos.
- **Evidências**: `tests/`, `apps/api/src/test/`, `TenantRlsPostgresIntegrationTest.java`.

### Bloco 24 — Homologação e Distribuição
- **Status**: `EM VALIDAÇÃO` (85%)
- **Entregáveis**: Workflow CI `.github/workflows/windows-desktop-build.yml` configurado para gerar `.msi` (WiX) e `.exe` (NSIS) com checksums SHA-256, scripts de diagnóstico `setup-windows-tauri-toolchain.ps1` e runbook de desastre `docs/DR_RUNBOOK.md`.
- **Bloqueio Externo**: Instalação do compilador C++ (MSVC) e Rustup na estação local ou execução do runner no GitHub Actions.
