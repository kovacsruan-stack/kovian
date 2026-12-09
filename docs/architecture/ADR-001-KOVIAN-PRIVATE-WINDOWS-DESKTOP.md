# ADR-001: KOVIAN como Aplicação Desktop Privada para Windows

- **Status**: Aprovado — Implementação base concluída na branch `feat/kovian-private-windows-desktop`
- **Data**: 2026-11-06
- **Decisores**: Proprietário do produto / Arquitetura KOVIAN

## Contexto

O KOVIAN acumulou artefatos de uma direção anterior voltada a SaaS multi-tenant, white-label, cobrança recorrente e operação por navegador. A direção atual do produto mudou: o KOVIAN deve ser um aplicativo privado, de uso individual, focado em Windows, reunindo em uma única aplicação local os domínios de gestão, treinamento, Treinador Ruan IA, financeiro e inteligência artificial.

## Decisão

1. **Não comercializar como SaaS neste momento.**
   - Sem planos comerciais, self-signup, multi-tenant público, white-label ou portal web externo.
2. **Empacotar como aplicativo desktop Windows com Tauri 2.**
   - Reaproveitar a UI existente em React + TypeScript + Vite dentro do WebView2 do Windows.
   - O navegador deixa de ser o cliente operacional principal.
3. **Executar o backend localmente (`127.0.0.1`).**
   - O Spring Boot roda localmente como processo filho gerenciado pelo Tauri (`src-tauri/src/main.rs`) e faz bind exclusivamente em `127.0.0.1:18741` (`application-desktop.yml`).
   - Todas as chamadas entre WebView e API exigem autenticação de sessão local (`DesktopLocalAuthService` + `DesktopLocalAuthenticationFilter`) com token efêmero de 256 bits (`X-Kovian-Desktop-Token`), cabeçalho de cliente (`X-Kovian-Desktop-Client: tauri-v2`), validação de origem e proteção contra replay (`X-Kovian-Desktop-Timestamp` + `X-Kovian-Desktop-Nonce`).
4. **Consolidar dados em banco canônico local PostgreSQL + Flyway (`V1`–`V29`).**
   - Mantido PostgreSQL 16 + Flyway para preservar integralmente as 29 migrações, triggers de auditoria imutável, constraints financeiras e políticas RLS (`kovian.tenant_id`).
   - Migração futura para SQLite permanece apenas como hipótese condicionada a auditoria completa de equivalência SQL.
5. **Adotar IA híbrida (`HybridAiRouterService`).**
   - Suporte a provedor online configurável (`ONLINE_GEMINI`), modelo local em loopback (`LOCAL_RUNTIME`, ex.: Ollama em `127.0.0.1:11434`) e fallback determinístico de periodização (`GOVERNED_DETERMINISTIC`).
   - Redação automática de PII, bloqueio de escopo médico e exigência de confirmação humana antes de ativar qualquer treino (`chk_trainer_workout_active_requires_confirmation`).
6. **Proteger credenciais localmente (`WindowsDpapiCredentialVault`).**
   - Chaves de IA, tokens MFIT e chaves de backup ficam armazenados criptografados com **AES-256-GCM** no diretório de dados locais do usuário (`%LOCALAPPDATA%\KOVIAN\vault`), nunca em código-fonte, `.env` versionado ou `localStorage`.
7. **Backup local + nuvem criptografada (`scripts/backup-kovian-postgres.ps1`).**
   - Backups locais em formato `pg_dump --format=custom` acompanhados de manifesto com `schemaVersion` e `sha256`, mais cópia opcional criptografada client-side com **AES-256-CBC + PBKDF2-SHA256** (`.dump.aes256`) antes de sincronização com nuvem.
8. **Atualizações automáticas assinadas.**
   - O updater do Tauri 2 permanece desativado até o provisionamento externo de chaves assinadas.
9. **MFIT como provedor externo governado (`MfitIntegrationAdapterService`).**
   - O MFIT permanece desacoplado do domínio canônico do KOVIAN, exigindo fluxo `PREVIEWED` -> aprovação humana -> `APPROVED_PENDING_TRANSPORT` com chave de idempotência.
