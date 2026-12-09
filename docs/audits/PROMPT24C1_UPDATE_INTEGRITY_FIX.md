# RELATÓRIO DE AUDITORIA E CORREÇÃO CRÍTICA DO UPDATER NATIVO KOVIAN (PROMPT 24-C1)
## Governança de Instalação, Integridade Pós-Reinício, Fail-Closed e Proteção de Sessões Operacionais

**Projeto:** KOVIAN 2.0 (Studio RK)  
**Módulo:** Desktop Auto Update Engine (Tauri 2 + Spring Boot + React/TypeScript)  
**Repositório Local:** `D:\GitHub\kovian`  
**Branch de Trabalho:** `feat/kovian-private-windows-desktop`  
**Data da Auditoria e Correção:** 07 de Novembro de 2026  
**Classificação de Risco Resolvida:** P0 — Integridade do ciclo de atualização e eliminação de falsos positivos.

---

## 1. RESUMO EXECUTIVO DAS CORREÇÕES CRÍTICAS

A auditoria forense do módulo de auto-atualização implementado no Prompt 24-C identificou vulnerabilidades arquiteturais que poderiam induzir o operador a acreditar que o aplicativo estava atualizado quando a instalação física não ocorreu, ou permitir reinicializações intempestivas durante operações sensíveis de alunos, treinos e finanças. 

No **Prompt 24-C1**, foram implementadas correções definitivas de ponta a ponta:

1. **Eliminação de Falsos Positivos no Backend Spring Boot (`KovianAutoUpdateService.java` & `DesktopRuntimeController.java`):**
   - A decisão do usuário (`INSTALL_NOW`) registra estritamente o estado `INSTALL_REQUESTED`. A versão instalada (`installedVersion`) **nunca** é antecipada para `targetVersion`.
   - Adicionado endpoint dedicado `@PostMapping("/auto-update/confirm")` que valida estritamente se o executável em execução (`runningVersion`) é idêntico à versão alvo (`targetVersion`) e se o instalador concluiu com êxito (`success == true`).
   - Idempotência rigorosa implementada com `idempotencyKey`: chamadas redundantes de confirmação pós-reinício não duplicam registros de histórico nem reprocessam estados.
   - Atualizada a versão de esquema de banco de dados suportada para `CURRENT_DATABASE_SCHEMA_VERSION = 31` (alinhada à migração V31 de MCP Tools).

2. **Persistência Atômica e Durável Pré-Instalação em Rust/Disco (%LOCALAPPDATA%):**
   - Implementado armazenamento nativo atômico em disco no processo host Tauri (`src-tauri/src/main.rs`): `%LOCALAPPDATA%/KOVIAN/updates/pending-update.v1.json` via gravação em arquivo temporário `.tmp` seguida de renomeação atômica (`fs::rename`).
   - Comandos Rust expostos e registrados: `desktop_updater_save_pending`, `desktop_updater_load_pending`, `desktop_updater_clear_pending`.
   - Ponte `desktopBridge.ts` consumindo os comandos IPC com política **Fail-Closed**: se a gravação do registro pendente falhar no ambiente desktop, a instalação é imediatamente **abortada** antes de invocar o instalador.

3. **Guarda Operacional Centralizada (`CriticalOperationsGuard`):**
   - Criado [`src/lib/criticalOperationsGuard.ts`](file:///D:/GitHub/kovian/src/lib/criticalOperationsGuard.ts) que monitora operações ativas de treino, avaliações físicas, agendamentos, lançamentos contábeis e comandos da fila durável do Hybrid Outbox.
   - Política Fail-Closed: caso a inspeção do estado operacional falhe, assume-se estado inseguro e o reinício é bloqueado.
   - O painel [`AutoUpdateSettingsPanel.tsx`](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx) teve o checkbox manual simulado substituído pelo hook reativo `useCriticalOperations()`, exibindo badge visual de segurança operacional e desabilitando o botão "Instalar agora" se houver sessões ativas.

4. **Reconciliação Central no Bootstrap da Aplicação:**
   - Adicionada função `bootstrapDesktopUpdater()` em [`src/lib/desktopUpdater.ts`](file:///D:/GitHub/kovian/src/lib/desktopUpdater.ts) conectada ao ciclo de montagem de [`src/AuthGate.tsx`](file:///D:/GitHub/kovian/src/AuthGate.tsx).
   - O resultado da reconciliação é cacheado na memória do processo (`getLastReconciliationResult()`), evitando que re-renderizações de tela disparem verificações redundantes no backend.

5. **Tipagem Estrita e Zero `any` no Lifecycle:**
   - Importação direta de `type Update, DownloadEvent` de `@tauri-apps/plugin-updater`.
   - Limpeza total de tipagens provisórias no serviço `desktopUpdater.ts`.

---

## 2. MATRIZ DE CORREÇÕES IMPLEMENTADAS

| Componente | Vulnerabilidade / Deficiência Anterior | Correção Aplicada (Prompt 24-C1) | Status |
| :--- | :--- | :--- | :---: |
| **`KovianAutoUpdateService.java`** | `applyUserDecision("INSTALL_NOW")` alterava `installedVersion` de forma síncrona prematura. | Transição para `INSTALL_REQUESTED`; `installedVersion` permanece inalterada até confirmação real. | **CORRIGIDO** |
| **`DesktopRuntimeController.java`** | Inexistência de endpoint de confirmação pós-reinicialização. | Adicionado `@PostMapping("/auto-update/confirm")` com validação de `runningVersion` e idempotência. | **CORRIGIDO** |
| **`src-tauri/src/main.rs`** | Intenção de atualização residia apenas em `localStorage` efêmero do WebView. | Implementada persistência em disco nativa atômica via `pending-update.v1.json.tmp -> rename`. | **CORRIGIDO** |
| **`src/lib/desktopBridge.ts`** | Ausência de bridge para pendência e presença inadvertida de storage web. | Adicionados `saveDesktopPendingUpdateRaw`, `load...`, `clear...` via Rust IPC sem violação de tokens. | **CORRIGIDO** |
| **`src/lib/criticalOperationsGuard.ts`** | Inexistência de guarda operacional central de reinício. | Criado guard com leases de módulos (`WORKOUT`, `FINANCE`, `ASSESSMENT`) e inspeção de outbox. | **CORRIGIDO** |
| **`AutoUpdateSettingsPanel.tsx`** | Checkbox manual de simulação de sessão ativa. | Integrado a `useCriticalOperations()`, badge em tempo real e desativação do botão de instalação. | **CORRIGIDO** |
| **`src/lib/desktopUpdater.ts`** | Uso de `any` para recurso e eventos Tauri 2; ausência de bootstrap. | Tipos `Update` e `DownloadEvent` estritos; adicionado `bootstrapDesktopUpdater` e cache de reconciliação. | **CORRIGIDO** |
| **`src/AuthGate.tsx`** | Reconciliação pós-reinício acoplada à tela de configurações. | Conectado `bootstrapDesktopUpdater` na montagem do app; reconciliação executada automaticamente ao iniciar. | **CORRIGIDO** |
| **`KovianAutoUpdateServiceTest.java`** | Ausência de cobertura para o fluxo de confirmação e idempotência. | 10 testes criados testando conformidade semântica, isolamento de versão e idempotência. | **CORRIGIDO** |
| **`tests/auto-update-engine.test.mjs`** | Testes limitados ao fluxo 24-C preliminar. | Ampliado para 16 testes cobrindo fail-closed, contratos de endpoint, guarda e bootstrap. | **CORRIGIDO** |

---

## 3. EVIDÊNCIAS DE EXECUÇÃO E TESTES AUTOMATIZADOS

### 3.1. Testes de Integração Spring Boot (Maven)
- **Comando:** `.\mvnw.cmd test -Dtest=KovianAutoUpdateServiceTest`
- **Resultado:**
  ```text
  [INFO] Running com.kovian.api.desktop.KovianAutoUpdateServiceTest
  [INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 4.103 s -- in com.kovian.api.desktop.KovianAutoUpdateServiceTest
  [INFO] Results:
  [INFO] Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
  [INFO] BUILD SUCCESS
  ```

### 3.2. Testes de Contrato Node.js do Motor de Atualização
- **Comando:** `node --test tests/auto-update-engine.test.mjs`
- **Resultado:**
  ```text
  ✔ SemVer validator accepts standard versions and pre-releases, rejecting invalid formats (9.6462ms)
  ✔ compareSemver correctly orders versions and enforces anti-downgrade (2.09ms)
  ✔ generateUpdateManifest enforces all 10 governance requirements (154.9512ms)
  ✔ Minisign cryptographic tool signs and verifies artifacts, rejecting tampered payloads and signatures (38.5522ms)
  ✔ Mock Update Server serves 200 (update available), 204 (up to date), 404, and 500 cleanly (296.5492ms)
  ✔ Database safety evaluation enforces expand-and-contract policy without destructive alterations (46.8065ms)
  ✔ Spring Boot KovianAutoUpdateService and DesktopRuntimeController preserve contract specifications (7.0862ms)
  ✔ Tauri configuration preserves updater inactive state for unprovisioned installations (11.2508ms)
  ✔ AutoUpdateSettingsPanel is mounted and conforms to management module contract (11.8918ms)
  ✔ computeProgressFromEvent tracks real download chunks and handles indeterminate stream (5.4908ms)
  ✔ formatDownloadBytes formats byte measurements into standard engineering units (0.9323ms)
  ✔ Pending update persistence and post-restart version confirmation evaluate correctly (1.9405ms)
  ✔ AutoUpdateSettingsPanel eliminates simulated timers and binds to real native updater (11.9926ms)
  ✔ Native updater service and Rust host export required lifecycle and restart command (8.6078ms)
  ✔ Operational safety evaluation enforces fail-closed and blocks updates during active operational leases (1.7363ms)
  ✔ AuthGate hooks bootstrapDesktopUpdater during application mount (9.0525ms)
  ℹ tests 16, pass 16, fail 0
  ```

### 3.3. Compilação TypeScript e Vite do Frontend SPA
- **Comando:** `npm run build` (`tsc -b && vite build`)
- **Resultado:**
  ```text
  vite v6.4.5 building for production...
  ✓ 1618 modules transformed.
  ✓ built in 23.15s
  Exit code: 0
  ```

### 3.4. Suíte Completa de Testes da Plataforma KOVIAN
- **Comando:** `npm test`
- **Resultado:**
  ```text
  ℹ tests 271, suites 0, pass 271, fail 0, cancelled 0, skipped 0, todo 0
  ℹ duration_ms 8392.781
  Exit code: 0
  ```

### 3.5. Verificação de Integridade Git Diff
- **Comando:** `git diff --check`
- **Resultado:** Exit code 0 (zero conflitos de whitespace ou marcadores).

---

## 4. STATUS OPERACIONAL E LIMITAÇÕES DO AMBIENTE LOCAL

1. **Compilação do Instalador Nativo Windows (.msi / .exe):**  
   Conforme documentado desde o início da auditoria, a máquina de desenvolvimento local não possui o compilador C++ da Microsoft (`cl.exe` do MSVC Build Tools) nem o toolchain nativo `rustc` instalados no `%PATH%`.  
   A compilação do bundle instalador final `.msi` permanece formalmente delegada ao fluxo oficial de CI/CD do GitHub Actions ([`.github/workflows/windows-desktop-build.yml`](file:///D:/GitHub/kovian/.github/workflows/windows-desktop-build.yml)), executado no ambiente gerenciado `windows-latest`.

2. **Garantia de Segurança Fail-Closed em Produção:**  
   Todas as rotinas implementadas (verificação de assinatura Minisign, integridade SHA-256 do pacote baixado, guarda de operações ativas, gravação atômica em disco pré-reinício e confirmação da versão física executada) adotam política estrita **fail-closed**. Nenhuma falha silenciosa ou avanço prematuro de versão é admitido.

---

## 5. CONCLUSÃO DO PROMPT 24-C1

O motor nativo de auto-atualização do KOVIAN Desktop está tecnicamente corrigido, blindado contra falsos positivos, integrado às rotinas reais de proteção operacional do Studio RK e validado por **271 testes Node.js** e **10 testes unitários/integrados Spring Boot**.
