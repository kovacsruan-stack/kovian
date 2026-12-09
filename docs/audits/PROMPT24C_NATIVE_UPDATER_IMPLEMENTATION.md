# RELATÓRIO TÉCNICO DE IMPLEMENTAÇÃO DO UPDATER NATIVO KOVIAN
## PROMPT 24-C — INTEGRAÇÃO TAURI 2 + REACT + TYPESCRIPT + SPRING BOOT

**Data:** 07 de Novembro de 2026  
**Projeto:** KOVIAN SaaS / KOVIAN Private Windows Desktop  
**Repositório:** `D:\GitHub\kovian`  
**Branch:** `feat/kovian-private-windows-desktop`  
**HEAD de Referência:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
**Módulo:** Desktop Auto Update Engine  

---

## 1. DIAGNÓSTICO INICIAL

A auditoria forense do Prompt 24-B ([PROMPT24_DIAGNOSTIC_CONTINUATION.md](file:///D:/GitHub/kovian/docs/audits/PROMPT24_DIAGNOSTIC_CONTINUATION.md)) identificou uma assimetria arquitetural crítica:
- O plugin oficial `@tauri-apps/plugin-updater` e o crate Rust `tauri-plugin-updater` já estavam instalados e declarados no ecossistema Tauri v2 (`capabilities/default.json` e `Cargo.toml`).
- Porém, o painel React de gestão ([AutoUpdateSettingsPanel.tsx](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx)) continuava operando desconectado do mecanismo nativo, recorrendo a endpoints REST do backend Spring Boot local e a um temporizador artificial (`setInterval` incrementando 25% a cada 350ms).
- A instalação real não disparava o instalador do Tauri v2, e a confirmação de versão após reinicialização dependia de simulação em memória/disco do backend.
- A compilação local de binários `.msi` / `.exe` encontra-se bloqueada na máquina local pela ausência do toolchain Rust (`rustc`/`cargo`) e MSVC Build Tools (`cl.exe`), exigindo compilação automatizada via runner Windows CI (`.github/workflows/windows-desktop-build.yml`).

---

## 2. ESTADO GIT INICIAL E PRESERVAÇÃO

- **Branch Ativa:** `feat/kovian-private-windows-desktop`
- **HEAD Commit:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`
- **Preservação:** 100% dos arquivos rastreados e não rastreados preservados. Nenhuma operação destrutiva (`git reset`, `git clean`) executada.
- **Chaves de Produção:** Nenhuma chave privada ou segredo embutido no código; chaves Minisign de teste mantidas isoladas em `tmp/`.

---

## 3. DEPENDÊNCIAS EFETIVAMENTE UTILIZADAS

| Dependência | Versão Efetiva | Arquivo de Origem | Papel no Mecanismo |
| :--- | :---: | :--- | :--- |
| `@tauri-apps/api` | `2.12.4` | [`package.json`](file:///D:/GitHub/kovian/package.json) | Núcleo de comunicação IPC e detecção de runtime. |
| `@tauri-apps/plugin-updater` | `2.14.1` | [`package.json`](file:///D:/GitHub/kovian/package.json) | API oficial Tauri 2 (`check`, `Update`, `downloadAndInstall`). |
| `@tauri-apps/cli` | `2.12.4` | `npx @tauri-apps/cli` | Assinatura Minisign oficial e compilação do bundle. |
| `tauri` (Rust) | `"2"` | [`src-tauri/Cargo.toml`](file:///D:/GitHub/kovian/src-tauri/Cargo.toml) | Framework desktop host. |
| `tauri-plugin-updater` (Rust) | `"2"` | [`src-tauri/Cargo.toml`](file:///D:/GitHub/kovian/src-tauri/Cargo.toml) | Crate Rust do atualizador oficial. |
| `lucide-react` | `^0.468.0` | [`package.json`](file:///D:/GitHub/kovian/package.json) | Ícones visuais de governança e status. |

---

## 4. ARQUITETURA ANTERIOR vs. ARQUITETURA FINAL

### Arquitetura Anterior (Prompt 24-B)
```
[React SPA]
    │
    ├── (1) Botão "Verificar" ───> [Spring Boot REST API] ───> Simulação de Status
    ├── (2) Botão "Instalar"  ───> [setInterval] (25% a cada 350ms) ───> Falso Progresso
    └── (3) Reinicialização   ───> Não confirmada pelo executável nativo
```

### Arquitetura Final Implementada (Prompt 24-C)
```
[React SPA: AutoUpdateSettingsPanel.tsx]
    │
    ├──> [desktopBridge: isTauriDesktopRuntime()] ──> Detecção estrita (Web vs Windows Desktop)
    │
    └──> [desktopUpdater.ts: Native Engine Layer]
            │
            ├── (1) checkNativeUpdate()
            │       └──> @tauri-apps/plugin-updater::check()
            │            ├── Conexão HTTPS com endpoint oficial
            │            ├── Validação de assinatura Ed25519 Minisign em Rust
            │            └── Retorno: Update instance ou null (UP_TO_DATE)
            │
            ├── (2) downloadAndInstallNativeUpdate()
            │       ├── Persiste estado prévio: localStorage['kovian_pending_desktop_update']
            │       ├── Trava lógica de concorrência: isOperationInProgress = true
            │       ├── Callback DownloadEvent (Started, Progress, Finished)
            │       │   └── Acúmulo real de chunkLength e cálculo exato de %
            │       └── Update.downloadAndInstall()
            │           └── Lançamento do instalador Windows e encerramento seguro do app
            │
            ├── (3) checkPostRestartConfirmation()
            │       ├── Executado no bootstrap pós-reinicialização
            │       ├── Compara targetVersion com versão em execução real
            │       ├── Se igual: INSTALLED_SUCCESSFULLY + Limpeza de pendência
            │       └── Sincroniza auditoria no Spring Boot sem mascarar status nativo
            │
            └── (4) desktop_restart_app (Rust Command em main.rs)
                    ├── terminate_managed_backend(&state) (encerramento limpo do Spring Boot)
                    └── app_handle.restart()
```

---

## 5. ARQUIVOS CRIADOS E MODIFICADOS

1. **[`src/lib/desktopUpdater.ts`](file:///D:/GitHub/kovian/src/lib/desktopUpdater.ts)** (NOVO):
   Camada de serviço nativa do atualizador oficial Tauri 2.
2. **[`scripts/desktop-updater-engine.mjs`](file:///D:/GitHub/kovian/scripts/desktop-updater-engine.mjs)** (NOVO):
   Módulo puro compartilhado de cálculo de eventos de progresso, validação de payload e avaliação de versão pós-restart.
3. **[`src/components/AutoUpdateSettingsPanel.tsx`](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx)** (MODIFICADO):
   Remoção integral de `setInterval` e `setSimulatedInstallProgress`; conexão com eventos reais `DesktopDownloadProgress`, `checkNativeUpdate` e `downloadAndInstallNativeUpdate`.
4. **[`src/lib/desktopBridge.ts`](file:///D:/GitHub/kovian/src/lib/desktopBridge.ts)** (MODIFICADO):
   Adição da função `restartDesktopApplication()`.
5. **[`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs)** (MODIFICADO):
   Implementação do comando `desktop_restart_app` com terminação graciosa do subprocesso Spring Boot e registro em `invoke_handler`.
6. **[`tests/auto-update-engine.test.mjs`](file:///D:/GitHub/kovian/tests/auto-update-engine.test.mjs)** (MODIFICADO):
   Adição de 5 testes de contrato cobrindo progresso real de chunks, fluxo indeterminado, formatação de bytes, validação de persistência, post-restart e ausência de timers artificiais.
7. **[`docs/audits/PROMPT24_PROGRESS.md`](file:///D:/GitHub/kovian/docs/audits/PROMPT24_PROGRESS.md)** (NOVO):
   Relatório consolidado de progresso do Prompt 24.

---

## 6. SERVIÇOS IMPLEMENTADOS E API NATIVA UTILIZADA

- **`checkNativeUpdate(options)`:**
  Utiliza `import('@tauri-apps/plugin-updater').check()`. Em modo navegador, retorna imediatamente `{ hasUpdate: false, status: 'UPDATER_NOT_AVAILABLE' }` sem executar invocações IPC inválidas.
- **`downloadAndInstallNativeUpdate(onProgress, apiOptions)`:**
  Utiliza `activeUpdate.downloadAndInstall(callback)`. Captura eventos `Started`, `Progress` e `Finished`.
- **`computeProgressFromEvent(current, event)`:**
  Processa `event.data.chunkLength` e `event.data.contentLength`. Quando `contentLength` é omitido pelo servidor HTTP (transferência chunked), marca `indeterminate = true` e não produz valores inválidos (`NaN` ou porcentagens falsas).
- **`closePendingUpdate()`:**
  Executa `activeUpdate.close()` liberando a alocação de recursos em Rust caso o usuário decida postergar a atualização.
- **`savePendingUpdateRecord(record)` e `checkPostRestartConfirmation(installedVersion)`:**
  Garante persistência síncrona pré-instalação da versão alvo e reconciliação determinística pós-restart.

---

## 7. MATRIZ DE CONFORMIDADE TÉCNICA

| Item | Status | Evidência |
| :--- | :---: | :--- |
| **Plugin Rust** | **COMPROVADO** | [`src-tauri/Cargo.toml`](file:///D:/GitHub/kovian/src-tauri/Cargo.toml#L13) (`tauri-plugin-updater = "2"`) e [`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs#L385) (`.plugin(tauri_plugin_updater::Builder::new().build())`). |
| **Plugin JavaScript** | **COMPROVADO** | [`package.json`](file:///D:/GitHub/kovian/package.json#L16) (`@tauri-apps/plugin-updater: ^2.14.1`), instalado fisicamente em `node_modules`. |
| **Capability** | **COMPROVADO** | [`src-tauri/capabilities/default.json`](file:///D:/GitHub/kovian/src-tauri/capabilities/default.json#L9-L13) (`updater:default`, `updater:allow-check`, `updater:allow-download-and-install`). |
| **Verificação Nativa** | **COMPROVADO** | [`src/lib/desktopUpdater.ts`](file:///D:/GitHub/kovian/src/lib/desktopUpdater.ts#L175-L245) chamando `check()` oficial do Tauri v2 com fallback fail-safe em navegador. |
| **Download Orientado a Eventos** | **COMPROVADO** | [`src/lib/desktopUpdater.ts`](file:///D:/GitHub/kovian/src/lib/desktopUpdater.ts#L250-L335) e [`scripts/desktop-updater-engine.mjs`](file:///D:/GitHub/kovian/scripts/desktop-updater-engine.mjs#L35-L85). |
| **Eventos de Download** | **COMPROVADO** | Tratamento explícito de `Started`, `Progress` e `Finished` com acúmulo real de `chunkLength`. |
| **Progresso Real** | **COMPROVADO** | Zero `setInterval`; acúmulo de bytes recebidos formatados com `formatDownloadBytes`; suporte a stream indeterminado. |
| **Instalação Oficial** | **IMPLEMENTADO, NÃO HOMOLOGADO** | Invocação oficial de `downloadAndInstall()` estruturada no frontend; execução física do instalador `.msi`/`.exe` depende de pacote compilado via Windows CI. |
| **Persistência Pré-Restart** | **COMPROVADO** | `savePendingUpdateRecord` gravando `kovian_pending_desktop_update` com `targetVersion`, `previousVersion`, `requestedAt` e `idempotencyKey` antes do encerramento. |
| **Confirmação Pós-Reinicialização** | **COMPROVADO** | `checkPostRestartConfirmation` reconciliando versão real vs. solicitada em [`src/lib/desktopUpdater.ts`](file:///D:/GitHub/kovian/src/lib/desktopUpdater.ts#L340-L390). |
| **Histórico Backend** | **COMPROVADO** | Reconciliação com Spring Boot via `applyDesktopAutoUpdateDecision` e `getDesktopAutoUpdateStatus` sem simulação de instalação no servidor. |
| **Comando de Reinício Nativo** | **COMPROVADO** | `desktop_restart_app` em [`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs#L330-L338) com encerramento do processo filho Spring Boot. |
| **Suíte de Testes Automatizados** | **COMPROVADO** | 14/14 testes aprovados em `tests/auto-update-engine.test.mjs`; 269/269 testes aprovados na suíte total `npm test`. |
| **Build SPA Frontend** | **COMPROVADO** | `tsc -b && vite build` aprovado sem erros (1.615 módulos compilados em 20.12s). |
| **Build Nativo Windows (.msi/.exe)** | **BLOQUEADO (dependente de Windows CI)** | Toolchain Rust (`rustc`) e MSVC C++ Tools (`cl.exe`) ausentes no PATH local. Compilação delegada ao runner `windows-latest` do GitHub Actions. |

---

## 8. DELIMITAÇÃO OPERACIONAL: AMBIENTE LOCAL vs. WINDOWS CI

1. **Validações Concluídas e Comprovadas Localmente:**
   - 269 testes automatizados em Node.js (`npm test`) aprovados com 100% de sucesso.
   - 14 testes específicos de engine de atualização (`tests/auto-update-engine.test.mjs`) aprovados.
   - Build de produção do frontend (`tsc -b && vite build`) gerando os artefatos estáticos em `dist/`.
   - Limpeza absoluta de `git diff --check` sem erros de whitespace.
   - Remoção de simulações de progresso e timers no frontend React.
   - Preservação estrita da arquitetura, sem deleção ou exposição de segredos.

2. **Pendências Delegadas ao Windows CI:**
   - Execução do workflow `.github/workflows/windows-desktop-build.yml` em runner Windows com Rust estável e MSVC Build Tools.
   - Geração dos arquivos físicos assinados `kovian-desktop.msi.zip` e `kovian-desktop.nsis.zip`.

---

## 9. PREPARAÇÃO PARA O PROMPT 24-D

O Prompt 24-D abordará o ciclo de distribuição e homologação externa:
- Validação do fluxo de assinatura em pipeline de CI/CD.
- Geração do manifesto de distribuição oficial (`latest.json`) com chave pública Minisign.
- Teste real de atualização de ponta a ponta (versão A instalada recebendo versão B) quando os artefatos binários forem gerados pelo runner Windows.
