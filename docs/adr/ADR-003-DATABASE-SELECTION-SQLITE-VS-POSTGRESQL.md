# ADR-003: Decisão Arquitetural de Banco de Dados — Avaliação Técnica SQLite vs. PostgreSQL para o KOVIAN 2.0 Desktop

- **Status**: Aprovado
- **Data**: 2026-11-07
- **Autor**: Principal Software Architect & Database Architect
- **Contexto**: KOVIAN 2.0 (Studio RK) — Aplicação Desktop Privada Windows, Single-User, Offline-First

---

## 1. Problema

O KOVIAN evoluiu para uma aplicação privada Windows Desktop (Tauri 2 + Spring Boot 3.5 / Java 21) voltada para a gestão e inteligência do Studio RK. A base de código possui 30 migrações Flyway (`V1` a `V30`) consolidadas, contendo estruturas de dados avançadas, Row Level Security (`ENABLE ROW LEVEL SECURITY`), foreign keys compostas, triggers de imutabilidade com `search_path` fixado, campos `UUID`, `JSONB`, `TIMESTAMPTZ` e locking pessimista (`SELECT ... FOR UPDATE`).

É necessário decidir formalmente se a persistência primária deve migrar para **SQLite** ou permanecer em **PostgreSQL**, avaliando os impactos técnicos, operacionais, de segurança, concorrência, migração e confiabilidade offline.

---

## 2. Alternativas Avaliadas

### Alternativa A: Migração Integral para SQLite Embutido
- Substituição do PostgreSQL pelo SQLite via driver JDBC (`org.xerial:sqlite-jdbc`) ou rusqlite no Tauri.
- O banco roda no mesmo processo da aplicação em um arquivo único local (`kovian.db`).

### Alternativa B: Manutenção do PostgreSQL 16 como Banco Canônico Local/Remoto
- O PostgreSQL 16 roda como serviço Windows / container local em loopback (`127.0.0.1:5432`) no modo desktop ou em infraestrutura dedicada no modo cloud.
- Todas as 30 migrações Flyway e os 245 testes automatizados continuam íntegros.

### Alternativa C: Arquitetura Canônica Governada (PostgreSQL Canônico + Outbox Durável Local no Shell Desktop) — **RECOMENDADA**
- **Fonte da Verdade Canônica**: PostgreSQL 16.15, preservando ACID estrito, constraints relacionais, `UUID`, `JSONB`, RLS, triggers e ledger imutável.
- **Camada Offline-First no Cliente**: O shell desktop (Tauri 2) gerencia uma fila local outbox persistida em disco (`%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json`), permitindo que mutações realizadas offline sejam enfileiradas e sincronizadas via `POST /api/tenants/{tenantSlug}/trainer/sync/batch` com retry exponencial e dead-letter queue.

---

## 3. Matriz Comparativa Detalhada

| Critério Técnico | SQLite | PostgreSQL 16 | Vencedor e Justificativa |
|---|---|---|---|
| **1. Operação Offline e Single-User** | Excelente (arquivo local sem daemon). | Excelente (daemon local vinculado estritamente a `127.0.0.1`). | **Empate**: Ambos atendem a operação offline single-user. |
| **2. Concorrência e Locking** | Trava em nível de arquivo no write (WAL permite 1 writer simultâneo). Não suporta `SELECT ... FOR UPDATE`. | MVCC granular por linha, locks transacionais finos (`FOR UPDATE`, `FOR SHARE`), sem contenção em concorrência leitor-escritor. | **PostgreSQL**: Necessário para agendamentos concorrentes e ledger contábil. |
| **3. Tipos de Dados e Dialeto SQL** | Tipagem dinâmica fraca. Não possui `UUID`, `JSONB` indexável nativo ou `TIMESTAMPTZ`. | Tipagem estrita: `UUID` nativo, `JSONB` com operadores `->>`, `@>` e índices GIN, `TIMESTAMPTZ` com fusos IANA. | **PostgreSQL**: Elimina conversões manuais propensas a erros. |
| **4. Segurança e Isolamento (RLS)** | Sem suporte nativo a Row Level Security ou triggers com search_path seguro. | `ENABLE ROW LEVEL SECURITY` nativo (`kovian_tenant_isolation`), separação estrita de papéis (`anon`, `authenticated`, `service_role`). | **PostgreSQL**: Mantém o fail-closed e a defesa em profundidade. |
| **5. Custo e Risco de Migração** | **Altíssimo**: Exigiria reescrever 30 migrações Flyway, converter dezenas de triggers PL/pgSQL, alterar dezenas de consultas `JdbcTemplate` e revalidar 245 testes. | **Zero**: 30 migrações e 245 testes já 100% aprovados e homologados no PostgreSQL 16.15 real. | **PostgreSQL**: Risco zero de quebra ou regressão de dados. |
| **6. Criptografia em Repouso** | Requer biblioteca externa compilada (SQLCipher / SEE) com dependências nativas de C. | Envelope criptográfico autenticado **`KVN2` (`AES-256-GCM-PBKDF2-SHA256`)** já implementado e homologado para backups. | **PostgreSQL**: Solução nativa autenticada já homologada. |
| **7. Backup e Restauração (RPO/RTO)** | Cópia do arquivo `.db` (requer lock exclusivo para evitar corrupção de snapshot). | `pg_dump` transacional sem lock global + `pg_restore` atômico (`RestoreVerified = True` em < 12 segundos). | **PostgreSQL**: Restauração pontual atômica comprovada. |
| **8. Portabilidade e Arquitetura Híbrida** | Restrito à máquina local; dificulta transição para sincronização com backend cloud 24/7. | Unificado: O mesmo schema e contratos atendem perfeitamente ao modo Desktop Local e ao modo Cloud Híbrido V2. | **PostgreSQL**: Permite topologia híbrida sem divergência de código. |

---

## 4. Decisão

**Adota-se a Alternativa C (PostgreSQL 16 como Banco Canônico + Outbox Durável no Cliente Desktop)**.

1. **PostgreSQL 16.15** permanece como a única fonte da verdade transacional (Single Source of Truth), operando localmente no host Windows (ou via container/serviço local) no modo Desktop, e no servidor dedicado no modo Cloud.
2. A capacidade **Offline-First** é provida pela arquitetura de **Outbox Durável** no cliente desktop (`src/lib/desktopBridge.ts` + Tauri IPC), evitando a existência de dois bancos relacionais concorrentes que exigiriam um motor de bi-direcional conflict resolution complexo e instável.
3. Não há introdução de SQLite como banco de dados relacional independente, eliminando o risco de inconsistências de estado entre duas fontes de verdade.

---

## 5. Consequências

- **Positivas**:
  - Preservação de 100% dos investimentos técnicos nas 30 migrações Flyway, RLS e constraints de negócio.
  - Segurança fail-closed garantida pelo PostgreSQL.
  - Integridade garantida dos testes automatizados (245/245 testes backend passando).
  - Resiliência offline garantida pelo Outbox durável criptografado.
- **Negativas / Desafios**:
  - Requer o binário do PostgreSQL local em execução no host para o backend Spring Boot.
  - Mitigação: Empacotamento do serviço local ou container portátil configurado via scripts de inicialização gerenciados pelo aplicativo Tauri.

---

## 6. Estratégia de Rollback

Caso uma decisão futura exija SQLite para um perfil ultra-leve:
1. Os dados devem ser exportados via JSON canônico pelo endpoint de exportação governada (`EnterpriseFinanceController` / `CustomerController`).
2. Uma camada de abstração de repositórios deve ser introduzida antes de qualquer substituição de dialeto SQL.
3. O schema PostgreSQL permanece como versão de referência imutável até homologação total da versão SQLite.
