# KOVIAN 2.0 — Diretrizes de Segurança, Identidade e Proteção de Dados

- **Documento Oficial**: `docs/SECURITY.md`
- **Data**: 2026-11-08
- **Classificação**: Manual de Segurança e Hardening (Studio RK — Prompt 30 Consolidação)
- **Normas de Referência**: OWASP Top 10 Desktop/API, LGPD (Lei 13.709/2018), CIS Benchmarks

---

## 1. Superfície de Ataque e Controles por Camada

| Camada / Superfície | Vetor de Ameaça | Controles Obrigatórios Implementados |
|---|---|---|
| **Comunicação Loopback (Tauri <-> API)** | Acesso não autorizado por processos locais maliciosos | `DesktopLocalAuthenticationFilter` impõe socket loopback estrito (`127.0.0.1` ou `::1`), token efêmero de 256 bits gerado por CSPRNG (`KOVIAN_DESKTOP_SESSION_TOKEN`), validação estritamente obrigatória de `Origin`, comparação em tempo constante (`MessageDigest.isEqual`) e proteção contra replay baseada em `X-Kovian-Desktop-Nonce` e `X-Kovian-Desktop-Timestamp` com janela de tolerância de 60s e tolerância máxima a futuro de 5s. Cabeçalhos ausentes são rejeitados com `403 Forbidden`. |
| **Cofre de Credenciais Local** | Leitura de tokens MFIT, IA ou senhas de banco e backup em disco | `WindowsDpapiCredentialVault` protege a chave mestra utilizando **Windows DPAPI real** (`[Security.Cryptography.ProtectedData]::Protect` no escopo `CurrentUser`). Segredos são cifrados individualmente com `AES-256-GCM` com salt e nonce únicos de 96 bits. O cofre opera em modo **fail-closed** (recusa fallback se DPAPI corrompido) e zera buffers em memória. No boot do backend, `DesktopVaultEnvironmentPostProcessor` (Spring Boot SPI) injeta a senha do banco antes do `DataSource` inicializar. |
| **Banco de Dados & Multi-Tenancy** | Acesso indevido a registros fora do workspace do Studio RK | Tríplice barreira ativa: `TenantAccessService.resolveActiveMembership` na camada de aplicação + `TenantTransactionExecutor` aplicando `SET LOCAL ROLE kovian_runtime` (role desprivilegiada com `NOBYPASSRLS` e `NOSUPERUSER`) + `FORCE ROW LEVEL SECURITY` ativo em 100% das 68 tabelas públicas de negócio no PostgreSQL (Migration Flyway `V33`). |
| **Injeção de Código e SQL Injection** | Manipulação de consultas de banco | 100% das operações de banco utilizam `JdbcTemplate` com parâmetros indexados (`?`). Nenhuma concatenação dinâmica de strings de entrada do usuário é permitida. |
| **Injeção de Fórmulas em CSV** | Execução de comandos maliciosos no Excel ao abrir relatórios | O exportador CSV sanitiza strings que iniciam com `=`, `+`, `-`, `@` ou caracteres de controle, prefixando com apóstrofo e encapsulando em aspas com codificação UTF-8 com BOM. |
| **Privacidade e LGPD na IA** | Vazamento de dados de alunos para modelos externos em nuvem | `HybridAiRouterService.redactPii` executa regex de alta sensibilidade para mascarar CPFs (`\d{3}\.\d{3}\.\d{3}-\d{2}`), e-mails e telefones antes de enviar prompts a provedores em nuvem. |
| **Prompt Injection** | Tentativas de desviar guardrails ou burlar o escopo do Treinador Ruan | O roteador de IA detecta e bloqueia padrões adversários como `ignore previous instructions`, `system prompt override` e pedidos de prescrição de medicamentos controlados. |
| **Integridade de Atualizações** | Distribuição de binários adulterados (Man-in-the-Middle) | `KovianAutoUpdateService` exige transporte `HTTPS`, validação de hash `SHA-256` em tempo constante e assinatura criptográfica `Ed25519` com chave pública do cofre DPAPI, bloqueando versões anteriores (`DOWNGRADE_BLOCKED`). Na primeira instalação do Studio RK, o motor é mantido desativado por desenho (`PRIVATE_FIRST_INSTALL`). |
| **Supervisão Host Desktop** | Falha de inicialização por dependências inativas | `src-tauri/src/main.rs` supervisiona ativamente o socket `127.0.0.1:5434`, acionando `start-desktop-postgres.ps1` automaticamente com diagnóstico estruturado e polling seguro de prontidão. |

---

## 2. Autenticação Local e Proteção contra Replay

O serviço `DesktopLocalAuthService.java` impõe os seguintes cabeçalhos **estritamente obrigatórios** em requisições locais:
- `Origin: <origem-confiável>` (`http://localhost:*`, `http://127.0.0.1:*`, `tauri://localhost`, `https://tauri.localhost`)
- `X-Kovian-Desktop-Client: tauri-v2`
- `X-Kovian-Desktop-Token: <token-256-bits>`
- `X-Kovian-Desktop-Timestamp: <epoch-seconds>` (janela de expiração de 60s no passado; tolerância máxima a futuro de 5s)
- `X-Kovian-Desktop-Nonce: <uuid-v4-ou-token-16-64-chars>` (anti-replay cache)

```java
// Validação em tempo constante contra timing attacks
byte[] expectedTokenDigest = MessageDigest.getInstance("SHA-256").digest(configuredTokenBytes);
byte[] providedDigest = MessageDigest.getInstance("SHA-256").digest(providedToken.getBytes(StandardCharsets.UTF_8));
if (!MessageDigest.isEqual(expectedTokenDigest, providedDigest)) {
    throw new AccessDeniedException("Invalid desktop session token");
}
```

Nonces já utilizados são armazenados em um cache em memória com expiração vinculada à janela de tolerância de 60 segundos; nonces duplicados são rejeitados com `403 Forbidden` (`Replayed desktop request nonce rejected`).

---

## 3. Gestão Segura de Segredos via Windows DPAPI

- **Local de Armazenamento**: `%LOCALAPPDATA%\KOVIAN\vault\`
- **Arquivo da Chave Mestra**: `master.key.dpapi` (prefixado com `DPAPI:CURRENT_USER:`)
- **Arquivos de Segredos**: `<slot>.enc` (cifrados com `ENC:AES256GCM:<iv>:<ciphertext>:<tag>`)
- **Slots Oficiais Homologados**:
  1. `DATABASE_PASSWORD`: Credencial do banco PostgreSQL local, injetada no boot do Spring Boot via `DesktopVaultEnvironmentPostProcessor`.
  2. `MFIT_ACCESS_TOKEN`: Token de integração externa servidor-a-servidor MFIT.
  3. `AI_ONLINE_API_KEY`: Chave de API para Gemini Pro / OpenAI.
  4. `BACKUP_ENCRYPTION_KEY`: Chave mestra de criptografia autenticada para backups `KVN2`.
  5. `UPDATER_PUBLIC_KEY`: Chave pública Ed25519 para verificação de atualizações desktop.
- **Fail-Closed**: Caso o arquivo `master.key.dpapi` não possa ser descriptografado pela DPAPI do Windows, o sistema gera erro crítico e **recusa** fallback para texto puro ou criação de chave insegura.

---

## 4. Política de Backups Criptografados (`KVN2`)

Os backups utilizam criptografia autenticada no padrão `KVN2`:
- **Derivação de Chave**: `PBKDF2-HMAC-SHA256` com 100.000 iterações e salt aleatório de 16 bytes.
- **Cifra**: `AES-256-GCM` com nonce de 12 bytes e tag de autenticação de 16 bytes.
- **Escrita Atômica**: Os arquivos são gerados com sufixo `.partial` e promovidos atomicamente apenas após o cálculo e validação do SHA-256. Arquivos truncados (`< 48 bytes`) ou `.partial` são sumariamente rejeitados.

---

## 5. Auditoria Imutável de Eventos

Todos os eventos de segurança e ações críticas são persistidos na tabela `tenant_audit_events`:
- Cada linha contém `tenant_id`, `actor_membership_id`, `action`, `resource_type`, `resource_id` (tipo `UUID`), `metadata` (`JSONB`) e `created_at`.
- Triggers de integridade com `SET search_path = pg_catalog, public` bloqueiam qualquer mutação (`UPDATE` ou `DELETE`) em registros de auditoria existentes.
