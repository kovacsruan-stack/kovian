# KOVIAN 2.0 — BASELINE INVENTORY & AUDIT REPORT
**Data:** 2026-11-07  
**Branch:** `feat/kovian-private-windows-desktop`  
**HEAD:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
**Objetivo:** Estabelecer o inventário técnico completo, rastreamento de modificações e baseline de qualidade antes das implementações de conclusão 100%.

---

## 1. ESTADO FORENSE DO REPOSITÓRIO GIT

### 1.1 Metadados Git
- **Branch Ativa:** `feat/kovian-private-windows-desktop`
- **HEAD Commit:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`
- **Branch Remota:** `origin/feat/kovian-private-windows-desktop` (sincronizada)
- **Status do Working Tree:** 45 arquivos rastreados modificados, 21 arquivos não rastreados.
- **Regra de Ouro:** Nenhuma alteração pré-existente foi descartada (`git reset`, `git clean` ou operações destrutivas foram proibidas).

### 1.2 Arquivos Rastreados Modificados (Preservados)
1. `.github/workflows/windows-desktop-build.yml`
2. `.gitignore`
3. `README.md`
4. `apps/api/src/main/java/com/kovian/api/billing/SaasBillingController.java`
5. `apps/api/src/main/java/com/kovian/api/billing/StripeBillingController.java`
6. `apps/api/src/main/java/com/kovian/api/finance/EnterpriseFinanceController.java`
7. `apps/api/src/main/java/com/kovian/api/kovi/KoviAiAssistantController.java`
8. `apps/api/src/main/java/com/kovian/api/kovi/KoviToolController.java`
9. `apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java`
10. `apps/api/src/main/java/com/kovian/api/tenant/TenantBrandingController.java`
11. `apps/api/src/main/java/com/kovian/api/tenant/TenantTeamInvitationController.java`
12. `apps/api/src/main/java/com/kovian/api/trainer/TrainerModuleController.java`
13. `apps/api/src/main/resources/application-desktop.yml`
14. `apps/api/src/test/java/com/kovian/api/finance/EnterpriseFinanceControllerTest.java`
15. `apps/api/src/test/java/com/kovian/api/tenant/TenantRlsPostgresIntegrationTest.java`
16. `apps/api/src/test/java/com/kovian/api/trainer/TrainerModuleControllerTest.java`
17. `desktop/README.md`
18. `docs/DR_RUNBOOK.md`
19. `docs/PROJECT_STATUS.md`
20. `docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md`
21. `docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md`
22. `package-lock.json`
23. `registry/modules.yaml`
24. `scripts/backup-kovian-postgres.ps1`
25. `scripts/run-postgres-integration.ps1`
26. `scripts/validate-platform-contracts.mjs`
27. `scripts/verify-kovian-postgres-backup.ps1`
28. `src-tauri/src/main.rs`
29. `src-tauri/tauri.conf.json`
30. `src/App.tsx`
31. `src/AuthGate.tsx`
32. `src/CustomerDashboardPage.tsx`
33. `src/CustomerLoginPage.tsx`
34. `src/components/TrainerModulePanel.tsx`
35. `src/lib/api.ts`
36. `src/lib/i18n.ts`
37. `tests/customer-csv-import-contract.test.mjs`
38. `tests/customer-portal-contract.test.mjs`
39. `tests/market-pricing.test.mjs`
40. `tests/operational-backup-contract.test.mjs`
41. `tests/platform-admin-contract.test.mjs`
42. `tests/private-desktop-contract.test.mjs`
43. `tests/product-definition-contract.test.mjs`
44. `tests/security-rls-migrations.test.mjs`
45. `tests/trainer-ruan-module-contract.test.mjs`

### 1.3 Arquivos Não Rastreados (Preservados e Documentados)
- `.env.cloud.example`
- `apps/api/src/main/java/com/kovian/api/desktop/`
- `apps/api/src/main/java/com/kovian/api/trainer/HybridAiRouterService.java`
- `apps/api/src/main/java/com/kovian/api/trainer/MfitIntegrationAdapterService.java`
- `apps/api/src/main/resources/application-cloud.yml`
- `apps/api/src/main/resources/db/migration/V29__trainer_ruan_native_domain_and_hybrid_ai.sql`
- `apps/api/src/main/resources/db/migration/V30__trainer_evolution_nutrition_and_hybrid_outbox.sql`
- `apps/api/src/test/java/com/kovian/api/desktop/`
- `docs/ARCHITECTURE.md`
- `docs/EXECUTION_STATE.md`
- `docs/ROADMAP_24_BLOCKS.md`
- `docs/SECURITY.md`
- `docs/TESTING.md`
- `docs/WINDOWS_DESKTOP_AND_AUTO_UPDATE.md`
- `docs/adr/ADR-003-DATABASE-SELECTION-SQLITE-VS-POSTGRESQL.md`
- `docs/architecture/ADR-002-KOVIAN-PRIVATE-HYBRID-V2.md`
- `docs/architecture/KOVIAN-HYBRID-MIGRATION-PLAN.md`
- `docs/audits/KOVIAN_AUDIT_PROMPT_11.md`
- `docs/audits/KOVIAN_AUDIT_PROMPT_12.md`
- `docs/audits/KOVIAN_AUDIT_PROMPT_13.md`
- `docs/audits/KOVIAN_AUDIT_PROMPT_MESTRE_24_BLOCKS.md`
- `scripts/setup-windows-tauri-toolchain.ps1`
- `src/lib/desktopBridge.ts`

---

## 2. INVENTÁRIO DO AMBIENTE DE EXECUÇÃO LOCAL

| Ferramenta / Runtime | Versão Detectada | Status Operacional |
| :--- | :--- | :--- |
| **Node.js** | v24.21.0 | Operacional |
| **npm** | 11.19.0 | Operacional |
| **Java JDK** | OpenJDK 21.0.12.1 Temurin LTS | Operacional |
| **Maven Wrapper** | Maven 3.9.x (`mvnw.cmd`) | Operacional |
| **Rust / Cargo** | Não instalado no PATH | Bloqueio externo para geração binária `.msi`/`.exe` |
| **Docker Desktop Daemon** | Cliente instalado, Daemon inativo | Bloqueio externo para execução de containers efêmeros |
| **PostgreSQL Local (Windows)** | Não instalado como serviço | Ausência de serviço local do Postgres |

---

## 3. MAPA DE DEPENDÊNCIAS DO SISTEMA

```mermaid
flowchart TD
    subgraph UI ["Camada Frontend (React 18 / Vite)"]
        Components["Painéis Studio RK & Treinador Ruan IA"]
        Bridge["desktopBridge.ts (Ponte Desktop & Outbox)"]
    end

    subgraph DesktopShell ["Camada Tauri 2 (Rust)"]
        MainRs["src-tauri/src/main.rs"]
        TokenCSPRNG["CSPRNG Token Generator (Fail-Closed)"]
        OutboxDisk["hybrid-outbox.v1.json / v2.json"]
    end

    subgraph Backend ["Camada Backend (Java 21 / Spring Boot)"]
        LocalAuth["DesktopLocalAuthService / Filter"]
        Vault["WindowsDpapiCredentialVault (DPAPI + AES-256)"]
        TrainerCtrl["TrainerModuleController (Nativo)"]
        RouterAI["HybridAiRouterService (Ollama / Gemini)"]
        MfitAdapt["MfitIntegrationAdapterService (Mock Governado)"]
        FinanceCtrl["EnterpriseFinanceController (DRE / Caixa)"]
    end

    subgraph Persistence ["Persistência Canônica"]
        Flyway["Flyway Migrations (V1 .. V30)"]
        Postgres[("PostgreSQL 16.15 / RLS")]
    end

    Components --> Bridge
    Bridge -->|IPC Seguro| MainRs
    MainRs --> TokenCSPRNG
    MainRs --> OutboxDisk
    MainRs -->|Process Spawn + Loopback| Backend
    Bridge -->|HTTP Loopback + Token + Nonce| Backend
    Backend --> Flyway
    Flyway --> Postgres
```

---

## 4. BASELINE DE TESTES E QUALIDADE (PRÉ-ALTERAÇÃO)

1. **Testes Node.js:**
   - Comando: `npm test`
   - Resultado: **243/243 aprovados** (0 falhas, 0 pulados).
2. **Build Vite / TypeScript:**
   - Comando: `npm run build`
   - Resultado: **1.601 módulos transformados**, 0 erros, tempo 4.28s.
3. **Contratos da Plataforma:**
   - Comando: `node scripts/validate-platform-contracts.mjs`
   - Resultado: **`ok: true`**, 33 módulos validados, 5 contratos, 2 produtos.
4. **Verificação de Sintaxe Git:**
   - Comando: `git diff --check`
   - Resultado: **0 erros de formatação ou conflitos de espaço em branco**.

---

## 5. PONTOS CRÍTICOS IDENTIFICADOS PARA A FASE DE IMPLEMENTAÇÃO

1. **Outbox Durável (`src/lib/desktopBridge.ts`):**
   - Substituição do padrão de enfileiramento fire-and-forget (`void persistHybridOutboxToDisk()`) por enfileiramento assíncrono estritamente durável com garantia de confirmação em disco antes do aceite do comando.
   - Mutex/serialização de gravações para proteção contra concorrência.
   - Limite de armazenamento e cota de retenção.
   - Versionamento do formato (`v2`) com migração retrocompatível do `v1`.
2. **Backend Packaging & Launch:**
   - Estrutura de ciclo de vida seguro no desktop (startup timeout, healthcheck real, fail-closed loopback).
3. **Auto Update Tauri 2:**
   - Configuração formal de verificação Ed25519 e manifesto.
4. **Relatório Individual de Testes PostgreSQL:**
   - Apuração e documentação detalhada sobre a execução dos testes `CommercialProductLifecycleIntegrationTest`, `TenantAndSessionPostgresIntegrationTest` e `TenantRlsPostgresIntegrationTest`.
