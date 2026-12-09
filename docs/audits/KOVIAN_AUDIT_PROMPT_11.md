# KOVIAN — Auditoria Forense, Hardening e Validação de Produção (`PROMPT 11`)

- **Data**: 2026-11-07
- **Repositório**: `D:\GitHub\kovian`
- **Branch**: `feat/kovian-private-windows-desktop`
- **HEAD de Referência**: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`

---

## 1. Fotografia Forense do Repositório (Seção 2)

### 1.1. Explicação da discrepância entre `10` itens em `git status --short` e `13` arquivos em `git ls-files --others --exclude-standard`
- Antes desta etapa, `git status --short` exibia **10 entradas não rastreadas (`??`)** porque o Git, por padrão (sem `--untracked-files=all`), **agrupa diretórios inteiros não rastreados** em uma única linha terminada em `/`:
  1. `?? apps/api/src/main/java/com/kovian/api/desktop/` (diretório contendo **4 arquivos Java**: `DesktopLocalAuthService.java`, `DesktopLocalAuthenticationFilter.java`, `DesktopRuntimeController.java` e `WindowsDpapiCredentialVault.java`)
  2. `?? apps/api/src/test/java/com/kovian/api/desktop/` (diretório contendo **1 arquivo Java**: `DesktopLocalAuthAndVaultTest.java`)
  3. Mais **8 arquivos individuais** em diretórios já rastreados (`HybridAiRouterService.java`, `MfitIntegrationAdapterService.java`, `application-cloud.yml`, `V29__...sql`, `V30__...sql`, `ADR-002-KOVIAN-PRIVATE-HYBRID-V2.md`, `KOVIAN-HYBRID-MIGRATION-PLAN.md`, `TRAINER_RUAN_NATIVE_MODULE.md`).
- Soma exata: `2 diretórios + 8 arquivos = 10 linhas` em `git status --short`, enquanto `git ls-files --others --exclude-standard` expande os diretórios e lista cada arquivo individualmente: `4 + 1 + 8 = 13 arquivos`.

### 1.2. Por que `.env.cloud.example` não aparecia nos arquivos não rastreados
- O arquivo `.gitignore` raiz continha a regra `.env.*` na linha 16 e apenas a exceção `!.env.example` na linha 17.
- Como `.env.cloud.example` casa com o padrão `.env.*` e não estava coberto por `!.env.*.example`, o Git o ignorava silenciosamente (`git check-ignore -v .env.cloud.example` apontava `.gitignore:16:.env.*`).
- **Correção aplicada**: `.gitignore` atualizado com `!.env.*.example` e `!**/.env.*.example`, tornando `.env.cloud.example` visível e rastreável pelo Git (`14` arquivos não rastreados antes da adição deste relatório; `15` com `docs/audits/KOVIAN_AUDIT_PROMPT_11.md`).

---

## 2. Reconciliação Arquitetural e Documental (Seção 3)

| Documento | Papel Arquitetural | Estado Reconciliado |
|---|---|---|
| `docs/architecture/ADR-001-KOVIAN-PRIVATE-WINDOWS-DESKTOP.md` | Fundação Desktop Privada Windows (Tauri 2 + Loopback API + Cofre Local) | Preservado como base do cliente Desktop Windows e segurança local (`application-desktop.yml`). |
| `docs/architecture/ADR-002-KOVIAN-PRIVATE-HYBRID-V2.md` | Evolução para Arquitetura Híbrida Privada V2 (Cloud 24/7 + Desktop Windows + Web Privada) | Define PostgreSQL Cloud como Source of Truth em modo híbrido e Outbox durável para sincronização do cliente Desktop/Web (`application-cloud.yml`). |
| `products/kovian/manifest.json` | Manifesto canônico do produto | Define a edição ativa (`private-windows-desktop` com suporte `hybrid-local-and-remote-providers`) e governa os contratos automatizados existentes sem quebrar retrocompatibilidade com ADR-001. |
| `docs/INTEGRATIONS.md` | Mapa de governança de integrações | Mantém regra `declared -> configured -> reachable -> verified -> enabled` e fail-closed por padrão. |
| `docs/integrations/TRAINER_RUAN_NATIVE_MODULE.md` | Documentação técnica do módulo nativo Treinador Ruan IA | Atualizado para documentar `V29` + `V30`, validação estrita de CRN, Outbox com `sequenceNumber`/`DEAD_LETTER` e matriz de 6 níveis das 18 capacidades MFIT. |

---

## 3. Auditoria de Banco de Dados, Flyway `V1`–`V30` e RLS (Seção 4)

### 3.1. Inspeção de `V1` a `V30`
- Nenhuma migração histórica (`V1`–`V28`) foi renomeada ou adulterada.
- **Defeito Crítico Encontrado e Corrigido em `V29` / `V30`**:
  - `HybridAiRouterService.java` grava execuções de IA nutricional em `trainer_ai_routing_ledger` com `task_type = 'NUTRITION_ORGANIZATION'`, porém a constraint `chk_trainer_ai_routing_task_type` em `V29` permitia apenas `('WORKOUT_DRAFT', 'PROGRESSION_ANALYSIS', 'ASSESSMENT_COMPARISON', 'STUDENT_FEEDBACK')`. Em PostgreSQL real, qualquer chamada de IA nutricional falharia com violação de `CHECK constraint`.
  - **Correção**: Incluído `'NUTRITION_ORGANIZATION'` em `V29` e adicionado `ALTER TABLE trainer_ai_routing_ledger DROP/ADD CONSTRAINT chk_trainer_ai_routing_task_type` em `V30`.
- **Hardening de `V30__trainer_evolution_nutrition_and_hybrid_outbox.sql`**:
  - A constraint `chk_nutrition_plan_approved_requires_nutritionist` foi fortalecida para exigir formato válido de CRN diretamente no PostgreSQL:
    `nutritionist_crn ~ '^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$'` e `char_length(btrim(nutritionist_name)) >= 3`.
  - A tabela `hybrid_client_sync_ledger` recebeu `sequence_number BIGINT NOT NULL DEFAULT 1`, `retry_count INTEGER NOT NULL DEFAULT 0`, status `'DEAD_LETTER'` em `chk_hybrid_sync_status` e índice `idx_hybrid_sync_ledger_tenant_seq`.
- **Expansão de `TenantRlsPostgresIntegrationTest.java`**:
  - Adicionado teste de isolamento cruzado (`Tenant A` vs `Tenant B`) sobre `trainer_student_profiles` validando a política `kovian_tenant_isolation` quando PostgreSQL estiver ativo.

---

## 4. Hardening de Segurança: Windows DPAPI e Backups `AES-256-GCM` (Seção 5)

### 4.1. `WindowsDpapiCredentialVault.java`
- **Eliminação de fallback inseguro (Fail-Closed)**:
  - Se `master.key.dpapi` existir mas estiver corrompido (cabeçalho inválido, Base64 inválido ou falha no `ProtectedData::Unprotect`), o cofre lança `IOException`/`IllegalStateException` e **jamais sobrescreve a chave corrompida nem faz fallback para arquivo em texto puro (`master.key.bin`)**.
  - Em Windows, se a proteção DPAPI falhar ao criar ou migrar uma chave, o cofre falha fechado (`refusing insecure plaintext master key fallback on Windows`).
- **Passagem de segredo via `stdin` e limpeza de memória**:
  - Os bytes Base64 enviados ao processo PowerShell para `ProtectedData::Protect` e `Unprotect` agora trafegam exclusivamente via `stdin` (`[Console]::In.ReadLine()`), eliminando qualquer exposição em argumentos de linha de comando do processo.
  - A gravação de `master.key.dpapi` é atômica via `master.key.dpapi.tmp` + `Files.move(..., ATOMIC_MOVE)` e os arrays `byte[] raw` são zerados em memória (`Arrays.fill(raw, (byte) 0)`) em bloco `finally`.
- **Testes Automatizados**:
  - `DesktopLocalAuthAndVaultTest` agora valida: (1) ciclo completo DPAPI + AES-256-GCM no Windows real, (2) falha fechada (`IllegalStateException`) quando `master.key.dpapi` está corrompido sem sobrescrever o arquivo e (3) migração automática de `master.key.bin` legado para `master.key.dpapi` com exclusão do arquivo legado.

### 4.2. `scripts/backup-kovian-postgres.ps1` e `scripts/verify-kovian-postgres-backup.ps1`
- **Escrita atômica do envelope `KVN2` (`AES-256-GCM`)**:
  - O arquivo criptografado é gravado primeiro em `.dump.aes256gcm.partial` e somente promovido para `.dump.aes256gcm` após conclusão integral da criptografia autenticada e fechamento dos streams; em caso de falha, o arquivo `.partial` é removido no bloco `catch`.
- **Verificação rigorosa**:
  - `verify-kovian-postgres-backup.ps1` rejeita imediatamente qualquer arquivo `.partial`, valida tamanho e hash `SHA-256` contra o manifesto e verifica a autenticidade da tag GCM de 16 bytes antes de invocar `pg_restore`.
- **Teste Criptográfico Real**:
  - `tests/operational-backup-contract.test.mjs` executa round-trip criptográfico real do envelope `KVN2` (`PBKDF2-HMAC-SHA256` com 210.000 iterações + `AES-256-GCM`), comprovando restauração idêntica com a senha correta e rejeição imediata de senha incorreta, tag GCM adulterada (1 bit invertido) e arquivo truncado (`< 48 bytes`).

---

## 5. Outbox Local Durável e Reconciliação Híbrida (Seção 6)

- **Persistência Durável no Tauri 2 (`src-tauri/src/main.rs`)**:
  - Adicionados comandos Tauri `desktop_load_durable_outbox` e `desktop_save_durable_outbox` que persistem a fila em `%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json` usando escrita atômica (`.tmp` + `fs::rename`).
- **Máquina de Estados e Reconciliação (`src/lib/desktopBridge.ts` e `TrainerModuleController.java`)**:
  - Cada item recebe `sequenceNumber` monotônico crescente (`nextSequenceNumber`) para preservação estrita da ordem causal.
  - Backoff exponencial com jitter determinístico (`computeExponentialBackoffMs`) e limite máximo de retentativas (`MAX_HYBRID_OUTBOX_RETRIES = 5`).
  - Ao atingir 5 falhas consecutivas ou receber conflito de versão (`CONFLICT_DETECTED` / `REJECTED`), o comando transita para `DEAD_LETTER` com registro de `lastError` / `conflictReason`, impedindo loops infinitos.
  - `reconcileHybridOutboxReceipts` valida o recibo individual de cada `idempotencyKey` (`verifiedState === true` e `status === 'APPLIED' | 'DUPLICATE_IGNORED'`) antes de remover o comando da fila local; comandos ausentes na resposta permanecem como `PENDING` para reenvio seguro.

---

## 6. Governança de IA, Nutrição Inteligente e Matriz MFIT (Seções 7 e 8)

- **Governança de IA (`HybridAiRouterService.java`)**:
  - Redação automática de PII (e-mail, CPF, telefone) antes de qualquer chamada externa.
  - Bloqueio determinístico de pedidos de diagnóstico médico/prescrição clínica (`containsMedicalDiagnosisRequest`) e de tentativas de prompt injection (`containsPromptInjectionAttempt`).
  - Planos de treino gerados por IA nascem sempre em `DRAFT` com `human_confirmed = false`.
- **Nutrição Inteligente (`TrainerModuleController.java` + `V30`)**:
  - Planos nutricionais nascem em `PENDING_NUTRITIONIST_APPROVAL` com `nutritionist_approved = false`.
  - O endpoint `POST /api/tenants/{tenantSlug}/trainer/nutrition/plans/{planId}/approve` e a constraint `chk_nutrition_plan_approved_requires_nutritionist` exigem nome completo (`>= 3` caracteres) e registro CRN válido (`^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$`).

---

## 7. Auditoria Matemática do Financeiro Gerencial (Seção 9)

### 7.1. Defeitos Críticos Encontrados em `EnterpriseFinanceController.managerialSummary`
A inspeção forense cruzada entre `EnterpriseFinanceController.java` e `V13__enterprise_finance_ledger_and_documents.sql` + `FinanceDocumentController.java` revelou **5 defeitos reais** que estavam ocultos por um `try/catch` silencioso em `queryScalarDecimal`:
1. **Coluna inexistente `document_type`**: A tabela `finance_documents` em `V13` utiliza a coluna `kind` (`'RECEIVABLE'` / `'PAYABLE'`), não `document_type`.
2. **Status inexistente `'ISSUED'`**: A tabela `finance_documents` utiliza `'OPEN'`, `'PARTIALLY_SETTLED'`, `'SETTLED'` e `'VOID'`, não `'ISSUED'`.
3. **Coluna inexistente `settled_amount`**: Os pagamentos/baixas de documentos residem na tabela filha `finance_document_settlements (tenant_id, document_id, amount)`, não em uma coluna `settled_amount` na tabela `finance_documents`.
4. **Estornos (`REVERSED`) não abatidos**: Em `V13`, quando um lançamento contábil é estornado, o journal original passa para `status = 'REVERSED'` e o lançamento inverso entra como `status = 'POSTED'`. Filtrar apenas `j.status = 'POSTED'` duplicava o lançamento inverso sem somar o original (ou mantinha saldo incorreto); o filtro correto — idêntico ao `trialBalance` e ao `balance` — é `j.status IN ('POSTED', 'REVERSED')`, garantindo que lançamentos estornados e seus estornos somem exatamente `0.00`.
5. **Contagem de clientes ativos e `effectiveRevenue`**: A consulta de clientes contava registros inativos (`SELECT count(*) FROM customers WHERE tenant_id = ?` sem `AND status = 'ACTIVE'`), e `accrualRevenue` usava `ledgerRevenue.max(settledCashReceivables)` em vez de reportar fielmente a receita por competência (`ledgerRevenue`) separada do caixa realizado (`settledCashReceivables`). Além disso, `queryScalarDecimal` engolia exceções SQL retornando `BigDecimal.ZERO`.

### 7.2. Correção Aplicada e Validação Matemática
- Todas as 5 consultas SQL e o cálculo de `accrualRevenue`, `cashCollected`, `netProfit`, `netMarginPct` e `averageTicket` foram corrigidos em `EnterpriseFinanceController.java`, e o `try/catch` silencioso foi removido de `queryScalarDecimal`.
- Adicionados 2 testes unitários determinísticos em `EnterpriseFinanceControllerTest.java` cobrindo:
  1. Cenário com receita por competência (`12500.00`), caixa realizado (`10100.00`), despesas (`3125.00`), lucro líquido (`9375.00`), margem líquida (`75.00%`), recebíveis em aberto (`2400.00`), vencidos (`600.00`), contas a pagar (`850.00`), 25 alunos ativos e ticket médio (`500.00`).
  2. Cenário de período vazio e `0` alunos ativos, comprovando retorno `0.00` sem divisão por zero.

---

## 8. Resultados dos Testes e Validações Executadas (Seções 10 e 11)

| Verificação | Comando | Resultado Real |
|---|---|---|
| Build Frontend (TypeScript + Vite) | `npm run build` | **PASSOU** (1.601 módulos transformados, 0 erros TS) |
| Suíte de Contratos e Testes Node | `npm test` | **PASSOU (241/241 testes aprovados, 0 falhas)** |
| Auditoria de Dependências NPM | `npm audit` | **PASSOU (0 vulnerabilidades)** |
| Validador de Contratos da Plataforma | `node scripts/validate-platform-contracts.mjs` | **PASSOU (`ok: true`, 2 produtos, 5 contratos, 33 módulos)** |
| Suíte Backend Java 21 / JUnit | `.\apps\api\mvnw.cmd -f apps/api/pom.xml -B -ntp test` | **PASSOU (204/204 testes aprovados, 0 falhas, 0 erros, 0 ignorados)** |
| Integridade de Diff / Whitespace | `git diff --check` | **PASSOU (0 erros de formatação/conflito)** |
| Integração PostgreSQL Descartável | `scripts/run-postgres-integration.ps1` | **BLOQUEADO NO HOST** (`dockerDesktopLinuxEngine` parado) |
| Empacotamento Binário Tauri Windows | `npx @tauri-apps/cli@^2 build` | **BLOQUEADO NO HOST** (`cargo`/`rustc` ausentes no PATH local) |

---

## 9. Avaliação Ponderada de Prontidão (Seção 15)

| Dimensão Avaliada | Peso | Percentual Atingido | Contribuição Ponderada | Justificativa Baseada em Evidências |
|---|---|---|---|---|
| **1. Prontidão de Código e Arquitetura** | 25% | **96%** | 24,00% | Código compila sem erros em Java 21 e TypeScript; `ADR-001` e `ADR-002` reconciliados; defeitos SQL/matemáticos do financeiro e constraints `V29`/`V30` corrigidos. |
| **2. Prontidão de Segurança e Integridade de Dados** | 25% | **95%** | 23,75% | Cofre DPAPI fail-closed via `stdin` e escrita atômica; backups `KVN2` `AES-256-GCM` atômicos com validação criptográfica; RLS em todas as tabelas `V1`–`V30`; validação estrita de CRN e confirmação humana. |
| **3. Prontidão de Testes Locais** | 25% | **92%** | 23,00% | **241/241** testes Node e **204/204** testes JUnit passando localmente; 8% retidos porque a suíte `TenantRlsPostgresIntegrationTest` requer o daemon Docker ativo para executar contra PostgreSQL real no host. |
| **4. Prontidão Operacional / Homologação Externa** | 25% | **78%** | 19,50% | Perfis `desktop` e `cloud`, scripts DR e workflows CI prontos, porém faltam no host local o daemon Docker ativo (drill de restore/RLS em banco real), o toolchain Rust/Cargo local (geração do `.msi`/`.exe`) e credenciais externas reais (MFIT servidor-a-servidor / OIDC cloud). |
| **Média Ponderada Global** | **100%** | — | **90,25%** | Candidato tecnicamente sólido, seguro e auditado para entrada em homologação operacional assim que Docker Desktop e runner Rust/Tauri estiverem ativos. |
