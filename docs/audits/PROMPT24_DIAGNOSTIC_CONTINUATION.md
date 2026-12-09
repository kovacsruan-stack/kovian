# RELATÓRIO DE DIAGNÓSTICO TÉCNICO E INSPEÇÃO DO AUTO UPDATE
## PROMPT 24-B — AUDITORIA ESTÁTICA E MAPEAMENTO DE INTEGRAÇÃO NATIVA (TAURI 2)

**Data:** 07 de Novembro de 2026  
**Repositório Local:** `D:\GitHub\kovian`  
**Branch de Trabalho:** `feat/kovian-private-windows-desktop`  
**HEAD de Referência:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`  
**Objetivo:** Inspeção forense, auditoria de dependências, diagnóstico do atualizador e mapeamento de lacunas técnicas sem execução de mutações ou limpezas prematuras.  

---

## 1. ESTADO DO REPOSITÓRIO GIT

### 1.1 Identificação do Branch e Commit
- **Branch Ativa:** `feat/kovian-private-windows-desktop` (**CONFIRMADO**)
- **HEAD Atual:** `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009` (**CONFIRMADO**)
- **Preservação:** 100% dos arquivos modificados e não rastreados preservados; zero operações destrutivas (`git reset`, `git clean`) executadas.

### 1.2 Resumo Estatístico (`git diff --stat`)
- **Total de Arquivos Modificados Rastreados:** 50 arquivos (6.975 inserções, 460 deleções).
- **Principais Áreas Modificadas:**
  - `src-tauri/Cargo.toml` (+1 linha) e `src-tauri/tauri.conf.json` (+11/-1 lines)
  - `src-tauri/src/main.rs` (+398 linhas)
  - `package.json` (+4/-1 lines) e `package-lock.json`
  - `.github/workflows/windows-desktop-build.yml` (+53 linhas)
  - `src/AuthGate.tsx` (+199 linhas) e `src/lib/api.ts` (+933 linhas)
  - `tests/auto-update-engine.test.mjs` (criado e integrado ao `npm test`)

---

## 2. INVENTÁRIO E COMPATIBILIDADE DE DEPENDÊNCIAS

| Pacote / Componente | Versão Declarada | Versão Instalada / Efetiva | Status | Avaliação de Compatibilidade |
| :--- | :--- | :--- | :---: | :--- |
| `@tauri-apps/api` | `^2.12.4` em `package.json` | `2.12.4` em `node_modules` | **CONFIRMADO** | Compatível com ecossistema Tauri v2. |
| `@tauri-apps/plugin-updater` | `^2.14.1` em `package.json` | `2.14.1` em `node_modules` | **CONFIRMADO** | Compatível com `@tauri-apps/api@2.12.4` e Tauri 2. |
| `tauri` (Rust crate) | `"2"` em `Cargo.toml` | — (Depende de compilação Cargo) | **CONFIRMADO** | Declarado no padrão Tauri v2. |
| `tauri-plugin-updater` (Rust crate) | `"2"` em `Cargo.toml` | — (Depende de compilação Cargo) | **CONFIRMADO** | Declarado no padrão Tauri v2. |
| `@tauri-apps/cli` | `^2` via npx | `2.12.4` | **CONFIRMADO** | CLI oficial da versão 2.12.4 do Tauri. |

**Conclusão de Dependências:** Não existem divergências ou conflitos de versão entre os módulos do Tauri 2 instalados no `package.json`. Todas as bibliotecas pertencem à linha 2.x estável do Tauri.

---

## 3. CONFIGURAÇÃO DESKTOP E RESPOSTAS ÀS 8 QUESTÕES FORENSES

### 1. O plugin está registrado no Rust?
**Status:** **CONFIRMADO**  
**Arquivo:** [`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs#L378-L380) e [`src-tauri/Cargo.toml`](file:///D:/GitHub/kovian/src-tauri/Cargo.toml#L13)  
**Evidência:**
```rust
// src-tauri/src/main.rs:378-380
let app = tauri::Builder::default()
    .plugin(tauri_plugin_updater::Builder::new().build())
    .manage(managed_state)
```

### 2. O pacote JavaScript está disponível?
**Status:** **CONFIRMADO**  
**Arquivo:** [`package.json`](file:///D:/GitHub/kovian/package.json#L15-L16)  
**Evidência:**
```json
"dependencies": {
  "@tauri-apps/api": "^2.12.4",
  "@tauri-apps/plugin-updater": "^2.14.1",
  "lucide-react": "^0.468.0",
```
O comando `npm ls @tauri-apps/api @tauri-apps/plugin-updater` confirma a instalação física em `node_modules` sem erros de resolução.

### 3. As APIs do updater estão sendo utilizadas?
**Status:** **NÃO CONFIRMADO / AUSENTE NO CLIENTE REACT**  
**Arquivo:** [`src/components/AutoUpdateSettingsPanel.tsx`](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx#L1-L24)  
**Evidência:**
O componente importa métodos REST do Spring Boot (`getDesktopAutoUpdateStatus`, `applyDesktopAutoUpdateDecision`) e o fallback estático de `src/lib/desktopBridge.ts`. As chamadas oficiais da biblioteca JavaScript (`import { check } from '@tauri-apps/plugin-updater'`) ainda não foram integradas ao ciclo de vida da interface.

### 4. As permissões necessárias estão declaradas?
**Status:** **CONFIRMADO**  
**Arquivo:** [`src-tauri/capabilities/default.json`](file:///D:/GitHub/kovian/src-tauri/capabilities/default.json#L1-L14)  
**Evidência:**
```json
{
  "$schema": "../gen/schemas/desktop-schema.json",
  "identifier": "default",
  "description": "Default capabilities and permissions for KOVIAN Windows Desktop",
  "windows": ["main"],
  "permissions": [
    "core:default",
    "updater:default",
    "updater:allow-check",
    "updater:allow-download-and-install"
  ]
}
```

### 5. A interface consulta o mecanismo nativo?
**Status:** **PARCIAL / NÃO CONFIRMADO NO FLUXO PRINCIPAL**  
**Arquivo:** [`src/components/AutoUpdateSettingsPanel.tsx`](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx#L46-L88) e [`src/lib/desktopBridge.ts`](file:///D:/GitHub/kovian/src/lib/desktopBridge.ts#L490-L509)  
**Evidência:**
O fallback invoca `window.__TAURI_INTERNALS__.invoke("desktop_updater_status")`, mas a consulta de verificação de atualização no clique do botão dispara `getDesktopAutoUpdateStatus(clientOpts)` contra o servidor Spring Boot local em vez de invocar o `check()` nativo do plugin Tauri.

### 6. Existe progresso baseado em eventos reais?
**Status:** **AUSENTE**  
**Arquivo:** [`src/components/AutoUpdateSettingsPanel.tsx`](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx#L147-L158)  
**Evidência:**
A interface utiliza atualmente um `setInterval` sintético que incrementa 25% a cada 350ms, sem estar acoplado ao callback de eventos reais `DownloadEvent::Progress` (`chunkLength`, `contentLength`).

### 7. Existe alguma simulação de instalação?
**Status:** **CONFIRMADO (PENDENTE DE REMOÇÃO / REENGENHARIA)**  
**Arquivo:** [`src/components/AutoUpdateSettingsPanel.tsx`](file:///D:/GitHub/kovian/src/components/AutoUpdateSettingsPanel.tsx#L148-L158)  
**Evidência:**
```tsx
if (action === "INSTALL_NOW") {
  setSimulatedInstallProgress(15);
  const timer = setInterval(() => {
    setSimulatedInstallProgress((p) => {
      if (p === null || p >= 90) {
        clearInterval(timer);
        return p;
      }
      return p + 25;
    });
  }, 350);
}
```
O progresso visual é artificial e deve ser substituído pelo fluxo de eventos reais do Tauri v2.

### 8. O estado instalado é confirmado após reinicialização?
**Status:** **NÃO CONFIRMADO**  
**Arquivo:** [`apps/api/src/main/java/com/kovian/api/desktop/KovianAutoUpdateService.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/desktop/KovianAutoUpdateService.java) e [`src-tauri/src/main.rs`](file:///D:/GitHub/kovian/src-tauri/src/main.rs)  
**Evidência:**
A API Spring Boot transiciona o registro para `STAGED` ou `UP_TO_DATE` em disco local, mas não há confirmação após restart do binário nativo do Tauri (`app_handle.restart()`) confirmando que o novo binário substituiu o anterior no Windows.

---

## 4. INVENTÁRIO DOS ARQUIVOS TEMPORÁRIOS DE TESTE

Em estrito cumprimento das diretrizes de segurança, nenhuma chave privada é exposta e nenhum arquivo foi apagado:

| Arquivo / Diretório | Finalidade | Origem | Classificação | Necessário para Próximos Testes? |
| :--- | :--- | :--- | :---: | :--- |
| `KOVIAN-TEST-RELEASE` | Assinatura Minisign de teste (295 bytes) | Teste automatizado do script `signFile` | Temporário | Não (pode ser preservado ou mantido para auditoria) |
| `tmp/test-key.key` | Chave privada Minisign de teste | Gerada pelo comando oficial `npx @tauri-apps/cli signer generate --ci -w tmp/test-key.key` | Temporário de Teste | Sim (usada para validar assinatura oficial sem expor produção) |
| `tmp/test-key.key.pub` | Chave pública Minisign de teste correspondente | Gerada pelo Tauri CLI | Temporário de Teste | Sim (usada para conferência da chave pública oficial) |
| `tmp/test-package.bin` | Pacote binário fictício de 16 bytes ("HELLO_TAURI_V2") | Criado para homologar `npx @tauri-apps/cli signer sign` | Temporário de Teste | Sim (artefato de teste) |
| `tmp/test-package.bin.sig` | Assinatura oficial gerada pelo Tauri CLI (420 bytes) | Gerada por `signer sign` oficial | Temporário de Teste | Sim (comprova conformidade com o formato oficial do Tauri) |
| `tmp/preupdate-backups/` | Dumps de teste gerados por `verify-update-db-safety.mjs` | Testes automatizados da suíte | Temporário de Teste | Não (gerados dinamicamente) |
| `tmp/test-manifest-*` | Diretórios temporários de manifesto de teste | `tests/auto-update-engine.test.mjs` | Transitório | Não (criados e removidos pelos testes) |
| `tmp/test-minisign-*` | Diretórios temporários de assinatura de teste | `tests/auto-update-engine.test.mjs` | Transitório | Não (criados e removidos pelos testes) |

---

## 5. DIAGNÓSTICO DO AMBIENTE DE COMPILAÇÃO LOCAL

| Ferramenta / SDK | Comando de Verificação | Versão Detectada | Status | Capacidade Operacional Local |
| :--- | :--- | :--- | :---: | :--- |
| **Node.js** | `node --version` | `v24.21.0` | **CONFIRMADO** | Execução de testes, TypeScript, Vite e scripts. |
| **NPM** | `npm --version` | `11.19.0` | **CONFIRMADO** | Resolução e instalação de dependências. |
| **Tauri CLI** | `npx @tauri-apps/cli --version` | `2.12.4` | **CONFIRMADO** | Comandos de assinatura, manifesto e configuração. |
| **Java JDK** | `java --version` | `OpenJDK 21.0.12.1 (Temurin)` | **CONFIRMADO** | Execução e testes do backend Spring Boot. |
| **Maven Wrapper** | `apps/api/mvnw.cmd -v` | `Apache Maven 3.9.12` | **CONFIRMADO** | Build e testes Maven (218 testes aprovados). |
| **Compilador Rust** | `rustc --version` | Não encontrado no PATH | **AUSENTE** | Não permite compilação local de binários nativos. |
| **Gerenciador Cargo** | `cargo --version` | Não encontrado no PATH | **AUSENTE** | Não permite compilação local do crate Tauri. |
| **MSVC C++ Tools** | `cl.exe / link.exe` | Não encontrado no PATH | **AUSENTE** | Bloqueia geração local dos instaladores `.msi`/`.exe`. |

### Delimitação de Execução: Local vs. Windows CI
1. **Executável Localmente com Total Fidelidade:**
   - Validação e compilação do frontend SPA (`npm run build`).
   - Suíte de 264 testes automatizados em Node.js (`npm test`).
   - Suíte de 218 testes unitários e de integração Spring Boot (`mvnw.cmd test`).
   - Geração e verificação criptográfica de assinaturas oficiais via `@tauri-apps/cli signer`.
   - Gerador de manifestos e servidor HTTP mock de distribuição privada.
   - Máquina de estados explícita e tratamento real de eventos de download na interface.
2. **Dependente de Windows CI (`.github/workflows/windows-desktop-build.yml`):**
   - Compilação do binário nativo `kovian-desktop.exe` com target `stable-x86_64-pc-windows-msvc`.
   - Criação dos instaladores físicos WiX (`.msi`) e NSIS (`.exe`).
   - O runner `windows-latest` do GitHub Actions possui toolchain MSVC + Rust pré-instalada para essa etapa.

---

## 6. FALHAS E DIVERGÊNCIAS ENCONTRADAS

1. **Simulação de Progresso por Intervalo Sintético (`AutoUpdateSettingsPanel.tsx:148-158`):**
   - A barra de progresso usa `setInterval` incrementando 25% a cada 350ms, violando o princípio de eventos reais.
2. **Desacoplamento do Plugin JS no Componente React:**
   - Embora `@tauri-apps/plugin-updater` esteja instalado em `node_modules` e registrado em `capabilities/default.json`, o componente React ainda não consome diretamente a API `check()` e os callbacks de download.
3. **Desalinhamento da Versão do Schema do Banco:**
   - `KovianAutoUpdateService.java` declara estaticamente `CURRENT_DATABASE_SCHEMA_VERSION = 30`, quando a migração `V31__mcp_connection_manager_and_tools.sql` já existe no repositório.
4. **Comando de Reinício Nativo Ausente em `main.rs`:**
   - O `main.rs` possui comandos para ler/gravar histórico e status, mas ainda não exporta um comando de encerramento seguro e reinício (`app_handle.restart()`) para invocar após a instalação.

---

## 7. PRÓXIMAS AÇÕES RECOMENDADAS (PARA FASES SEGUINTES)

1. **Implementar Bridge Real no Frontend (`src/lib/desktopBridge.ts`):**
   - Criar wrapper tipado para `check()` e `downloadAndInstall()` do `@tauri-apps/plugin-updater`.
   - Capturar eventos reais de progresso (`chunkLength`, `contentLength`) e alimentar a máquina de estados.
2. **Implementar Máquina de Estados Explícita:**
   - Estados: `IDLE`, `CHECKING`, `UPDATE_AVAILABLE`, `UP_TO_DATE`, `DOWNLOADING`, `VERIFYING`, `INSTALLING`, `RESTART_REQUIRED`, `INSTALLED_SUCCESSFULLY`, `FAILED`, `CANCELLED`.
   - Proibir transições artificiais.
3. **Adicionar Comando Nativo de Reinício em Rust (`src-tauri/src/main.rs`):**
   - Implementar `desktop_restart_app` que encerra o processo Java filho limpo (`terminate_managed_backend`) e chama `app_handle.restart()`.
4. **Ajustar Consulta Dinâmica ao Flyway:**
   - Remover constante estática `V30` e consultar o Flyway dinamicamente para validar o schema real `V31`.
5. **Preservação Contínua:**
   - Manter todos os arquivos de teste intactos, sem commits não autorizados.
