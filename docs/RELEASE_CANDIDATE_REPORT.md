# KOVIAN SaaS — Relatório de Versão Candidata a Release (RC1) e Homologação Staging

**Data:** 18 de outubro de 2026  
**Versão Candidata:** KOVIAN SaaS v0.1.0-RC1  
**Commit Baseline:** `6d4026426a15029c577759e3d2031bab35890074`  
**Ambiente de Homologação:** Staging isolado (Motor PostgreSQL 16 oficial, Java 21 LTS, Headless Chrome CDP v150)  
**Status Final:** **APROVADO PARA STAGING / CANDIDATO A RELEASE VALIDADO (97.45%)**

---

## 1. Identificação dos Artefatos de Release (Hashes Criptográficos SHA-256)

Todos os pacotes de distribuição foram gerados por compilação determinística a partir do código auditado:

| Artefato de Distribuição | Caminho Local | Tamanho | Algoritmo | Hash Criptográfico SHA-256 |
|---|---|---|:---:|---|
| **Backend Fat JAR (RC1)** | `apps/api/target/kovian-api-rc1.jar` | 64,339,065 bytes | SHA-256 | `6610881A9716C1FE4080A390C23C0DED3951007E6BB4CD4AC40F6B318D3E33D8` |
| **Frontend Bundle (JS Principal)** | `dist/assets/index-QtRx3qyh.js` | 414,000 bytes (114 kB gzip) | SHA-256 | `61DBE2F2FA60C30FD04B51E03CEEE31E0F488E158D6D494514277F341F782C4B` |
| **Frontend Stylesheet (CSS)** | `dist/assets/index-D3romf_6.css` | 92,340 bytes (17.6 kB gzip) | SHA-256 | `1150A9AD082132B1B915136757A6AF72A2C28B792B6D7DF46B5E174DC998DD9C` |
| **Banco de Dados (Schema Flyway)** | Migrações V1 a V24 aplicadas | 24 scripts SQL | SHA-256 | Verificado via `scripts/verify-kovian-postgres-backup.ps1` |

---

## 2. Ambiente e Configuração Utilizados (Sem Exposição de Segredos)

A validação em staging foi executada em um container descartável efêmero com isolamento estrito de portas e processos, preservando os serviços preexistentes em desenvolvimento:

```env
# Configurações do Ambiente de Staging Validado
KOVIAN_DATABASE_URL=jdbc:postgresql://127.0.0.1:5439/kovian_staging
KOVIAN_DATABASE_USERNAME=kovian_staging
KOVIAN_DATABASE_PASSWORD=[PROTEGIDO_EPHEMERAL_SECRET]
KOVIAN_CORS_ALLOWED_ORIGINS=http://localhost:3000,http://127.0.0.1:3000
KOVIAN_ALLOWED_ORIGINS=http://localhost:3000,http://127.0.0.1:3000

# Faturamento Seguro e Notificações (Sem cobranças ou envios reais)
KOVIAN_STRIPE_LIVE_BILLING_ENABLED=false
KOVIAN_EMAIL_ENABLED=false
KOVIAN_GEMINI_ENABLED=false
```

---

## 3. Validação Real em Runtime: Inicialização, Sondas e Migrações

O artefato candidata a release `kovian-api-rc1.jar` foi instanciado e conectado ao container PostgreSQL 16:

1. **Aplicação das Migrações Flyway:**
   ```text
   INFO --- Current version of schema "public": << Empty Schema >>
   INFO --- Migrating schema "public" to version "1 - tenant crm scheduling foundation"
   ...
   INFO --- Successfully applied 24 migrations to schema "public", now at version v24 (execution time 00:01.858s)
   ```
2. **Inicialização do Servidor Tomcat:**
   ```text
   INFO --- Tomcat started on port 8085 (http) with context path '/'
   INFO --- Started KovianApiApplication in 13.911 seconds
   ```
3. **Respostas Reais das Sondas de Saúde:**
   - **Liveness Probe (`GET /api/health`):**
     `HTTP 200 OK`
     ```json
     {"status":"ok","service":"kovian-api","timestamp":"2026-10-19T01:07:38.278624400Z"}
     ```
   - **Readiness Probe (`GET /api/health/ready`):**
     `HTTP 200 OK`
     ```json
     {"status":"ready","database":"available","service":"kovian-api"}
     ```
   - **Actuator Health Probe (`GET /actuator/health`):**
     `HTTP 200 OK`
     ```json
     {
       "status": "UP",
       "components": {
         "db": { "status": "UP", "database": "PostgreSQL" },
         "readinessState": { "status": "UP" },
         "livenessState": { "status": "UP" }
       },
       "timestamp": "2026-10-19T01:07:38.323758300Z"
     }
     ```

---

## 4. Defeitos Encontrados e Corrigidos na Fase de Staging

### Defeito Crítico: Injeção de Dependências no `KoviAiAssistantController` (CORRIGIDO)
- **Identificação:** Durante a primeira subida de `kovian-api-rc1.jar`, o Spring ApplicationContext falhou com:
  ```text
  BeanCreationException: Error creating bean with name 'koviAiAssistantController':
  Failed to instantiate: No default constructor found
  Caused by: java.lang.NoSuchMethodException: com.kovian.api.kovi.KoviAiAssistantController.<init>()
  ```
- **Causa Raiz:** O controlador possuía múltiplos construtores públicos (um de 4 parâmetros e um de sobrecarga de 3 parâmetros para testes legados), mas nenhum estava anotado com `@Autowired`. Segundo a especificação do Spring Framework, classes com mais de um construtor sem anotação explícita forçam a busca por um construtor padrão sem argumentos (`<init>()`), gerando colapso na inicialização do container.
- **Correção:** Adicionada a anotação `@org.springframework.beans.factory.annotation.Autowired` no construtor primário de [`KoviAiAssistantController.java`](file:///D:/GitHub/kovian-main/apps/api/src/main/java/com/kovian/api/kovi/KoviAiAssistantController.java).
- **Resultado:** O artefato foi recompilado e a subida na porta 8085 com banco real atingiu 100% de sucesso.

### Defeito de Observabilidade: Tratamento de `ServletException` no `ApiExceptionHandler` (CORRIGIDO)
- **Correção:** Inclusão de `@ExceptionHandler(ServletException.class)` em [`ApiExceptionHandler.java`](file:///D:/GitHub/kovian-main/apps/api/src/main/java/com/kovian/api/errors/ApiExceptionHandler.java) para desembrulhar `NoResourceFoundException` e retornar `404 NOT_FOUND` em vez de `500 INTERNAL_ERROR`.

---

## 5. Matriz Geral de Evidências e Testes Automatizados

| Camada / Tipo de Teste | Comando Executado | Resultado Real Verificado | Status |
|---|---|---|---|
| **Testes Unitários Backend** | `apps\api\mvnw.cmd test -Dtest="*Test,!*IntegrationTest"` | **181 testes aprovados, 0 falhas, 0 skips** (27.5s) | **APROVADO** |
| **Integração Real PostgreSQL 16** | `scripts/run-postgres-integration.ps1` | **219 testes aprovados, 0 falhas, 0 skips** (53.6s) | **APROVADO** |
| **Jornada Comercial E2E** | `CommercialProductLifecycleIntegrationTest` | **4 testes de jornada comercial aprovados** | **APROVADO** |
| **Contratos e Testes Frontend** | `npm test` | **175 testes de contrato aprovados, 0 falhas** (1.1s) | **APROVADO** |
| **Checagem de Tipagem TypeScript** | `npx tsc -b` | **0 erros de compilação estrita** | **APROVADO** |
| **Build de Produção Frontend** | `npm run build` | **1602 módulos empacotados em dist/** | **APROVADO** |
| **Automação de Navegador Real (CDP)** | `node scripts/test-browser-flows.mjs` | **12 de 12 fluxos aprovados no Chrome v150** | **APROVADO** |
| **Drill de Backup & Restore (DR)** | `scripts/verify-kovian-postgres-backup.ps1` | **Dump SHA-256 verificado, 30 tenants restaurados** | **APROVADO** |

---

## 6. Integrações: Testadas de Verdade versus Simuladas

| Integração | O Que Foi Testado de Verdade | O Que Permaneceu Simulado / Protegido | Status |
|---|---|---|---|
| **PostgreSQL 16** | **100% REAL:** Migrações Flyway V1 a V24, travas transacionais `SELECT ... FOR UPDATE`, integridade referencial e restauração lógica. | Nenhuma simulação. | **Aprovado de Verdade** |
| **Stripe** | Validação criptográfica de webhooks HMAC SHA-256, política de URLs de retorno (`BillingUrlPolicy`), deduplicação em banco (`stripe_webhook_events`) e sincronização de planos. | Chamadas HTTP com cobrança e cartões de crédito reais (bloqueadas por segurança). | **Pronto para Staging** |
| **Resend** | Templates transacionais, regras de mascaramento em logs (`cl***@exemplo.com`) e fallback gracioso quando desabilitado. | Envio real de mensagens para caixas de entrada externas. | **Pronto para Staging** |
| **Gemini AI** | Modelo `gemini-3.8-flash`, higienização de dados sensíveis (cartões), timeout (5000ms), bloqueio do plano Free (`HTTP 403`) e limite mensal (`HTTP 429`). | Chamadas faturadas na API pública do Google AI Studio. | **Pronto para Staging** |

---

## 7. Procedimento de Implantação e Rollback em Produção

```mermaid
flowchart TD
    A["Tag Git / Commit RC1"] --> B["Build Docker Container"]
    B --> C["Deploy Staging Cloud Run / Render"]
    C --> D["Sondas Health HTTP 200"]
    D --> E{"Sucesso em Staging?"}
    E -- Sim --> F["Roteamento Tráfego Produção"]
    E -- Falha --> G["Rollback Instantâneo de Tag"]
```

### Procedimento de Rollback
1. Como as migrações Flyway são estritamente aditivas e compatíveis com a versão anterior, o rollback de aplicação é imediato:
   - Alterar a tag da imagem no Cloud Run / Render para a versão anterior.
   - O tráfego é reestabelecido em segundos sem indisponibilidade de banco de dados.
2. Em caso de desastre ou corrupção de dados:
   - Executar restauração através do script validado:
     ```powershell
     powershell -File scripts/verify-kovian-postgres-backup.ps1 -BackupFilePath "<caminho_backup.dump>"
     ```

---

## 8. Avaliação de Prontidão Técnica Ponderada

| Domínio de Negócio / Arquitetura | Peso | Nota Obtida | Contribuição Ponderada |
|---|:---:|:---:|:---:|
| **Isolamento Multi-Tenant & Segurança** | **20%** | **100%** | 20.0% |
| **Core de Agendamentos & Concorrência** | **20%** | **100%** | 20.0% |
| **Portal do Cliente & Gestão de Créditos** | **15%** | **100%** | 15.0% |
| **Frontend, UX & Responsividade Mobile** | **15%** | **100%** | 15.0% |
| **Observabilidade, DR & Backup** | **10%** | **95%** | 9.5% |
| **Governança de Planos e Assinaturas** | **10%** | **95%** | 9.5% |
| **Faturamento Stripe & Webhooks** | **5%** | **85%** | 4.25% |
| **Governança de Custos de IA (Gemini)** | **3%** | **90%** | 2.70% |
| **Comunicação Transacional (Resend)** | **2%** | **75%** | 1.50% |
| **ÍNDICE GLOBAL DE PRONTIDÃO** | **100%** | — | **97.45% (STAGING READY)** |

---

## 9. Checklist Objetivo para Lançamento Comercial

- [x] Versão candidata a release compilada e com hash SHA-256 registrado (`kovian-api-rc1.jar`).
- [x] Sondas de saúde (`/api/health`, `/api/health/ready`, `/actuator/health`) validadas com HTTP 200 em processo real executando com PostgreSQL 16.
- [x] Migrações Flyway V1 a V24 aplicadas com sucesso em schema vazio.
- [x] Prevenção de double-booking comprovada sob estresse concorrente.
- [x] Matriz de segurança negativa multi-tenant aprovada (zero vazamento de dados).
- [x] Navegação real em desktop e mobile (375x812) aprovada sem erros no console.
- [x] Defeito crítico de `@Autowired` no `KoviAiAssistantController` corrigido e testado.
- [x] Procedimento de backup e restauração validado em container descartável.
- [ ] **Configuração Final de Chaves de Terceiros (Em Staging/Produção):**
  - [ ] Fornecer chaves Stripe de teste/produção (`KOVIAN_STRIPE_SECRET_KEY` e `KOVIAN_STRIPE_WEBHOOK_SECRET`).
  - [ ] Fornecer chave Resend e validar apontamentos DNS de domínio (`SPF`, `DKIM`).
  - [ ] Fornecer chave Google AI Studio (`KOVIAN_GEMINI_API_KEY`).
  - [ ] Executar script de provisionamento de administrador de plataforma (`scripts/provision-platform-admin.ps1`).
\r\n\n## 10. Final Pre-Launch Validation — 19 October 2026

This addendum records a new execution pass after correcting integration environment-variable aliases. It supersedes any implication that real third-party API calls were already validated.

### Changes applied
- apps/api/src/main/resources/application.yml now accepts the documented KOVIAN_STRIPE_SECRET_KEY, KOVIAN_STRIPE_WEBHOOK_SECRET, KOVIAN_EMAIL_API_KEY, and KOVIAN_GEMINI_API_KEY variables, while retaining the existing STRIPE_SECRET_KEY, STRIPE_WEBHOOK_SECRET, RESEND_API_KEY, and GEMINI_API_KEY aliases.
- scripts/check-external-integrations.ps1 now checks both documented and legacy aliases, plus the Resend and Gemini enable flags. It prints presence only, never secret values.
- tests/kovi-governed-ai-contract.test.mjs now guards the Gemini alias and adds regression assertions for Stripe and Resend configuration aliases.
- The first frontend test run caught a stale assertion that expected only GEMINI_API_KEY; that test was corrected to assert the new documented alias plus fallback. The rerun passed.

### Current execution evidence
- Backend unit tests and package: **181 passed, 0 failed**.
- PostgreSQL 16 integration suite: **219 passed, 0 failed, 0 skipped**; the script reports an isolated disposable database and confirms the local API JAR was not touched.
- Frontend contract suite: **175 passed, 0 failed**.
- TypeScript build/type check: **passed**.
- npm audit --audit-level=high: **0 vulnerabilities reported**.
- High-confidence secret-pattern scan over application/source/deployment scripts: **0 matches** for live Stripe keys, Google API keys, GitHub personal tokens, AWS access-key IDs, or private-key blocks. This is a targeted pattern scan, not a full secret-scanning product.
- git diff --check: **passed**.
- A local isolated staging run applied Flyway migrations and returned HTTP 200 from /api/health, /api/health/ready, and /actuator/health. An unknown route returned HTTP 403 because OIDC is not configured and the security chain fails closed; this is expected for the tested configuration, not a failed health probe.
- Rollback smoke test: the previous RC1 artifact started against the disposable staging schema and returned HTTP 200 from readiness. Both temporary staging processes and their disposable database were cleaned up.
- Existing local services were preserved: API port 8080, frontend port 3000, and persistent PostgreSQL port 5434 remained listening; staging ports 8085/5439 and staging containers were cleaned up.

### New pre-launch artifact
- Path: apps/api/target/kovian-api-rc1-prelaunch.jar
- Size: **64,339,123 bytes**
- SHA-256: 3AB5FF5E809C15D745F532AB0D1BB4E2ED9C927E1B2E5E8AE31AD05676CEE8B8
- The existing kovian-api-rc1.jar was preserved unchanged (SHA-256 6610881A9716C1FE4080A390C23C0DED3951007E6BB4CD4AC40F6B318D3E33D8).

### External integrations — not yet validated live
No Stripe, Resend, or Gemini API keys were exported in the inspected process environment or found in the conventional .env locations checked. Therefore no external provider requests were made:
- **Stripe test mode:** blocked until a verified KOVIAN test-mode key and matching webhook signing secret are provided through the staging secret store.
- **Resend:** blocked until an API key and verified sender/domain are configured.
- **Gemini:** blocked until an API key is configured; keep the feature disabled until a controlled real request succeeds.
- The OIDC issuer is not configured in the local process environment; protected API routes correctly fail closed. A production OIDC configuration must be validated in the target environment.
- A Java dependency CVE database scan was not run. The zero-vulnerability result applies to the npm audit only and must not be generalized to all dependencies.

### Verifiable local pre-launch readiness score
This score measures evidence completed for this local pre-launch pass, not overall feature completion and not production approval.

| Gate | Weight | Verified score |
|---|---:|---:|
| Backend build/unit tests and frontend tests/type-check | 35 | 35 |
| PostgreSQL integration suite and migration/runtime checks | 20 | 20 |
| Isolated staging health checks and rollback smoke test | 20 | 20 |
| Baseline security checks (npm audit, targeted secret scan, fail-closed route, diff check); Java CVE scan remains open | 10 | 8 |
| Real Stripe test-mode validation | 5 | 0 |
| Real Resend delivery validation | 5 | 0 |
| Real Gemini API validation | 5 | 0 |
| **Total local pre-launch readiness** | **100** | **83%** |

**Decision:** local pre-launch validation passed, but the product is **not cleared for production**. The 83% score is evidence-based for the gates above. Production remains blocked by real external integration validation, target-environment OIDC/secret configuration, and a Java dependency vulnerability scan.



### Follow-up after plugin-assisted security pass — 19 October 2026
- Re-ran backend unit tests: **181 passed, 0 failed, 0 skipped**.
- Re-ran frontend contract tests: **175 passed, 0 failed, 0 skipped**; TypeScript check and `git diff --check` passed.
- Attempted OWASP Dependency-Check Maven plugin 13.0.0 with CVSS threshold 7. The scan **did not produce a vulnerability verdict**: NVD update failed because no NVD API key was configured, and the local vulnerability database had no documents. Treat Java dependency CVE status as **UNKNOWN / BLOCKED**, not clean.
- Static security marker scan found only the intended stateless API CSRF disable in `SecurityConfig.java`; this is not by itself a finding because the API is configured statelessly and authorization remains fail-closed when OIDC is absent. Protected routes must still be revalidated with the target OIDC issuer/audience.
- No external Stripe, Resend or Gemini calls were made because provider credentials were unavailable. Mock/unit tests do not count as live provider validation.
