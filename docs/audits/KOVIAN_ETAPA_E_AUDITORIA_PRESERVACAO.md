# KOVIAN 2.0 — ETAPA E: AUDITORIA DE PRESERVAÇÃO E MAPA DE EXPERIÊNCIA (FASE E0)

> **Data de Execução:** 09/11/2026 11:34 UTC-3  
> **Ambiente:** `win-ruan-note`  
> **Repositório:** `D:\GitHub\kovian`  
> **Branch Atual:** `feat/kovian-private-windows-desktop`  
> **HEAD Verificado:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
> **Baseline de Testes:** 328 Node tests aprovados | 296 Maven tests aprovados | Build frontend aprovado (3.23s)  
> **Status da Fase E0:** **CONCLUÍDA — INVENTÁRIO REGISTRADO**

---

## 1. Auditoria Pericial do Git

### 1.1 Identificação do Repositório e Ponto de Restauração
- **Diretório Raiz:** `D:\GitHub\kovian`
- **Branch Ativa:** `feat/kovian-private-windows-desktop`
- **Commit HEAD:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`
- **Staged Changes (`git diff --cached --stat`):** Vazio (0 arquivos staged).

### 1.2 Métricas de Alterações Locais Rastreadas (`git diff --stat`)
- **Total de arquivos rastreados modificados:** 65 arquivos.
- **Volume de código modificado:** 10.795 inserções (+), 619 deleções (-).
- **Classificação dos 65 arquivos rastreados:**
  - *Backend Spring Boot (18 arquivos)*: `SaasBillingController.java`, `StripeBillingController.java`, `CustomerController.java`, `CustomerPortalController.java`, `EnterpriseFinanceController.java`, `KoviAiAssistantController.java`, `KoviToolController.java`, `MembershipController.java`, `ScheduledSessionController.java`, `SecurityConfig.java`, `TenantAccessService.java`, `TenantBrandingController.java`, `TenantTeamInvitationController.java`, `TenantTransactionExecutor.java`, `WorkspaceProvisioningController.java`, `TrainerModuleController.java`, `application-desktop.yml`, `application.yml`.
  - *Backend Testes (11 arquivos)*: `CustomerPortalControllerTest.java`, `EnterpriseFinanceControllerTest.java`, `HealthControllerTest.java`, `CommercialProductLifecycleIntegrationTest.java`, `TenantAndSessionPostgresIntegrationTest.java`, `SecurityConfigCorsTest.java`, `TenantRlsPostgresIntegrationTest.java`, `TenantTransactionExecutorTest.java`, `TrainerModuleControllerTest.java`, etc.
  - *Frontend Core (7 arquivos)*: `src/App.tsx`, `src/AuthGate.tsx`, `src/CustomerDashboardPage.tsx`, `src/CustomerLoginPage.tsx`, `src/components/TrainerModulePanel.tsx`, `src/lib/api.ts`, `src/lib/i18n.ts`, `src/styles.css`.
  - *Desktop Tauri 2 (3 arquivos)*: `src-tauri/Cargo.toml`, `src-tauri/src/main.rs`, `src-tauri/tauri.conf.json`.
  - *Scripts & Infra (6 arquivos)*: `scripts/backup-kovian-postgres.ps1`, `scripts/run-postgres-integration.ps1`, `scripts/validate-platform-contracts.mjs`, `scripts/verify-kovian-postgres-backup.ps1`, `.github/workflows/windows-desktop-build.yml`, `.gitignore`.
  - *Documentação & Registro (7 arquivos)*: `README.md`, `desktop/README.md`, `docs/DR_RUNBOOK.md`, `docs/PROJECT_STATUS.md`, `docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md`, `docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md`, `registry/modules.yaml`.
  - *Contratos Node / Tests (13 arquivos)*: `tests/customer-csv-import-contract.test.mjs`, `tests/customer-portal-contract.test.mjs`, `tests/market-pricing.test.mjs`, `tests/operational-backup-contract.test.mjs`, `tests/platform-admin-contract.test.mjs`, `tests/private-desktop-contract.test.mjs`, `tests/product-definition-contract.test.mjs`, `tests/security-rls-migrations.test.mjs`, `tests/trainer-ruan-module-contract.test.mjs`, `tests/unified-navigation-contract.test.mjs`, `package.json`, `package-lock.json`.

---

## 2. Inventário de Preservação

### 2.1 Artefatos Cruciais do Student 360° (Criados na Etapa D)
* **Backend:**
  - [`apps/api/src/main/java/com/kovian/api/customer/Student360DTOs.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/customer/Student360DTOs.java) (Definição dos 8 domínios + timeline + status resiliente).
  - [`apps/api/src/main/java/com/kovian/api/customer/Student360Service.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/customer/Student360Service.java) (Agregador central com zero N+1 e try-catch por seção).
  - [`apps/api/src/test/java/com/kovian/api/customer/Student360ServiceTest.java`](file:///D:/GitHub/kovian/apps/api/src/test/java/com/kovian/api/customer/Student360ServiceTest.java) (Testes unitários).
  - [`artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar`](file:///D:/GitHub/kovian/artifacts/private-install/kovian-api-0.1.0-SNAPSHOT.jar) (JAR compilado sincronizado).
* **Frontend:**
  - [`src/components/Student360Panel.tsx`](file:///D:/GitHub/kovian/src/components/Student360Panel.tsx) (Página dedicada com 9 abas, ações rápidas e governança IA).
  - [`tests/student-360-contract.test.mjs`](file:///D:/GitHub/kovian/tests/student-360-contract.test.mjs) (Teste de contrato cobrindo frontend e backend).

### 2.2 Documentação Arquitetural de Referência (Etapas B e C)
- [`docs/KOVIAN_TARGET_ARCHITECTURE.md`](file:///D:/GitHub/kovian/docs/KOVIAN_TARGET_ARCHITECTURE.md) (Arquitetura alvo: Monólito modular, isolamento de tenant via RLS).
- [`docs/KOVIAN_FEATURE_CATALOG.md`](file:///D:/GitHub/kovian/docs/KOVIAN_FEATURE_CATALOG.md) (Catálogo de 13 domínios, 44 controllers, 245 endpoints).
- [`docs/KOVIAN_DOMAIN_DEPENDENCY_MAP.md`](file:///D:/GitHub/kovian/docs/KOVIAN_DOMAIN_DEPENDENCY_MAP.md) (Grafo de dependência centrado em `public.customers` UUID).
- [`docs/KOVIAN_TECHNICAL_ROADMAP.md`](file:///D:/GitHub/kovian/docs/KOVIAN_TECHNICAL_ROADMAP.md) (Roadmap estratégico P0 a P4).
- [`docs/audits/KOVIAN_BASELINE_AUDIT.md`](file:///D:/GitHub/kovian/docs/audits/KOVIAN_BASELINE_AUDIT.md) (Classificação de evidências comprovadas).
- [`docs/audits/KOVIAN_IA_INTEGRATION_AUDIT.md`](file:///D:/GitHub/kovian/docs/audits/KOVIAN_IA_INTEGRATION_AUDIT.md) (Auditoria ética e regulatória da IA, MFIT, WhatsApp e MCP).
- [`docs/architecture/STUDENT_360_CONSOLIDATION_PLAN.md`](file:///D:/GitHub/kovian/docs/architecture/STUDENT_360_CONSOLIDATION_PLAN.md) (Especificação das 8 dimensões).

---

## 3. Mapa de Experiência Atual vs. Arquitetura Consolidada

A meta da ETAPA E é consolidar os fluxos fragmentados em **8 áreas principais unificadas**, sem remover nenhuma funcionalidade ou regra de negócio existente:

| Componente Atual | Responsabilidade Atual | Nova Área Consolidada | Estratégia de Reutilização | Risco Identificado & Mitigação |
| :--- | :--- | :--- | :--- | :--- |
| **`MyDayPanel.tsx`** | Dashboard operacional diário, agendamentos do dia, cobranças a receber, ações recomendadas, banner IA | **1. INÍCIO** (`overview`) | Reutilizado integralmente como núcleo da tela inicial. Conectar atalhos para as outras 7 áreas. | Baixo. Preservar `formatMoney`, formatação de fusos horários e ações rápidas. |
| **`AuthGate.tsx` (Tabela Clientes)** + **`Student360Panel.tsx`** | Cadastro de alunos, listagem, busca, edição, retenção e prontuário completo | **2. ALUNOS** (`customers`) | Unificar: listagem de alunos como visão geral e o **Student 360°** como prontuário detalhado do aluno selecionado. | Médio. Evitar colisão entre o modo lista e o modo ficha individual; manter URL/estado previsível. |
| **`SessionAttendancePanel.tsx`** + **`AuthGate.tsx` (Agenda/Turmas)** + **`MakeupCreditsPanel.tsx`** | Turmas, sessões, chamadas, créditos de reposição e novos agendamentos | **3. AGENDA & PRESENÇA** (`agenda`) | Unificar visualmente calendário, turmas do dia e gestão de créditos de reposição na mesma área com abas contextuais. | Médio. Preservar regras de capacidade, status `CONFIRMED`, `COMPLETED`, `NO_SHOW` e idempotência. |
| **`TrainerModulePanel.tsx`**, **`PhysicalAssessmentsPanel.tsx`**, **`NutritionModulePanel.tsx`**, **`FortnightlyCheckinsPanel.tsx`**, **`KovianAiEvolutionPanel.tsx`** | Treinos, dobras/antropometria, nutrição/CRN, check-ins quinzenais e KOVIAN IA | **4. ACOMPANHAMENTO** (`tracking`) | Criar hub integrado de Acompanhamento com sub-abas contextuais: *Treinos*, *Avaliações*, *Nutrição*, *KOVIAN IA*, *Evolução*, preservando o aluno selecionado. | Alto. 5 componentes separados com seletores próprios de aluno. Mitigação: sincronizar `selectedCustomerId` compartilhado entre as sub-abas. |
| **`CustomerPaymentsPanel.tsx`** + **`AuthGate.tsx` (Contratos/Planos)** | Contratos de adesão, faturas, baixa de pagamentos e livro razão | **5. FINANCEIRO** (`finance`) | Manter agrupamento de fluxo financeiro, contratos ativos e cobranças pendentes sob a visão financeira do Studio. | Baixo. Manter estrita integridade das regras contábeis do livro-razão (`finance_documents`). |
| **`MessagesModulePanel.tsx`** | Templates de mensagem, histórico WhatsApp Evolution API, filtros e disparo de avisos | **6. COMUNICAÇÃO** (`messages`) | Centralizar comunicação com filtros por status (Preparada, Na fila, Enviada, Entregue, Falhou) e templates. | Médio. Manter modo sandbox/`send-enabled: false` ativo para evitar cobrança ou envio real não autorizado. |
| **`ReportsModulePanel.tsx`** | Relatórios de alunos, treinos, financeiro e negócios | **7. RELATÓRIOS** (`reports`) | Reutilizar componente de relatórios existente sem duplicar cálculos com o Dashboard. | Baixo. Preservar exportação CSV auditada. |
| **`AutoUpdateSettingsPanel.tsx`**, **`McpConnectionManagerPanel.tsx`**, **`AuthGate.tsx` (Branding/Equipe/Recursos)** | Configurações do Studio, equipe, serviços, identidade visual, MCP, Tauri updater | **8. ADMINISTRAÇÃO** (`management`) | Organizar as configurações em seções verticais estruturadas: *Studio*, *Equipe & Permissões*, *Serviços & Preços*, *Integrações*, *Desktop & Atualizações*. | Baixo. Preservar controle de acesso restrito a `["OWNER", "ADMIN"]`. |

---

## 4. Plano Detalhado de Execução das Fases E1 a E9

```mermaid
flowchart LR
    E0["E0: Auditoria<br/>(Concluída)"] --> E1["E1: Navegação Global<br/>(Sidebar 8 Áreas)"]
    E1 --> E2["E2: Início<br/>(Dashboard Operacional)"]
    E2 --> E3["E3: Alunos<br/>(Student 360° Unificado)"]
    E3 --> E4["E4: Agenda & Presença<br/>(Turmas + Reposições)"]
    E4 --> E5["E5: Acompanhamento<br/>(Treinos + Avaliações + Nutrição + IA)"]
    E5 --> E6["E6: Comunicação<br/>(WhatsApp Central)"]
    E6 --> E7["E7: Administração<br/>(Studio + Desktop)"]
    E7 --> E8["E8: Relatórios<br/>(Indicadores Compartilhados)"]
    E8 --> E9["E9: Homologação<br/>(Regressão 100%)"]
```

1. **FASE E1 — Navegação Global:**
   - Atualizar [`StudioRkSidebar.tsx`](file:///D:/GitHub/kovian/src/components/StudioRkSidebar.tsx) para consolidar as 8 áreas canônicas: `overview`, `customers`, `agenda`, `tracking`, `finance`, `messages`, `reports`, `management`.
   - Adicionar sub-navegação contextual para `tracking` e `management`.
   - Manter retrocompatibilidade total com as chaves anteriores para que nenhum teste de navegação quebre.
2. **FASE E2 — Início & Dashboard Operacional:**
   - Reforçar integração do `MyDayPanel.tsx` com atalhos diretos para as 7 outras áreas.
3. **FASE E3 — Student 360° no Fluxo de Alunos:**
   - Garantir que a listagem de alunos permita abrir a ficha dedicada do aluno selecionado de forma instantânea e fluida, alternando entre visão lista e visão 360°.
4. **FASE E4 — Agenda & Presença Consolidada:**
   - Unificar o agendamento de sessões, turmas e gestão de créditos de reposição em abas integradas dentro de `agenda`.
5. **FASE E5 — Hub de Acompanhamento Integrado:**
   - Criar componente agregador `TrackingHubPanel.tsx` que encapsula as sub-abas: Treinos (`TrainerModulePanel`), Avaliações (`PhysicalAssessmentsPanel`), Nutrição (`NutritionModulePanel`), KOVIAN IA e Evolução (`FortnightlyCheckinsPanel`), compartilhando o aluno selecionado no cabeçalho do contexto.
6. **FASE E6 — Central de Comunicação:**
   - Consolidar visualização de status de mensagens (Preparada, Fila, Enviada, Entregue, Falhou) e templates de WhatsApp.
7. **FASE E7 — Administração Organizada:**
   - Estruturar a área de gerenciamento com navegação em abas/cartões: *Studio RK*, *Equipe & Acessos*, *Serviços & Modalidades*, *Integrações*, *Desktop & Atualizações*.
8. **FASE E8 — Relatórios e Indicadores:**
   - Validar reutilização de métricas e exportação de relatórios.
9. **FASE E9 — Homologação e Regressão Completa:**
   - Execução de `npm run check` (build + testes Node) e testes Maven.
   - Emissão do Relatório de Conclusão da Etapa E.
