# Módulo Nativo: Treinador Ruan IA

O **Treinador Ruan IA** é um módulo interno nativo do único produto **KOVIAN** (arquitetura **KOVIAN Private Hybrid V2** — Desktop Windows Tauri 2 + Web Privada + Backend Cloud/Local Spring Boot). Ele compartilha a mesma aplicação, autenticação governada, API Spring Boot, banco de dados PostgreSQL + Flyway (`V1`–`V30`), trilha de auditoria e políticas RLS do restante da plataforma.

## 1. Domínio Persistido (`V29` e `V30`)

Todas as tabelas possuem `tenant_id UUID NOT NULL`, `ENABLE ROW LEVEL SECURITY` e política `kovian_tenant_isolation` baseada em `current_setting('kovian.tenant_id', true)`:

### Migração `V29__trainer_ruan_native_domain_and_hybrid_ai.sql`
1. `trainer_student_profiles`: perfil esportivo vinculado a `customers(tenant_id, id)` (objetivo, nível de experiência, frequência semanal, duração da sessão, lesões/restrições, acesso a equipamentos, mesociclo ativo e vínculo opcional `mfit_external_student_id`).
2. `trainer_workout_plans`: planos de treino e periodização (`split_code`, `mesocycle_phase`, `status` [`DRAFT`, `ACTIVE`, `ARCHIVED`], `origin` [`MANUAL`, `AI_DRAFT`, `MFIT_IMPORT`], `human_confirmed`, `exercises_json`). A constraint `chk_trainer_workout_active_requires_confirmation` garante no banco de dados que nenhum treino passe para `ACTIVE` sem `human_confirmed = true`.
3. `trainer_session_logs`: histórico de sessões executadas, duração, RPE (1–10), total de séries, volume de carga (`kg`) e aderência.
4. `trainer_physical_assessments`: avaliações físicas e antropométricas (peso, % gordura, massa muscular, cintura, quadril, tórax, notas posturais e síntese comparativa).
5. `trainer_mfit_sync_operations`: livro-razão governado de operações MFIT (`PREVIEWED`, `APPROVED_PENDING_TRANSPORT`, `CANCELLED`, `FAILED`) com `idempotency_key` única por workspace.
6. `trainer_ai_routing_ledger`: auditoria de execuções do roteador híbrido de IA (`WORKOUT_DRAFT`, `PROGRESSION_ANALYSIS`, `ASSESSMENT_COMPARISON`, `STUDENT_FEEDBACK`, `NUTRITION_ORGANIZATION`).

### Migração `V30__trainer_evolution_nutrition_and_hybrid_outbox.sql`
7. `trainer_exercise_catalog`: catálogo estruturado de exercícios por grupo muscular, equipamento, padrão de movimento, dicas biomecânicas e contraindicações.
8. `trainer_nutrition_plans`: planos de Nutrição Inteligente com cálculo basal (Mifflin-St Jeor), TDEE, distribuição de macronutrientes, meta hídrica e governança clínica. A constraint `chk_nutrition_plan_approved_requires_nutritionist` exige no banco que planos em status `APPROVED` possuam `nutritionist_approved = true`, `char_length(btrim(nutritionist_name)) >= 3` e `nutritionist_crn ~ '^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$'`.
9. `hybrid_client_sync_ledger`: livro-razão de sincronização idempotente para clientes Desktop/Web (`WINDOWS_DESKTOP`, `PRIVATE_WEB_PWA`, `MOBILE_WEB`), registrando `sequence_number`, `retry_count`, `base_version`, `applied_version`, `status` (`APPLIED`, `DUPLICATE_IGNORED`, `CONFLICT_DETECTED`, `REJECTED`, `DEAD_LETTER`) e `conflict_reason`.

## 2. Endpoints da API (`TrainerModuleController`)

Todos os endpoints são protegidos por `@TenantScoped`:
- `GET /api/tenants/{tenantSlug}/trainer/overview`
- `GET /api/tenants/{tenantSlug}/trainer/dashboard`
- `GET / POST /api/tenants/{tenantSlug}/trainer/students`
- `GET / POST /api/tenants/{tenantSlug}/trainer/workouts`
- `POST /api/tenants/{tenantSlug}/trainer/workouts/{workoutId}/confirm`
- `GET / POST /api/tenants/{tenantSlug}/trainer/sessions`
- `GET / POST /api/tenants/{tenantSlug}/trainer/assessments`
- `GET / POST /api/tenants/{tenantSlug}/trainer/exercises`
- `POST /api/tenants/{tenantSlug}/trainer/nutrition/calculate`
- `GET / POST /api/tenants/{tenantSlug}/trainer/nutrition/plans`
- `POST /api/tenants/{tenantSlug}/trainer/nutrition/plans/{planId}/approve` (valida CRN estrito `^CRN-[0-9]{1,2}[ /A-Z0-9-]{2,20}$`)
- `POST /api/tenants/{tenantSlug}/trainer/ai/assist`
- `POST /api/tenants/{tenantSlug}/trainer/sync/batch` (processa comandos ordenados por `sequenceNumber`, aplica dead-letter em `retryCount >= 5` e retorna `verifiedState`)
- `GET /api/tenants/{tenantSlug}/trainer/sync/ledger`
- `GET /api/tenants/{tenantSlug}/trainer/mfit/operations`
- `POST /api/tenants/{tenantSlug}/trainer/mfit/preview`
- `POST /api/tenants/{tenantSlug}/trainer/mfit/operations/{operationId}/confirm`
- `POST /api/tenants/{tenantSlug}/trainer/mfit/operations/{operationId}/cancel`
- `GET /api/tenants/{tenantSlug}/trainer/mfit/reconciliation` (sumário de origem `MFIT_ORIGIN` vs `KOVIAN_ORIGIN` e estados `SYNCHRONIZED`, `PENDING`, `CONFLICT_DETECTED`, `REJECTED`)
- `POST /api/tenants/{tenantSlug}/trainer/mfit/operations/{operationId}/reconcile` (resolução governada de conflitos/pendências: `MARK_SYNCHRONIZED`, `MARK_CONFLICT`, `REJECT_OPERATION`, `REQUEUE_PENDING`)
- `POST /api/tenants/{tenantSlug}/trainer/sync/dead-letter/{idempotencyKey}/reprocess` (reprocessamento administrativo seguro de itens `DEAD_LETTER` ou `CONFLICT_DETECTED` no `hybrid_client_sync_ledger`)

## 3. Classificação Oficial das 18 Capacidades MFIT

| Status Oficial | Capacidades | Evidência Técnica |
|---|---|---|
| **Catalogada** | Todas as 18 capacidades listadas em `contracts/mfit-mcp-capability-catalog-v1.json` e `MfitCapabilityCatalog.java` | Contrato JSON + catálogo tipado Java validados em `MfitCapabilityCatalogTest` |
| **Implementada localmente** | `workouts.structure.preview`, `clients.profile.change.preview`, `groups.mutation.preview`, `assessments.Write.preview` e demais operações via `MfitIntegrationAdapterService` | Persistidas em `trainer_mfit_sync_operations` com `SELECT ... FOR UPDATE`, idempotência (`idempotency_key`) e auditoria |
| **Preparada para transporte** | Fluxo `PREVIEWED` -> confirmação humana explícita -> `APPROVED_PENDING_TRANSPORT` | Cofre DPAPI possui slot `MFIT_ACCESS_TOKEN` e máquina de estados aguarda adaptador HTTP/MCP servidor-a-servidor |
| **Conectada** | **Nenhuma (0/18)** | `backendAdapter.status = "not-connected"`; sessão de chat não é compartilhada com o backend |
| **Homologada** | **Nenhuma (0/18)** | `schemaStatus = "unverified"` contra API/MCP oficial MFIT em ambiente de homologação |
| **Operacional** | **Nenhuma (0/18)** | Nenhuma leitura ou escrita externa é executada contra servidores MFIT em produção |
