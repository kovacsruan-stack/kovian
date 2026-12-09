

## Estado operacional atualizado — 2026-11-08

- O build local oficial é `scripts/build-windows-installer.ps1`: executa `mvn clean verify`, `npm run check`, valida a configuração de instalação privada, executa `cargo fmt --check` e `cargo test --release`, gera o runtime Java 21 com `jlink` quando ausente e produz MSI/NSIS em `artifacts/installers/` (fora do `dist/` do Vite).
- A verificação operacional repetível é `scripts/verify-windows-installer.ps1`. Ela extrai/instala os dois pacotes em diretórios temporários e inicia o JAR empacotado contra PostgreSQL 16 descartável, validando health, autenticação desktop, anti-replay, migrations, FORCE RLS e role de runtime.
- A instalação `PRIVATE_FIRST_INSTALL` mantém o updater nativo desabilitado até que chave pública Minisign, chave privada protegida e endpoint HTTPS real sejam provisionados. Não existe distribuição pública habilitada neste momento.
- Os instaladores privados locais são compilados sem assinatura Authenticode comercial. Hash SHA-256 identifica os arquivos, mas não substitui assinatura de publisher; não distribuir externamente como release de produção.
- A Evolution API é somente um adaptador de transporte desabilitado por padrão. Outbox, webhook, consentimento/opt-out, configuração multi-tenant, cobrança e reconciliação ainda precisam ser concluídos antes de envio real.
# KOVIAN Windows Desktop (Tauri 2) & KOVIAN Auto Update Engine — Guia de Arquitetura, Release e Operação

Este documento consolida a arquitetura e operação técnica do aplicativo **KOVIAN Desktop Privado Windows (Tauri 2)**, a sincronização híbrida (**Outbox Durável**), a criptografia Minisign Ed25519 e o mecanismo completo **KOVIAN Auto Update Engine** (Prompt 23).

---

## 1. Instalação e Compilação do Aplicativo Windows Desktop (Tauri 2)

### 1.1. Requisitos de Toolchain para Build Local no Windows
Para compilar o binário nativo (`src-tauri`) e empacotar os instaladores `.msi` (WiX) e `.exe` (NSIS) localmente no Windows 11 x64, são obrigatórios:
1. **Node.js 22 LTS** e dependências NPM (`npm ci`).
2. **Java 21 LTS** (para empacotar ou executar o backend local `kovian-api`).
3. **Microsoft Visual Studio 2022 C++ Build Tools** com o workload `Microsoft.VisualStudio.Workload.VCTools` (`cl.exe`, `link.exe` e Windows 10/11 SDK).
4. **Rust Toolchain (`rustup`, `cargo`, `rustc`)** no target `stable-x86_64-pc-windows-msvc`.
5. **Microsoft Edge WebView2 Runtime** (nativo no Windows 11).

Para diagnosticar o host local sem alterar configurações globais:
```powershell
.\scripts\setup-windows-tauri-toolchain.ps1
```
Para instalar os pré-requisitos em uma estação de build autorizada:
```powershell
.\scripts\setup-windows-tauri-toolchain.ps1 -Install
```

### 1.2. Pipeline Oficial de Compilação em CI (`.github/workflows/windows-desktop-build.yml`)
Quando a estação local não possui o linker C++ (`MSVC`) ou o `cargo` instalado, o build oficial ocorre no runner `windows-latest` do GitHub Actions, que:
1. Executa `npm ci` e `npm run check` (TypeScript + Vite + 264 testes de contrato automatizados).
2. Compila o bundle Tauri (`npx --yes @tauri-apps/cli@^2 build`).
3. Gera o manifesto de hashes `SHA-256` (`kovian-release-checksums.json`) para todos os artefatos `.msi`, `.exe`, `.zip` e `.sig`.
4. Executa `scripts/generate-update-manifest.mjs` parametrizado por canal (`STABLE` ou `PREVIEW`) para gerar o manifesto canônico Tauri v2 `latest.json`.
5. Publica os artefatos no canal oficial de distribuição privada (`https://releases.kovian.internal`).

---

## 2. KOVIAN Auto Update Engine — Arquitetura e Governança

### 2.1. Ciclos Independentes de Atualização
O **KOVIAN Auto Update** separa rigorosamente as camadas da plataforma (`PlatformUpdateCyclesPolicy`):
- **Desktop Windows (`TAURI_V2_SIGNED_UPDATER`)**: Atualiza exclusivamente o shell e os recursos estáticos locais via artefatos assinados.
- **Frontend Web (`CONTROLLED_WEB_SPA_DEPLOY`)**: Atualizado por deploy controlado sem exigir reinstalação desktop.
- **Backend API (`INDEPENDENT_CLOUD_OR_LOCAL_API_PIPELINE`)**: Atualizado por pipeline independente.
- **Banco de Dados (`FLYWAY_VERSIONED_EXPAND_AND_CONTRACT`)**: Atualizado exclusivamente por migrações Flyway (`V1`–`V31+`) compatíveis (`expand-and-contract`). **O instalador desktop jamais executa alterações destrutivas diretamente no banco de dados.**

### 2.2. Controles de Segurança Criptográfica e Integridade
1. **Transporte HTTPS Estrito (`HTTPS_REQUIRED`)**: Qualquer URL de manifesto ou instalador sem `https://` é rejeitada imediatamente (`validateHostedCheckoutUrl` / `generateUpdateManifest`).
2. **Proteção Anti-Downgrade (`DOWNGRADE_BLOCKED`)**: Versões alvo inferiores à versão instalada (`targetVersion < installedVersion`) são bloqueadas com erro explícito.
3. **Matriz de Compatibilidade Cruzada (`INCOMPATIBLE_VERSION`)**: Antes do staging, valida `minBackendVersion`, `requiredApiContractVersion` (`2026-11-v2`) e `minDatabaseSchemaVersion` (`<= V30`).
4. **Integridade `SHA-256` (`ARTIFACT_TAMPERED`)**: Comparação em tempo constante (`MessageDigest.isEqual`) entre o hash `SHA-256` do manifesto e o artefato baixado.
5. **Assinatura Digital Minisign / Ed25519 (`SIGNATURE_INVALID` / `SIGNING_KEY_UNCONFIGURED`)**:
   - Conforme especificação oficial Tauri v2, utiliza assinaturas Minisign de 4 linhas com chave pública Ed25519 de 42 bytes (`Ed` + 8 bytes KeyId + 32 bytes PubKey) ou 32 bytes brutos.
   - Ferramenta nativa Node.js: `scripts/tauri-signature-tool.mjs` (gera chaves, assina artefatos e verifica assinaturas).
   - A chave privada (`TAURI_SIGNING_PRIVATE_KEY`) permanece exclusivamente nos Secrets protegidos do GitHub Actions e jamais é armazenada no repositório, frontend, binário ou logs.
6. **Proteção de Sessão Crítica (`RESTART_BLOCKED_ACTIVE_SESSION`)**: Se houver operação crítica ou sincronização em andamento, `INSTALL_NOW` recusa reiniciar o aplicativo até a conclusão da tarefa.
7. **Staging Atômico e Rollback Seguro (`INSTALL_FAILED_ROLLED_BACK` / `RECOVER_FAILED_UPDATE`)**: Arquivos de staging são gravados como `.partial` e promovidos atomicamente; falhas de download ou instalação preservam a versão anterior e as configurações locais intactas.

---

## 3. Ferramentas e Utilitários de Atualização (Prompt 23)

### 3.1. Gerador de Manifesto de Release (`scripts/generate-update-manifest.mjs`)
Implementa as 10 regras de governança exigidas:
- Validação SemVer 2.0.0 estrita (`validateSemver`).
- Comparação de versão e bloqueio de downgrade (`compareSemver`).
- Allowlist de canais (`STABLE`, `PREVIEW`, `BETA`).
- Cálculo e incorporação do digest SHA-256.
- Verificação de coerência entre nome do arquivo e versão alvo.
- Descoberta automática e validação do arquivo de assinatura `.sig`.
- Rejeição de URLs sem HTTPS.
- Inclusão de `pub_date` no formato ISO-8601 UTC.

Uso via CLI:
```bash
node scripts/generate-update-manifest.mjs 1.1.0 STABLE path/to/kovian_1.1.0_x64.msi.zip
```

### 3.2. Utilitário Criptográfico Minisign Ed25519 (`scripts/tauri-signature-tool.mjs`)
Implementa geração de pares de chave, assinatura e verificação sem dependências externas:
```bash
# Gerar par de chaves Minisign de teste
node scripts/tauri-signature-tool.mjs generate-key "KOVIAN-TEST-KEY"

# Assinar artefato compilado
node scripts/tauri-signature-tool.mjs sign path/to/installer.zip path/to/private.pem

# Verificar assinatura de artefato
node scripts/tauri-signature-tool.mjs verify path/to/installer.zip path/to/installer.zip.sig path/to/minisign.pub
```

### 3.3. Servidor Privado de Homologação Mock (`scripts/mock-update-server.mjs`)
Servidor HTTP leve para testes automatizados e validação local do fluxo de atualização:
- Rota `/desktop/:channel/latest.json`: entrega manifesto com código `200` (quando versão alvo > atual) ou `204` No Content (quando a versão já está instalada).
- Rota `/simulated-error`: simula erro transitório `500`.
- Rota de pacotes estáticos: serve `.zip` e `.sig` com tipos MIME corretos.

### 3.4. Hook de Segurança do Banco de Dados Pré-Atualização (`scripts/verify-update-db-safety.mjs` e `.ps1`)
Garante que atualizações do desktop não quebrem a persistência local:
1. Valida versão de schema Flyway requerida vs instalada.
2. Rejeita atualizações destrutivas com código `SCHEMA_UPGRADE_REQUIRED` (fail-closed).
3. Dispara backup integral transacional do PostgreSQL (`scripts/backup-kovian-postgres.ps1`).
4. Valida a integridade do backup com SHA-256 (`scripts/verify-kovian-postgres-backup.ps1`).

---

## 4. Interface de Atualização e Governança no Desktop

O painel `AutoUpdateSettingsPanel.tsx` (`src/components/AutoUpdateSettingsPanel.tsx`) está integrado à tela de **Configurações / Gestão** (`data-module="management"`):
- **Identificação Visual**: Badges em tempo real indicando se o sistema está atualizado ou se há nova versão pendente.
- **Matriz de Versões**: Mostra versões do Desktop Windows, Frontend React, Backend Spring Boot, Contrato de API e Schema Flyway.
- **Troca de Canais**: Permite alternar entre **STABLE (Oficial)** e **PREVIEW (Beta)** com aviso contextual de risco.
- **Status Criptográfico**: Exibe se a chave pública Minisign Ed25519 está provisionada e ativa.
- **Ações Interativas**: Botão "Verificar agora", barra de progresso de instalação, e proteção contra reinício com sessão ativa (`criticalSessionInProgress`).
- **Histórico Completo**: Tabela de auditoria exibindo versões anteriores, datas, canais e resultado de cada evento.
- **Aviso de Não-Destrutividade**: Esclarece a política expand-and-contract que protege os dados do Studio RK.

---

## 5. Matriz de Testes Automatizados (`tests/auto-update-engine.test.mjs`)

A suíte cobre 100% dos cenários exigidos:
1. Validação estrita de SemVer e rejeição de formatos malformados.
2. Comparação de versões e bloqueio determinístico de downgrade.
3. Conformidade das 10 regras de governança no gerador de manifesto.
4. Assinatura e verificação Minisign Ed25519 com rejeição de artefato corrompido e assinatura adulterada.
5. Servidor mock com respostas 200, 204, 404 e 500.
6. Política expand-and-contract e geração verificada de backup pré-atualização.
7. Conformidade das classes Java `KovianAutoUpdateService` e `DesktopRuntimeController`.
8. Preservação do status de updater inativo para instalações não provisionadas.
9. Montagem e contrato de visualização do componente `AutoUpdateSettingsPanel`.

## Hardening do Auto Update privado — 2026-11-08

- Versão do desktop alinhada para 1.0.1 em package.json, package-lock.json, src-tauri/Cargo.toml e configurações Tauri.
- Corrigido o contrato de rota do updater: o placeholder Tauri {{target}} já representa windows-x86_64; não se deve concatenar {{arch}} novamente. A rota local passou a usar /api/updates/tauri/{{target}}/{{current_version}}/latest.json?channel=beta.
- O canal BETA/STABLE é enviado por query parameter, pois o plugin Tauri updater não oferece configuração de headers arbitrários no arquivo de configuração utilizado pelo projeto. O controller da API recebe @RequestParam("channel").
- O pipeline de build exporta somente os bundles solicitados, valida sincronismo de versão entre package.json, Cargo e Tauri, assina cada artefato com tauri signer --app-version, e verifica integridade Minisign e a versão no trusted comment.
- Corrigida a assinatura de fallback do ZIP: sem --app-version, o trusted comment não vincula a assinatura à versão anunciada, o que é incompatível com requireSignedVersion.
- O verificador de assinatura agora é version-aware, aceita NSIS, MSI ou ALL, exige os artefatos esperados e verifica somente os ZIPs explicitamente produzidos pelo build.
- NSIS configurado para instalação por usuário (currentUser), mantendo a instalação fora do checkout do repositório. O MSI recebeu UpgradeCode estável para futuras atualizações major.
- Criados slots independentes UPDATER_MANIFEST_PRIVATE_KEY e UPDATER_MANIFEST_PUBLIC_KEY no cofre DPAPI-backed. O signer do Update Center resolve a chave privada do cofre local; o cliente usa a chave pública dedicada antes de recorrer ao slot legado.
- Provisionado localmente um par Ed25519 dedicado ao Update Center no cofre protegido, com teste de assinatura/verificação. A chave privada não foi exibida nem gravada em texto claro.
- A instalação existente D:GitHubKOVIAN permanece intacta. Nenhum banco persistente foi iniciado, migrado ou alterado durante esta etapa.
- Limitação conhecida: a instalação 1.0.0 atualmente instalada foi compilada com updater nativo desabilitado. Ela não consegue receber uma atualização Tauri. É necessário instalar uma versão bootstrap 1.0.1 com updater habilitado em diretório separado; depois disso, o ciclo nativo poderá ser validado com uma versão 1.0.2 em ambiente descartável.
