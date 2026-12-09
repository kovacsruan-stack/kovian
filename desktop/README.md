# KOVIAN Desktop (Windows 10/11 — Tauri 2)

Este diretório documenta o shell desktop privado para Windows do **KOVIAN + Treinador Ruan IA** baseado em **Tauri 2 (WebView2)**, backend local **Spring Boot (Java 21)** em loopback (`127.0.0.1`) e banco canônico **PostgreSQL 16 + Flyway (V1–V42 no repositório)**. A versão efetivamente aplicada deve ser conferida no banco local antes de qualquer operação; o código de migrations não autoriza sua execução automática.

---

## 1. Arquitetura e Ciclo de Vida do Processo Local

- **Shell Nativo (`src-tauri/src/main.rs`)**:
  - Gera um token efêmero de sessão de alta entropia (`KOVIAN_DESKTOP_SESSION_TOKEN`, 256 bits) na inicialização.
  - Verifica disponibilidade da porta loopback (`127.0.0.1:18741`, configurável via `KOVIAN_DESKTOP_API_PORT`).
  - Inicia o processo filho do backend Spring Boot com `--spring.profiles.active=desktop` e `SERVER_ADDRESS=127.0.0.1`, injetando o token por variável de ambiente do processo (sem expor em linha de comando ou `localStorage`).
  - Expõe comandos IPC Tauri (`desktop_bootstrap_session` e `desktop_backend_health`) para entregar o token efêmero em memória à WebView2 (`src/lib/desktopBridge.ts`).
  - No evento `RunEvent::Exit`, encerra o processo filho Java de forma limpa e registra o encerramento em `%LOCALAPPDATA%\KOVIAN\logs\kovian-desktop-backend.log`.

---

## 2. Segurança Local e Cofre de Credenciais

- **Autenticação Local Desktop (`DesktopLocalAuthService` + `DesktopLocalAuthenticationFilter`)**:
  - Rejeita qualquer socket de origem fora de loopback (`127.0.0.1` / `::1`).
  - Exige `X-Kovian-Desktop-Client: tauri-v2` e valida o cabeçalho `Origin` contra origens permitidas (`http://127.0.0.1:3000`, `tauri://localhost`, `https://tauri.localhost`).
  - Valida `X-Kovian-Desktop-Token` em tempo constante (`MessageDigest.isEqual` com SHA-256).
  - Protege contra replay com janela de ±5 minutos (`X-Kovian-Desktop-Timestamp` + `X-Kovian-Desktop-Nonce`).
- **Cofre Local de Credenciais (`WindowsDpapiCredentialVault`)**:
  - Armazena segredos criptografados com **AES-256-GCM** e autenticação de metadados (AAD) em `%LOCALAPPDATA%\KOVIAN\vault\credentials.vault.json`.
  - Slots suportados:
    - `MFIT_ACCESS_TOKEN`
    - `AI_ONLINE_API_KEY`
    - `BACKUP_ENCRYPTION_KEY`
    - `UPDATER_PUBLIC_KEY`
    - `UPDATER_MANIFEST_PRIVATE_KEY`
    - `UPDATER_MANIFEST_PUBLIC_KEY`
    - `CLOUD_SYNC_API_TOKEN`
    - `DATABASE_PASSWORD`
    - `DATABASE_APP_PASSWORD`
  - Endpoints locais protegidos (`/api/desktop/runtime/credentials`): permitem cadastrar, rotacionar e revogar segredos retornando apenas metadados mascarados (`fingerprint`, `rotationCount`, `updatedAt`), **nunca** retornando o segredo em texto puro.

---

## 3. Configuração do Provedor de IA Híbrido e MFIT

- **Roteador Híbrido de IA (`HybridAiRouterService`)**:
  - Suporta três camadas:
    1. `ONLINE_GEMINI`: provedor online configurável (`kovian.gemini.*` ou slot `AI_ONLINE_API_KEY` no cofre local);
    2. `LOCAL_RUNTIME`: modelo local compatível em loopback (`KOVIAN_LOCAL_AI_ENDPOINT=http://127.0.0.1:11434/api/generate`, ex.: Ollama);
    3. `GOVERNED_DETERMINISTIC`: motor determinístico de periodização quando offline ou sem provedor externo ativo.
  - Redige automaticamente CPF, cartões, e-mails e telefones antes de qualquer envio externo.
  - Bloqueia solicitações de diagnóstico médico ou prescrição farmacológica.
  - Toda prescrição de treino gerada nasce como `DRAFT` (`human_confirmed = false`) e exige confirmação humana explícita (`POST /api/tenants/{tenantSlug}/trainer/workouts/{workoutId}/confirm`) antes de se tornar `ACTIVE`.
- **Integração Governada MFIT (`MfitIntegrationAdapterService`)**:
  - Nunca reutiliza sessão do conector ChatGPT.
  - Exige registro de `Preview` (`PREVIEWED`) com chave de idempotência antes de qualquer confirmação humana (`APPROVED_PENDING_TRANSPORT`).

---

## 4. Backup Local e Cópia Criptografada para Nuvem

- **Criar backup local + cópia criptografada AES-256 (client-side)**:
  ```powershell
  $env:KOVIAN_BACKUP_ENCRYPTION_KEY = "<sua-chave-forte-minimo-16-caracteres>"
  powershell -ExecutionPolicy Bypass -File scripts/backup-kovian-postgres.ps1 `
    -ContainerName kovian-postgres `
    -Database kovian `
    -Username kovian `
    -OutputDirectory D:\Backups\KOVIAN\local `
    -EncryptedCloudOutputDirectory D:\Backups\KOVIAN\cloud-encrypted
  ```
- **Verificar integridade SHA-256, versão Flyway e restauração isolada**:
  ```powershell
  powershell -ExecutionPolicy Bypass -File scripts/verify-kovian-postgres-backup.ps1 `
    -BackupPath D:\Backups\KOVIAN\local\kovian-postgres-<timestamp>.dump `
    -ManifestPath D:\Backups\KOVIAN\local\kovian-postgres-<timestamp>.manifest.json
  ```

---

## 5. Build do Instalador Windows e Auto-Update Assinado

### Pré-requisitos
- Windows 10/11 x64
- Node.js 22+
- JDK 21 LTS
- Rust stable (`x86_64-pc-windows-msvc`) + Microsoft C++ Build Tools + WebView2 Runtime

### Comandos de Build
```powershell
npm ci
npm run check
.\apps\api\mvnw.cmd -f .\apps\api\pom.xml -B -ntp package -DskipTests
npx @tauri-apps/cli@^2 build
```

### Política de Assinatura e Auto-Update
- O updater do Tauri 2 **permanece desabilitado por padrão** (`plugins.updater.active` ausente em `src-tauri/tauri.conf.json`) até que o par de chaves de assinatura seja gerado fora do repositório (`npx @tauri-apps/cli signer generate`) e a chave privada seja guardada exclusivamente no cofre seguro do proprietário / GitHub Actions Secrets. Nunca versione chaves privadas no Git.
