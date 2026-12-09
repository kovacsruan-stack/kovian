# KOVIAN 2.0 — Manual de Arquitetura do Sistema

- **Documento Oficial**: `docs/ARCHITECTURE.md`
- **Data**: 2026-11-07
- **Classificação**: Arquitetura Modular Monolith Privada Windows Desktop / Private Hybrid V2
- **Finalidade**: Sistema Privado de Gestão e Inteligência do **Studio RK**

---

## 1. Visão Geral e Princípios Fundamentais

O **KOVIAN 2.0** é projetado como uma aplicação modular e unificada, de alta confiabilidade, sem lógica multi-empresa ou comercial ativa em tempo de execução para o Studio RK. 

### Princípios Arquiteturais Centrais
1. **Single Source of Truth (Fonte Canônica da Verdade)**: O banco de dados PostgreSQL 16.15 centraliza todas as entidades transacionais, garantindo integridade referencial, conformidade ACID e trilha imutável de auditoria.
2. **Offline-First via Outbox Durável**: O aplicativo desktop não depende de conexão ativa para registrar operações; mutações locais são armazenadas atomicamente em arquivo durável (`%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json`) e sincronizadas por lotes ordenados idempotentes.
3. **Fail-Closed Security**: Se qualquer verificação de segurança falhar (token loopback inválido, ausência de contexto de tenant, falha de integridade SHA-256 ou assinatura Ed25519 corrompida), a operação é bloqueada imediatamente.
4. **Governança Humana em Ações Críticas**: A inteligência artificial (KOVI AI / Treinador Ruan IA) e integrações externas (MFIT) operam exclusivamente sob o modelo de preparação/rascunho (`DRAFT` / `PREVIEWED`), exigindo confirmação humana explícita antes de qualquer ativação (`ACTIVE`) ou exportação.

---

## 2. Camadas do Sistema

```mermaid
flowchart TD
    subgraph Presentation["Camada de Apresentação (Desktop & Web)"]
        Tauri["Tauri 2 Shell (Rust IPC + Webview2)"]
        UI["React 18 + TypeScript + Vite 6 (Studio RK Design System)"]
        Bridge["desktopBridge.ts (Loopback Client + Outbox Queue)"]
        UI --> Bridge
        Tauri --> Bridge
    end

    subgraph Application["Camada de Aplicação & Serviços"]
        Filters["DesktopLocalAuthenticationFilter / JwtAuthenticationToken"]
        Aspect["TenantTransactionAspect (@TenantScoped)"]
        AppServices["Services: TenantAccessService, HybridAiRouterService, MfitIntegrationAdapterService, KovianAutoUpdateService"]
        Bridge --> Filters
        Filters --> Aspect
        Aspect --> AppServices
    end

    subgraph Domain["Camada de Domínio & Regras de Negócio"]
        StudioRK["Domínio Studio RK: Clientes, Agenda, Contratos, Sessões, Finanças, Retenção"]
        TrainerDomain["Domínio Treinador Ruan: Alunos, Planos de Treino, Sessões, Avaliações, Nutrição"]
        AppServices --> StudioRK
        AppServices --> TrainerDomain
    end

    subgraph Infrastructure["Camada de Infraestrutura & Persistência"]
        DB["PostgreSQL 16.15 (Flyway V1–V30 + ENABLE ROW LEVEL SECURITY)"]
        Vault["WindowsDpapiCredentialVault (ProtectedData CurrentUser + AES-256-GCM)"]
        Backup["Disaster Recovery KVN2 (AES-256-GCM-PBKDF2-SHA256)"]
        StudioRK --> DB
        TrainerDomain --> DB
        AppServices --> Vault
        DB --> Backup
    end
```

---

## 3. Limites e Responsabilidades dos Módulos

| Módulo | Responsabilidade | Entidades Principais | Interfaces / APIs |
|---|---|---|---|
| **Gestão de Clientes** | Cadastro e ciclo de vida dos alunos | `customers` | `CustomerController` (`/customers`) |
| **Agenda & Sessões** | Horários, fuso IANA, turmas, lotação e lista de espera | `bookings`, `scheduled_sessions`, `session_enrollments` | `BookingController`, `ScheduledSessionController` |
| **Serviços & Contratos** | Catálogo de planos e assinaturas Studio RK | `services`, `membership_contracts` | `ServiceController`, `MembershipController` |
| **Financeiro Gerencial** | Partidas dobradas, DRE/Caixa com BigDecimal, estornos auditados | `finance_accounts`, `finance_journal_entries`, `finance_documents` | `EnterpriseFinanceController` (`/finance`) |
| **CRM & Retenção** | Alertas de evasão, assiduidade e métricas de fidelização | `customers`, `bookings`, `trainer_session_logs` | `RetentionInsightsController` (`/crm/insights`) |
| **Treinador Ruan IA** | Prescrição esportiva, avaliações físicas e Nutrição Inteligente | `trainer_student_profiles`, `trainer_workout_plans`, `trainer_nutrition_plans` | `TrainerModuleController` (`/trainer`) |
| **KOVI AI Router** | Inteligência híbrida, redação de PII e fallback offline | `trainer_ai_routing_ledger` | `HybridAiRouterService` |
| **MFIT Adapter** | Catálogo de 18 capacidades governadas e reconciliação de origem | `trainer_mfit_sync_operations` | `MfitIntegrationAdapterService` |
| **KOVIAN Auto Update** | Atualização segura desktop com Ed25519, SHA-256 e anti-downgrade | `updater-state.v1.json` | `KovianAutoUpdateService` |
| **Outbox Durável** | Fila offline local ordenada com dead-letter e retry | `hybrid_client_sync_ledger` | `desktopBridge.ts` + `/trainer/sync/batch` |

---

## 4. Estratégia de Persistência e Isolamento Transacional

- **Conexões e Pooling**: HikariCP com validação contínua e timeout de 30s.
- **Isolamento de Tenant via RLS**:
  - Toda operação de negócio passa pelo `TenantTransactionAspect` marcado pela anotação `@TenantScoped`.
  - O aspect invoca `set_config('kovian.tenant_id', ?, true)`, que vincula o ID do Studio RK à transação ativa (`LOCAL`).
  - O PostgreSQL filtra nativamente as linhas via política `kovian_tenant_isolation`:
    ```sql
    USING (tenant_id = nullif(current_setting('kovian.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = nullif(current_setting('kovian.tenant_id', true), '')::uuid)
    ```
- **Concorrência e Idempotência**:
  - Operações que alteram saldos contábeis ou capacidade de turmas utilizam locks pessimistas (`SELECT ... FOR UPDATE`).
  - Requisições críticas (pagamentos, agendamentos, previews MFIT e lotes Outbox) exigem `idempotencyKey` única por workspace. Replays retornam a resposta original auditada sem duplicar efeitos colaterais.

---

## 5. Sincronização Híbrida e Resiliência Offline

- **Comandos suportados no Outbox**: `UPSERT_STUDENT`, `UPSERT_WORKOUT`, `UPSERT_SESSION`, `RECORD_ASSESSMENT`, `UPSERT_NUTRITION`.
- **Garantias**:
  1. **Persistência em Disco**: O cliente grava os comandos em `%LOCALAPPDATA%\KOVIAN\outbox\hybrid-outbox.v1.json` via escrita atômica `.json.tmp` antes de qualquer envio.
  2. **Sequenciamento**: Cada comando recebe um `sequenceNumber` estritamente monotônico.
  3. **Backoff Exponencial com Jitter**:
     $$\text{delay} = \min(60000, 1000 \times 2^{\text{retryCount}}) \pm \text{jitter}(0, 500\text{ms})$$
  4. **Proteção contra Falhas Persistentes**: Ao atingir 5 tentativas consecutivas (`retryCount >= 5`), o comando transita para status `DEAD_LETTER`.
  5. **Reprocessamento Seguro**: O operador pode inspecionar e reprocessar entradas mortas via endpoint governado `POST /trainer/sync/dead-letter/{idempotencyKey}/reprocess`.
