# Kovian + Treinador Ruan IA (Private Windows Desktop)

Aplicação desktop privada para Windows 10/11, de uso individual (single-owner), integrando nativamente o **Treinador Ruan IA**, gestão operacional do Studio, CRM de alunos, agenda, financeiro contábil, roteador híbrido de IA e adaptador governado para **MFIT Personal**.

## Arquitetura Consolidada ([ADR-001](docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md))

- **Shell Desktop**: **Tauri 2 (WebView2)** empacotando a interface **React + TypeScript + Vite**.
- **Backend Local**: **Spring Boot 3.5 / Java 21** restrito estritamente a loopback (`127.0.0.1:18741`), gerenciado pelo ciclo de vida do processo Tauri (`src-tauri/src/main.rs`).
- **Autenticação Local e Segurança**:
  - Handshake local com token efêmero de sessão de 256 bits (`X-Kovian-Desktop-Token`), validação de cliente (`X-Kovian-Desktop-Client: tauri-v2`), verificação de origem loopback/Tauri e proteção contra replay (`X-Kovian-Desktop-Timestamp` + `X-Kovian-Desktop-Nonce`).
  - Cofre local de credenciais (`WindowsDpapiCredentialVault`) com criptografia autenticada **AES-256-GCM** em `%LOCALAPPDATA%\KOVIAN\vault`, sem jamais expor segredos em texto puro, `localStorage` ou logs.
- **Banco de Dados Canônico**: **PostgreSQL 16 + Flyway (`V1`–`V38`)** com `kovian_app` sem `SUPERUSER`/`BYPASSRLS`, role transacional `kovian_runtime` e `FORCE ROW LEVEL SECURITY` nas tabelas públicas de aplicação.
- **Módulo Nativo Treinador Ruan IA (`com.kovian.api.trainer` + `TrainerModulePanel.tsx`)**:
  - Gestão de perfis esportivos de alunos (`trainer_student_profiles`);
  - Prescrição de treinos, divisões (`A/B/C/Full/Upper-Lower`) e periodização (`trainer_workout_plans`), com invariante de banco exigindo confirmação humana (`chk_trainer_workout_active_requires_confirmation`) antes de ativar qualquer treino;
  - Histórico de sessões executadas, RPE e volume de carga (`trainer_session_logs`);
  - Avaliações físicas e antropometria (`trainer_physical_assessments`);
  - **Roteador Híbrido de IA (`HybridAiRouterService`)**: suporte a provedor online (`Gemini`), runtime local em loopback (`Ollama`) e motor determinístico de periodização, com redação automática de PII e bloqueio de diagnósticos médicos;
  - **Camada Desacoplada MFIT (`MfitIntegrationAdapterService`)**: catálogo auditado de 18 capacidades + livro-razão de operações governadas (`PREVIEWED` -> aprovação humana -> `APPROVED_PENDING_TRANSPORT`) com chave de idempotência obrigatória.

## Como Executar e Validar

### 1. Instalar dependências e validar Frontend + Contratos Node
```powershell
npm ci
npm run check
node scripts/validate-platform-contracts.mjs
```

### 2. Executar suíte de testes do Backend (Java 21 / Maven)
```powershell
.\apps\api\mvnw.cmd -f .\apps\api\pom.xml -B -ntp test
```

### 3. Executar suíte de integração PostgreSQL 16 descartável (requer Docker Desktop ativo)
```powershell
powershell -ExecutionPolicy Bypass -File scripts/run-postgres-integration.ps1
```
O script usa um container PostgreSQL descartável, executa `mvn clean verify`, aplica as migrations V1–V38 e valida cobertura FORCE RLS, privilégios das roles e governança do Update Center. Ele não usa nem migra os bancos persistentes.

### 4. Gerar e verificar os instaladores Windows
```powershell
npm run build:windows:installer
npm run verify:windows:installer
```
Os artefatos são armazenados em `artifacts/installers/`, fora de `dist/` (que o Vite recria a cada build). A verificação extrai MSI/NSIS em diretórios temporários e testa o JAR instalado contra PostgreSQL descartável. Os pacotes locais atuais são privados e sem Authenticode; não devem ser distribuídos publicamente.

### 5. Desenvolvimento Local (Loopback `127.0.0.1`)
```powershell
npm run dev
```
Acesse em `http://127.0.0.1:3000`. Consulte o manual completo de operação desktop, cofre de credenciais, backup criptografado e build Windows em [desktop/README.md](desktop/README.md).
