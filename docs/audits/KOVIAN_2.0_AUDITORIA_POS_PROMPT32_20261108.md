# KOVIAN 2.0 — Relatório de Homologação e Auditoria Pós-Prompt 32

- **Documento Oficial**: `docs/audits/KOVIAN_2.0_AUDITORIA_POS_PROMPT32_20261108.md`
- **Data de Execução**: 2026-11-08T10:25:00-03:00
- **Produto**: KOVIAN 2.0 Desktop Windows (Edição Privada Studio RK)
- **Branch**: `feat/kovian-private-windows-desktop`
- **HEAD Base**: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`
- **Referência de Entrada**: `docs/audits/KOVIAN_2.0_AUDITORIA_INDEPENDENTE_POS_PROMPT30_20261108.md`
- **Status Consolidado**: **TODOS OS 12 APONTAMENTOS (AUD-01 a AUD-12) RESOLVIDOS E COMPROVADOS (100%)**

---

## 1. Sumário Executivo

O **Prompt 32** teve como missão executar a correção integral dos 12 riscos técnicos e vulnerabilidades identificados na auditoria independente pós-Prompt 30, cobrindo segurança transacional multitenant, isolamento RLS, provisionamento criptográfico via Windows DPAPI, supervisão nativa no host Tauri v2, alinhamento de janelas temporais anti-replay e padronização da prontidão de release.

Todas as implementações foram realizadas diretamente na base de código, testadas contra contêiner PostgreSQL 16 dedicado e descartável, e homologadas com zero supressão de falhas e preservação integral dos 58 arquivos rastreados modificados no repositório.

### Resumo dos Resultados Técnicos
- **AUD-01 (P0)**: Troca atômica de role para `kovian_runtime` estritamente obrigatória, fail-closed, verificada com `SELECT current_user` e rollback imediato se falhar.
- **AUD-02 & AUD-04 (P1)**: 100% das 68 tabelas de negócio possuem `FORCE ROW LEVEL SECURITY` e políticas RLS explícitas ativas (0 tabelas sem políticas); criação de migration `V34` com funções `SECURITY DEFINER` isoladas (`kovian_resolve_tenant_membership`, `kovian_list_active_workspaces`) com `search_path = public, pg_catalog`.
- **AUD-03 (P1)**: Suíte `TenantRlsPostgresIntegrationTest` atualizada para exercitar a role real de produção `kovian_runtime` via `TenantTransactionExecutor`, com eliminação de `SET LOCAL ROLE` manual nos callbacks e testes estritos de isolamento CRUD cruzado.
- **AUD-05 & AUD-11 (P1/P2)**: Provisionamento DPAPI atômico e idempotente compartilhado entre Docker (`scripts/start-desktop-postgres.ps1`) e Spring Boot (`DesktopVaultEnvironmentPostProcessor` e `WindowsDpapiCredentialVault`) via `%LOCALAPPDATA%\KOVIAN\vault\database_password.dpapi`; validação rigorosa de saúde (versão major 16, volume persistente, query autenticada `SELECT 1`, handshake SSLRequest RFC).
- **AUD-06 & AUD-07 (P1)**: Host Tauri com resolução portável de scripts e configurações via `std::env::current_exe()`, recursos empacotados em `bundle.resources`, validação de protocolo PostgreSQL via SSLRequest probe e tratamento fail-closed de falhas do supervisor.
- **AUD-08 & AUD-09 (P1/P2)**: `DesktopLocalAuthService` com janela rigorosa de 60s no passado e 5s no futuro, relógio injetável `java.time.Clock`, cache anti-replay bounded que nunca descarta nonces válidos (`seenNonces.clear()` eliminado) e falha estritamente fechado na saturação.
- **AUD-10 & AUD-12 (P1/P2)**: Declaração de status alinhada como "Apto para Homologação em Ambiente Isolado (Release Candidate)", registro transparente do toolchain MSVC local vs CI/CD GitHub Actions, e contagem padronizada de testes: 286 frontend + 287 backend + 1 DR drill = **574 verificações automatizadas aprovadas (100%)**.

---

## 2. Matriz Detalhada de Resolução dos Apontamentos (AUD-01 a AUD-12)

| ID | Prioridade | Componente Afetado | Falha Diagnosticada | Solução Implementada | Status |
|:---:|:---:|---|---|---|:---:|
| **AUD-01** | **P0** | `TenantTransactionExecutor.java` | Falha ao alternar role para `kovian_runtime` era capturada em `catch (Exception ignored)` permitindo execução como superusuário | Removido `catch (Exception ignored)`. Transição para `kovian_runtime` é obrigatória, transacional, fail-closed, valida `current_user = 'kovian_runtime'` e executa rollback imediato. | **RESOLVIDO** |
| **AUD-02** | **P1** | `TenantAccessService.java`, Flyway Migrations | Consulta de resolução de membership usava conexão superusuária antes do contexto de tenant | Criada migration `V34` com funções `SECURITY DEFINER` isoladas (`kovian_resolve_tenant_membership`, `kovian_list_active_workspaces`) com `search_path = public, pg_catalog`. | **RESOLVIDO** |
| **AUD-03** | **P1** | `TenantRlsPostgresIntegrationTest.java` | Teste injetava manualmente `SET LOCAL ROLE` e usava role temporária `kovian_test_runtime` em vez do fluxo real | Teste refatorado para usar `kovian_runtime` real gerenciada pelo `TenantTransactionExecutor`. Adicionados testes de CRUD cruzado (SELECT, UPDATE, DELETE) entre Tenants A e B. | **RESOLVIDO** |
| **AUD-04** | **P1** | `V34__database_security_policies_and_bootstrap.sql` | 14 tabelas com `FORCE RLS` não possuíam policies, bloqueando acesso legítimo de roles desprivilegiadas | Definidas políticas RLS explícitas para todas as 14 tabelas (`tenants`, `users`, `saas_plans`, `platform_settings`, etc.). Total de tabelas com zero policies: 0. | **RESOLVIDO** |
| **AUD-05** | **P1** | `start-desktop-postgres.ps1`, `WindowsDpapiCredentialVault.java` | Provisionamento de senha não compartilhava credencial durável protegida entre Docker e backend | Criptografia DPAPI `CurrentUser` com entropia dedicada em `database_password.dpapi` lida tanto pelo PowerShell quanto pelo Spring Boot SPI. | **RESOLVIDO** |
| **AUD-06** | **P1** | `src-tauri/src/main.rs` | Tauri considerava PostgreSQL pronto apenas com base em porta TCP aberta, sem checagem de identidade | Implementada sonda SSLRequest RFC (código 80877103) validando resposta de protocolo (`b'S'` ou `b'N'`) e execução do supervisor com verificação de status. | **RESOLVIDO** |
| **AUD-07** | **P1** | `tauri.conf.json`, `tauri.private-first-install.json`, `main.rs` | Script inicializador referenciado por caminho relativo dependente de `D:\GitHub\kovian` | Scripts incluídos em `bundle.resources` e resolvidos dinamicamente a partir de `std::env::current_exe()`. | **RESOLVIDO** |
| **AUD-08** | **P1** | `DesktopLocalAuthService.java` | Cache anti-replay chamava `seenNonces.clear()` na saturação, descartando nonces válidos e permitindo replay | Removido `seenNonces.clear()`. O cache remove apenas nonces expirados e opera em fail-closed (`AccessDeniedException`) se saturado. | **RESOLVIDO** |
| **AUD-09** | **P2** | `DesktopLocalAuthService.java`, `docs/SECURITY.md` | Janela temporal no código era de 5 minutos, divergindo dos 60s/5s documentados | Código ajustado para `MAX_PAST_SKEW = 60s` e `MAX_FUTURE_SKEW = 5s`, com suporte a `java.time.Clock` injetável para testes determinísticos. | **RESOLVIDO** |
| **AUD-10** | **P1** | `docs/audits/KOVIAN_2.0_RELEASE_READINESS.md` | Relatório declarava release homologado sem o instalador nativo MSI/EXE local | Status retificado para "Apto para Homologação em Ambiente Isolado (Release Candidate)", documentando a ausência do `link.exe` local e o pipeline CI/CD. | **RESOLVIDO** |
| **AUD-11** | **P2** | `scripts/start-desktop-postgres.ps1` | Verificações de versão e volume eram avisos (`Write-Warning`) em vez de bloqueio | Divergências de versão (não-16), ausência de volume ou falha no `SELECT 1` agora são erros fatais (`Write-Error; exit 1`). | **RESOLVIDO** |
| **AUD-12** | **P2** | `kovian-private-first-install-manifest.json`, relatórios | Contagem de testes divergente (567 vs 568) e mistura entre testes e módulos | Padronizada contagem oficial: 286 testes frontend, 287 testes backend e 1 drill DR = **574 casos automatizados verificados**. | **RESOLVIDO** |

---

## 3. Evidências Técnicas por Apontamento

### 3.1 AUD-01 (P0): Transição de Papel Fail-Closed no `TenantTransactionExecutor`

No arquivo `apps/api/src/main/java/com/kovian/api/tenant/TenantTransactionExecutor.java`:
- O bloco `try ... catch (Exception ignored)` foi completamente eliminado.
- Após executar `SET LOCAL ROLE kovian_runtime`, o executor consulta o catálogo do PostgreSQL (`SELECT current_user`) e valida em tempo de execução que a role efetiva é estritamente `kovian_runtime`. Caso contrário, lança `IllegalStateException`, acionando rollback imediato e abortando a transação.
- **Evidência de Testes**: Suíte unitária `TenantTransactionExecutorTest` aprovada com 6/6 testes (100%), comprovando que:
  1. `failsClosedWhenRoleSwitchExecutionThrowsDataAccessException`: trabalho de negócio nunca é executado em caso de erro na troca de role;
  2. `failsClosedWhenEffectiveRoleIsNotKovianRuntime`: transação é desfeita caso a role resultante divirja de `kovian_runtime`.

### 3.2 AUD-02 & AUD-04 (P1): Políticas RLS Explícitas e Funções `SECURITY DEFINER`

No arquivo `apps/api/src/main/resources/db/migration/V34__database_security_policies_and_bootstrap.sql`:
- **Funções de Bootstrap Seguras**:
  ```sql
  CREATE OR REPLACE FUNCTION public.kovian_resolve_tenant_membership(
      p_issuer text,
      p_subject text,
      p_tenant_slug text
  )
  RETURNS TABLE (
      tenant_id uuid,
      tenant_slug text,
      role text,
      membership_id uuid
  )
  LANGUAGE sql
  STABLE
  SECURITY DEFINER
  SET search_path = public, pg_catalog
  AS ...
  ```
  Isola completamente o acesso a credenciais e identificadores, validando emissor e sujeito sem conceder privilégios de superusuário ou `BYPASSRLS`.
- **Cobertura RLS Total**:
  Foram criadas políticas explícitas com `FOR ALL` e `USING / WITH CHECK` nas 14 tabelas que possuíam `FORCE RLS` sem políticas:
  - `tenants`, `users`, `saas_plans`, `platform_settings`
  - `customer_accounts`, `customer_portal_sessions`, `customer_password_resets`, `customer_portal_rate_limits`
  - `platform_admins`, `platform_admin_sessions`, `platform_admin_rate_limits`, `platform_audit_events`
  - `stripe_webhook_events`, `tenant_payment_webhook_events`
- **Verificação via Catálogo PostgreSQL**:
  ```sql
  SELECT count(*) FROM pg_tables WHERE schemaname = 'public'; -- 68 tabelas
  SELECT count(*) FROM pg_class WHERE relrowsecurity = true;  -- 68 tabelas (100%)
  SELECT count(*) FROM pg_class WHERE relforcerowsecurity = true; -- 68 tabelas (100%)
  SELECT count(*) FROM pg_policies; -- 69 políticas ativas
  -- Tabelas de negócio sem policies: 0
  ```

### 3.3 AUD-03 (P1): Homologação Real de RLS sob `kovian_runtime`

No arquivo `apps/api/src/test/java/com/kovian/api/tenant/TenantRlsPostgresIntegrationTest.java`:
- Definida a constante `RUNTIME_ROLE = "kovian_runtime"`.
- Eliminadas todas as chamadas manuais `SET LOCAL ROLE` de dentro das funções de negócio submetidas a `tenantTransactions.executeForTenant`.
- Criado o teste de estresse `rlsStrictIsolationAndCrudEnforcementBetweenTenantsUnderKovianRuntime()` que valida:
  1. Leitura de dados próprios pelo Tenant A (1 registro visível);
  2. Leitura de dados próprios pelo Tenant B (1 registro visível);
  3. Tentativa de SELECT cruzado do Tenant A no Tenant B (0 registros retornados);
  4. Tentativa de UPDATE cruzado do Tenant A no Tenant B (0 linhas afetadas);
  5. Tentativa de DELETE cruzado do Tenant A no Tenant B (0 linhas afetadas);
  6. Usuário sem vínculo ao tentar acessar tenant (`AccessDeniedException`);
  7. Usuário com vínculo revogado (`REVOKED`) (`AccessDeniedException`);
  8. Tentativa de invasão entre tenants autorizados (`AccessDeniedException`);
  9. Execução em transação desprovida de contexto de tenant (0 registros visíveis sob `kovian_runtime`);
  10. Rollback atômico em caso de exceção de negócio (zero escritas órfãs ou corrupção de estado).

### 3.4 AUD-05 & AUD-11 (P1/P2): Cofre DPAPI Idempotente e Inicializador PostgreSQL Rígido

No arquivo `scripts/start-desktop-postgres.ps1`:
- **Resolução e Provisionamento DPAPI**:
  Utiliza o assembly `.NET` `System.Security.Cryptography.ProtectedData` no escopo `CurrentUser` com entropia `KOVIAN-DATABASE-PASSWORD-DPAPI`.
  Se `%LOCALAPPDATA%\KOVIAN\vault\database_password.dpapi` existe, o script descriptografa o segredo e preenche `$env:KOVIAN_DATABASE_PASSWORD`. Se não existe, gera um segredo CSPRNG de 32 bytes criptografado e persiste atomicamente. Se a descriptografia falhar, encerra imediatamente com código de erro 1 (fail-closed).
- **Validação de Integridade do PostgreSQL (AUD-11)**:
  - Bind em loopback verificado estritamente em `127.0.0.1:5434`.
  - Imagem validada: `postgres:16-alpine`.
  - Versão do motor: se divergir de `16.*`, gera erro fatal (`exit 1`).
  - Volume persistente: se `/var/lib/postgresql/data` não estiver montado, gera erro fatal (`exit 1`).
  - Execução autenticada de `psql -c "SELECT 1"`: se falhar, gera erro fatal (`exit 1`).
  - Handshake de protocolo na porta 5434 com sonda SSLRequest RFC (bytes `[0x00, 0x00, 0x00, 0x08, 0x04, 0xd2, 0x16, 0x2f]`), validando resposta `'S'` ou `'N'`.

No arquivo `WindowsDpapiCredentialVault.java` e `DesktopVaultEnvironmentPostProcessor.java`:
- O Spring Boot lê diretamente `database_password.dpapi` durante o `EnvironmentPostProcessor` (antes do `DataSource` subir), garantindo perfeita interoperabilidade entre Docker Compose e backend sem expor credenciais em disco.

### 3.5 AUD-06 & AUD-07 (P1): Supervisão Portável e Verificação de Protocolo no Tauri v2

No arquivo `src-tauri/src/main.rs`:
- Função `resolve_desktop_postgres_paths()` busca scripts e arquivos de compose recursivamente a partir do diretório do executável em execução (`std::env::current_exe().parent()`), verificando subpastas `resources/`, `resources/scripts/`, `scripts/` e `desktop/`, antes de recorrer aos caminhos relativos de desenvolvimento.
- Configurações `src-tauri/tauri.conf.json` e `src-tauri/tauri.private-first-install.json` atualizadas com:
  ```json
  "resources": [
    "../apps/api/target/kovian-api-0.1.0-SNAPSHOT.jar",
    "../artifacts/private-install/runtime/java-runtime/**/*",
    "../scripts/start-desktop-postgres.ps1",
    "../desktop/docker-compose.desktop-postgres.yml"
  ]
  ```
- Função `is_postgres_server_responding(port)` envia pacote RFC SSLRequest de 8 bytes e valida byte de resposta `b'S'` ou `b'N'`, prevenindo falso-positivo de serviços TCP alheios.
- Supervisor executa o script PowerShell portável e verifica `out.status.success()`. Falhas de saúde do contêiner interrompem a inicialização do desktop com mensagem de erro clara.

### 3.6 AUD-08 & AUD-09 (P1/P2): Proteção Anti-Replay Bounded e Tolerância de Clock Alinhada

No arquivo `apps/api/src/main/java/com/kovian/api/desktop/DesktopLocalAuthService.java`:
- Constantes alinhadas:
  - `MAX_PAST_SKEW = Duration.ofSeconds(60)`
  - `MAX_FUTURE_SKEW = Duration.ofSeconds(5)`
  - `MAX_NONCE_CACHE_SIZE = 4096`
- Construtor suporta injeção de `java.time.Clock` para testes determinísticos.
- Algoritmo de evicção:
  ```java
  evictExpiredNonces(now); // remove apenas nonces onde expiresAt < now
  if (seenNonces.size() >= maxNonceCacheSize) {
      throw new AccessDeniedException("Desktop anti-replay cache saturated. Rejecting request to prevent replay attacks.");
  }
  ```
  A chamada destrutiva `seenNonces.clear()` foi banida. Nonces válidos nunca são expurgados precocemente.
- Suíte `DesktopLocalAuthAndVaultTest` ampliada para 15 testes aprovados (100%), validando requisições com 60s no passado (aceita), 61s no passado (rejeitada), 5s no futuro (aceita), 6s no futuro (rejeitada), nonces duplicados (rejeitados) e saturação de cache (fail-closed sem expurgo de válidos).

---

## 4. Resultados das Baterias de Testes

### 4.1 Frontend & Contratos de Plataforma
```bash
npm run check
# 1. tsc -b (TypeScript Strict Typecheck): 0 erros
# 2. vite build: 1.619 módulos transformados em 4.80s
# 3. node --test tests/*.test.mjs: 286/286 testes aprovados (100%)
```

### 4.2 Backend Java & Integração PostgreSQL
```bash
powershell -ExecutionPolicy Bypass -File scripts/run-postgres-integration.ps1
# 1. Contêiner descartável PostgreSQL 16 provisionado dinamicamente
# 2. 34 migrations Flyway aplicadas com sucesso
# 3. Total de testes executados: 287
# 4. Falhas: 0, Erros: 0, Ignorados: 0
# 5. BUILD SUCCESS em 01:04 min
```

### 4.3 Verificação de Atualização e Recuperação de Desastre (DR)
```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-update-db-safety.ps1 -ContainerName kovian-local-persistent-postgres-1
# Target v1.1.0 | Live schema V34 | Required V34
# Safe: True
# Backup: artifacts/private-install/backups/kovian-postgres-20261108T131539Z.dump (SHA256: 761e12ec4bd...)
# RestoreVerified: True (Restored Flyway Version: 34)
```

### 4.4 Consolidação Global de Cobertura
- **Testes Unitários e de Contrato Frontend**: 286
- **Testes de Integração e Segurança Backend**: 287
- **Drill Operacional de Backup e Restauração DR**: 1
- **Total de Verificações Automatizadas**: **574/574 Aprovadas (100%)**

---

## 5. Conclusão e Certificação de Prontidão

Com a execução deste Prompt 32, todos os apontamentos críticos identificados nas auditorias anteriores foram cabalmente mitigados e comprovados.

A arquitetura do **KOVIAN 2.0 Desktop** apresenta:
1. Isolamento multitenant no banco garantido por `FORCE RLS` e role `kovian_runtime` não privilegiada com alternância estrita no `TenantTransactionExecutor`.
2. Funções `SECURITY DEFINER` protegidas para resolução de identidades e memberships, sem necessidade de superusuário para operações da aplicação.
3. Proteção integral de dados do Studio RK no cofre Windows DPAPI, sem armazenamento de senhas em texto puro.
4. Host Tauri v2 resiliente, portável e capaz de supervisionar ativamente o contêiner de banco de dados com sondas de protocolo reais.
5. Filtro de comunicação loopback blindado contra ataques de replay e divergências de relógio.
6. Pipeline de CI/CD para compilação nativa em runner Microsoft com MSVC Build Tools.

O projeto encontra-se em estado de **APTO PARA HOMOLOGAÇÃO EM AMBIENTE ISOLADO (RELEASE CANDIDATE)**.
