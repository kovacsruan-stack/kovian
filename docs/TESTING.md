# KOVIAN 2.0 — Estratégia de Qualidade, Testes e Observabilidade

- **Documento Oficial**: `docs/TESTING.md`
- **Data**: 2026-11-07
- **Classificação**: Manual de QA e Automação de Testes (Studio RK)

---

## 1. Visão Geral da Pirâmide de Testes

O ecossistema de testes do KOVIAN 2.0 é estruturado em quatro níveis de garantia:

1. **Testes de Contrato e Governança Node.js (`node --test`)**:
   - 242 testes automatizados executados via `npm test`.
   - Validam segurança declarativa, políticas RLS, constraints Flyway, modelos de precificação, contratos de agendamento, proteção contra injection, cofre DPAPI, Outbox durável e atualizador assinado.
2. **Testes Unitários e Mockados Java 21 (`mvnw.cmd test`)**:
   - 243 testes automatizados nos pacotes de API, segurança, finanças, CRM e Treinador Ruan.
   - Executados sem dependência externa em menos de 8 segundos.
3. **Testes de Integração Real com PostgreSQL 16.15 (`run-postgres-integration.ps1`)**:
   - Inicializa um container isolado `postgres:16-alpine` na porta loopback dinâmica, provisiona roles Supabase (`anon`, `authenticated`, `service_role`), aplica as 30 migrações Flyway e executa **245 testes JUnit** contra o banco real, incluindo `TenantRlsPostgresIntegrationTest`.
   - Cobre isolamento RLS cruzado, concorrência, `EXPLAIN ANALYZE` e os Cenários 1 a 8 do Studio RK.
4. **Drill de Desastre e Recuperação (`verify-kovian-postgres-backup.ps1`)**:
   - Testa a geração e restauração de dumps criptografados em envelope `KVN2` (`AES-256-GCM-PBKDF2-SHA256`) em um container PostgreSQL 16 limpo e isolado.

---

## 2. Resolução das Falhas Conhecidas e Casos Especiais

### 2.1. Investigação da Falha em `tests/security-rls-migrations.test.mjs:103`
- **Causa Identificada**: O teste verificava a presença da anotação `@TenantScoped` nos controllers multi-tenant com rotas de workspace (`TenantTeamInvitationController`, `SaasBillingController`, `StripeBillingController`). Nos controladores `SaasBillingController` e `StripeBillingController`, a anotação estava presente nos métodos autenticados de forma totalmente qualificada (`@com.kovian.api.tenant.TenantScoped`). A expressão regular estrita `/@TenantScoped/` exigia o caractere `@` imediatamente anterior a `TenantScoped`, falhando ao encontrar `@com...`.
- **Correção Aplicada**:
  1. A asserção do teste foi generalizada para reconhecer tanto o formato curto quanto o totalmente qualificado: `/@(?:com\.kovian\.api\.tenant\.)?TenantScoped/`.
  2. Foi adicionado o import explícito `import com.kovian.api.tenant.TenantScoped;` nos controladores.
  3. A proteção efetiva em tempo de execução foi comprovada: `TenantTransactionAspect` intercepta via `@Around("@within(com.kovian.api.tenant.TenantScoped) || @annotation(com.kovian.api.tenant.TenantScoped)")`, protegendo as rotas de tenant e mantendo isolados os endpoints de webhook não autenticados.

### 2.2. Investigação de Testes PostgreSQL com Zero Execuções
- **Causa Identificada**: Em execuções diretas de `mvnw.cmd test` em ambiente local sem variáveis de ambiente `KOVIAN_TEST_DATABASE_URL`, o JUnit 5 executa `Assumptions.assumeTrue(databaseConfigured)`, marcando as classes de integração (`TenantAndSessionPostgresIntegrationTest`, `TenantRlsPostgresIntegrationTest`, `CommercialProductLifecycleIntegrationTest`) como ignoradas (`0` execuções reais de testes de banco).
- **Garantia Obrigatória**: Para validar persistência real, utiliza-se exclusivamente `.\scripts\run-postgres-integration.ps1`. O script injeta as variáveis temporárias, sobe PostgreSQL 16.15 e define `$env:CI = 'true'`, transformando qualquer ausência de banco em falha fatal e garantindo a execução integral dos **245 testes reais**.

---

## 3. Matriz de Comandos de Execução e Evidências

| Nível de Teste | Comando Oficial | Tempo Médio | Critério de Sucesso | Evidência Obtida |
|---|---|---|---|---|
| **Contratos Node** | `npm test` | ~1.7s | 242/242 aprovados | `ℹ pass 242, ℹ fail 0, ℹ skipped 0` |
| **Build Web Frontend** | `npm run build` | ~5.3s | 0 erros TypeScript | `1601 modules transformed`, bundle em `dist/` |
| **Auditoria NPM** | `npm audit` | ~1.2s | 0 vulnerabilidades | `found 0 vulnerabilities` |
| **Governança de Plataforma** | `node scripts/validate-platform-contracts.mjs` | ~0.3s | `ok: true` | `33 registered modules, 5 contracts, 2 canonical products` |
| **Testes Unitários Java** | `.\apps\api\mvnw.cmd -B -ntp test` | ~8.2s | 0 falhas, 0 erros | `BUILD SUCCESS`, 243 testes executados |
| **PostgreSQL 16.15 Real** | `.\scripts\run-postgres-integration.ps1` | ~76s | 30 migrações Flyway + 245 testes JUnit aprovados | `Current version of schema "public": 30`, 245 testes aprovados |
| **Drill Backup KVN2** | `scripts/verify-kovian-postgres-backup.ps1` | ~11s | Restauração verificada | `RestoreVerified = True`, `FlywayVersion = 30` |

---

## 4. Testes Bloqueados por Toolchain Local e Mitigação

- **Compilação do Pacote Nativo Tauri (`src-tauri` -> `.msi` / `.exe`)**:
  - Requer compilador C++ (`cl.exe`, `link.exe` do VS 2022 C++ Build Tools) e toolchain Rust (`rustup`, `cargo`, `rustc`).
  - No host local atual, `scripts/setup-windows-tauri-toolchain.ps1` reporta `CargoInstalled: False`.
  - **Mitigação Oficial Homologada**: A compilação é executada no runner `windows-latest` do GitHub Actions via `.github/workflows/windows-desktop-build.yml`, garantindo que o bundle seja compilado e empacotado em ambiente Windows oficial sem exigir instalação de 6,5 GB no computador local do desenvolvedor.
