# KOVIAN 2.0 — Catálogo Consolidado de Funcionalidades
## Studio RK | Inventário e Matriz de Rastreabilidade Técnica

**Documento:** `docs/KOVIAN_FEATURE_CATALOG.md`  
**Data da Versão:** 09 de Novembro de 2026  
**Status do Inventário:** **CONCLUÍDO E AUDITADO**  
**Convenção de Estados:**
* `NOT_IMPLEMENTED`: Funcionalidade apenas planejada ou em especificação.
* `PARTIALLY_IMPLEMENTED`: Código parcial existente, mas fluxo incompleto.
* `INTEGRATION_PENDING`: Módulo implementado internamente, mas desconectado de outros fluxos.
* `TESTED`: Coberto por testes unitários ou de integração automatizados.
* `HOMOLOGATED`: Validado de ponta a ponta com evidências comprovadas.
* `BLOCKED`: Impedido por dependência externa ou decisão operacional.

---

## 1. DOMÍNIO: CUSTOMER (ALUNOS & CRM)

### FEAT-CUST-01: Cadastro e Manutenção Canônica de Alunos
* **Domínio:** Customer
* **Descrição:** Gestão do ciclo de vida cadastral do aluno no Studio RK (nome, e-mail, telefone, data de nascimento, observações e status ativo/inativo).
* **Backend Relacionado:** `CustomerController.java`, `CustomerService.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/customers`, `POST /api/tenants/{tenantSlug}/customers`, `PATCH /api/tenants/{tenantSlug}/customers/{customerId}`
* **Frontend Relacionado:** `AuthGate.tsx` (seção Alunos)
* **Tabelas / Migrations:** `public.customers` (V1)
* **Testes Relacionados:** `tests/daily-operations-contract.test.mjs`, `CustomerControllerTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Aluno persistido com isolamento por `tenant_id`, telefone com máscara nacional, unicidade de contato ativo.

### FEAT-CUST-02: Importação em Lote via CSV
* **Domínio:** Customer
* **Descrição:** Carga em lote de alunos legados do Studio RK a partir de planilhas CSV com tratamento de duplicidades.
* **Backend Relacionado:** `CustomerController.java`
* **Endpoints:** `POST /api/tenants/{tenantSlug}/customers/import-csv`
* **Frontend Relacionado:** `src/components/CsvImportModal.tsx`
* **Tabelas / Migrations:** `public.customers` (V1)
* **Testes Relacionados:** `tests/customer-csv-import-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Importação com prevenção de injeção de fórmulas CSV, tolerância a acentuação UTF-8 e sanitização.

### FEAT-CUST-03: Gestão de Dependentes e Responsáveis (Funcional Kids)
* **Domínio:** Customer
* **Descrição:** Vínculo de alunos menores com seus responsáveis legais para aulas infantis.
* **Backend Relacionado:** `CustomerController.java`
* **Endpoints:** `GET/POST /api/tenants/{tenantSlug}/customers/{id}/guardians`, `GET .../dependents`
* **Frontend Relacionado:** `AuthGate.tsx`
* **Tabelas / Migrations:** `public.customer_guardians` (V35)
* **Testes Relacionados:** `tests/daily-operations-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Vínculo bidirecional validado por tenant com verificação de maioridade.

---

## 2. DOMÍNIO: SCHEDULING (AGENDA, TURMAS E PRESENÇA)

### FEAT-SCHED-01: Gestão de Turmas e Capacidade de Sala
* **Domínio:** Scheduling
* **Descrição:** Configuração de turmas regulares do Studio RK, limites de alunos simultâneos e controle de ocupação.
* **Backend Relacionado:** `ScheduledSessionController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/scheduled-sessions`, `POST .../scheduled-sessions`
* **Frontend Relacionado:** `src/components/SessionAttendancePanel.tsx`, `AuthGate.tsx`
* **Tabelas / Migrations:** `public.scheduled_sessions`, `public.session_enrollments` (V1)
* **Testes Relacionados:** `tests/session-attendance.test.mjs`, `TenantAndSessionPostgresIntegrationTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Lotação máxima respeitada sem sobreposição de horário no mesmo espaço físico.

### FEAT-SCHED-02: Registro de Presença e Controle de Faltas
* **Domínio:** Scheduling
* **Descrição:** Chamada operacional das turmas, registro de check-in em tempo real e cômputo de faltas.
* **Backend Relacionado:** `ScheduledSessionController.java`
* **Endpoints:** `POST /api/tenants/{tenantSlug}/scheduled-sessions/{sessionId}/roster/{enrollmentId}/checkin`
* **Frontend Relacionado:** `src/components/SessionAttendancePanel.tsx`
* **Tabelas / Migrations:** `public.session_enrollments` (V1, V32)
* **Testes Relacionados:** `tests/customer-monthly-attendance.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Presença marcada reflete imediatamente no contador de aulas mensais do aluno.

### FEAT-SCHED-03: Agendamento Pontual e Aulas Experimentais
* **Domínio:** Scheduling
* **Descrição:** Agendamento de atendimentos individuais ou experimentais com profissionais do Studio RK.
* **Backend Relacionado:** `BookingController.java`, `PublicBookingController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/bookings`, `POST .../bookings`, `POST .../bookings/{id}/cancel`
* **Frontend Relacionado:** `AuthGate.tsx`, `src/PublicBookingPage.tsx`
* **Tabelas / Migrations:** `public.bookings` (V1, V14)
* **Testes Relacionados:** `tests/booking-api-contract.test.mjs`, `BookingControllerTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Validação de conflitos de horário com cancelamento auditado.

---

## 3. DOMÍNIO: MEMBERSHIP (CONTRATOS E PLANOS)

### FEAT-MEMB-01: Gestão de Contratos de Alunos
* **Domínio:** Membership
* **Descrição:** Vinculação de alunos aos planos mensais, trimestrais ou semestrais com controle de vigência.
* **Backend Relacionado:** `MembershipController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/memberships/contracts`, `POST .../memberships/contracts`
* **Frontend Relacionado:** `AuthGate.tsx`
* **Tabelas / Migrations:** `public.membership_contracts` (V1, V32)
* **Testes Relacionados:** `tests/customer-monthly-attendance.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Contrato ativo impõe limite semanal/mensal de frequência no scheduling.

### FEAT-MEMB-02: Banco de Créditos de Reposição (Makeup Credits)
* **Domínio:** Membership
* **Descrição:** Concessão e resgate de créditos de aula quando o aluno cancela com antecedência permitida.
* **Backend Relacionado:** `MakeupCreditController.java`
* **Endpoints:** `POST /api/tenants/{tenantSlug}/customers/{id}/makeup-credits/grants`, `.../redemptions`
* **Frontend Relacionado:** `src/components/GuidedMakeupBookingModal.tsx`, `src/MakeupCreditsPanel.tsx`
* **Tabelas / Migrations:** `public.customer_makeup_credits` (V5, V6)
* **Testes Relacionados:** `tests/makeup-credit-api-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Saldo nunca negativo, validade configurada e débito no agendamento de reposição.

---

## 4. DOMÍNIO: FINANCE (FINANCEIRO GERENCIAL)

### FEAT-FIN-01: Livro Razão Contábil por Partidas Dobradas
* **Domínio:** Finance
* **Descrição:** Lançamentos contábeis balanceados com precisão em `BigDecimal` para controle do Studio RK.
* **Backend Relacionado:** `EnterpriseFinanceController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/finance/accounts`, `POST .../finance/accounts`, `GET .../journals`
* **Frontend Relacionado:** `AuthGate.tsx` (seção Dinheiro)
* **Tabelas / Migrations:** `public.finance_accounts`, `public.finance_journal_entries` (V13)
* **Testes Relacionados:** `tests/unified-navigation-contract.test.mjs`, `EnterpriseFinanceControllerTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Nenhum saldo fictício exibido; débitos e créditos estritamente balanceados.

### FEAT-FIN-02: Contas a Receber e Baixas de Mensalidades
* **Domínio:** Finance
* **Descrição:** Controle de cobranças em aberto, vencimentos e registro manual/automático de recebimentos.
* **Backend Relacionado:** `EnterpriseFinanceController.java`, `CustomerPaymentController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/finance/documents`, `POST .../finance/documents/{id}/settle`
* **Frontend Relacionado:** `src/CustomerPaymentsPanel.tsx`, `AuthGate.tsx`
* **Tabelas / Migrations:** `public.finance_documents`, `public.customer_payment_charges` (V4, V13)
* **Testes Relacionados:** `tests/customer-payment-ledger-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Baixa gera lançamento de caixa e liquida saldo devedor do aluno.

---

## 5. DOMÍNIO: TRAINER (TREINAMENTO & SESSÕES)

### FEAT-TRN-01: Fichas de Treino e Prescrição Esportiva
* **Domínio:** Trainer
* **Descrição:** Montagem e personalização de rotinas de treino (divisões A/B/C, séries, repetições, cargas e intervalos).
* **Backend Relacionado:** `TrainerModuleController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/trainer/workouts`, `POST .../trainer/workouts`
* **Frontend Relacionado:** `src/components/TrainerModulePanel.tsx`
* **Tabelas / Migrations:** `public.trainer_workout_plans`, `public.trainer_exercises` (V29, V30)
* **Testes Relacionados:** `tests/trainer-ruan-module-contract.test.mjs`, `TrainerModuleControllerTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Ficha vinculada ao aluno com histórico de versões anteriores preservado.

### FEAT-TRN-02: Registro de Sessões e Cargas Executadas
* **Domínio:** Trainer
* **Descrição:** Acompanhamento do que o aluno efetivamente executou na sessão presencial.
* **Backend Relacionado:** `TrainerModuleController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/trainer/sessions`, `POST .../trainer/sessions`
* **Frontend Relacionado:** `src/components/TrainerModulePanel.tsx`
* **Tabelas / Migrations:** `public.trainer_sessions` (V29)
* **Testes Relacionados:** `tests/trainer-ruan-module-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Registro temporal de cargas e feedback do aluno pós-treino.

---

## 6. DOMÍNIO: ASSESSMENT (AVALIAÇÃO E EVOLUÇÃO FÍSICA)

### FEAT-ASM-01: Anamnese Inicial de Primeiro Acesso
* **Domínio:** Assessment
* **Descrição:** Levantamento do histórico de saúde, lesões, cirurgias, medicamentos, dores e objetivos do aluno.
* **Backend Relacionado:** `TrainerEvolutionController.java`, `PublicAssessmentController.java`
* **Endpoints:** `GET/POST /api/tenants/{tenantSlug}/trainer/evolution/students/{id}/anamnesis`
* **Frontend Relacionado:** `src/components/KovianAiEvolutionPanel.tsx`, `src/PublicAssessmentPage.tsx`
* **Tabelas / Migrations:** `public.trainer_anamnesis` (V41)
* **Testes Relacionados:** `tests/kovian-ai-evolution-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Armazenamento seguro com FORCE RLS e preenchimento via link público ou presencial.

### FEAT-ASM-02: Avaliação Física Completa (Pollock 3/7 Dobras + Circunferências)
* **Domínio:** Assessment
* **Descrição:** Protocolos antropométricos clássicos, percentual de gordura, 5 circunferências e fotos com consentimento.
* **Backend Relacionado:** `TrainerModuleController.java`, `TrainerEvolutionController.java`
* **Endpoints:** `GET/POST /api/tenants/{tenantSlug}/trainer/assessments`
* **Frontend Relacionado:** `src/components/PhysicalAssessmentsPanel.tsx`
* **Tabelas / Migrations:** `public.trainer_physical_assessments` (V29, V41)
* **Testes Relacionados:** `tests/kovian-ai-evolution-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Cálculo matemático exato de densidade corporal e circunferências em cm.

### FEAT-ASM-03: Acompanhamento Quinzenal (Check-in 15 Dias)
* **Domínio:** Assessment
* **Descrição:** Coleta periódica rápida (peso atual, escala de disposição, adesão ao treino, percepção da dieta e relato de dores).
* **Backend Relacionado:** `TrainerEvolutionController.java`, `PublicAssessmentController.java`
* **Endpoints:** `POST /api/public/assessment-forms/{token}/checkin`
* **Frontend Relacionado:** `src/PublicAssessmentPage.tsx`, `src/components/FortnightlyCheckinsPanel.tsx`
* **Tabelas / Migrations:** `public.trainer_wellness_checkins` (V40)
* **Testes Relacionados:** `tests/fortnightly-nutrition-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Check-in adicionado ao histórico sem sobrescrever registros passados.

### FEAT-ASM-04: Formulário Público Sem Portal via Token Criptográfico
* **Domínio:** Assessment
* **Descrição:** Envio de link WhatsApp para o aluno preencher anamnese/check-in sem precisar criar senha ou instalar app.
* **Backend Relacionado:** `AssessmentTokenService.java`, `PublicAssessmentController.java`
* **Endpoints:** `POST .../generate-token`, `GET /api/public/assessment-forms/{token}`
* **Frontend Relacionado:** `src/PublicAssessmentPage.tsx`
* **Tabelas / Migrations:** `public.trainer_assessment_tokens` (V41)
* **Testes Relacionados:** `tests/kovian-ai-evolution-contract.test.mjs`, `AssessmentTokenServiceTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Token de 32 bytes seguro, persistido exclusivamente por hash SHA-256, consumo atômico de uso único.

---

## 7. DOMÍNIO: NUTRITION (NUTRIÇÃO SUPERVISIONADA)

### FEAT-NUT-01: Perfil Nutricional e Hábitos Alimentares
* **Domínio:** Nutrition
* **Descrição:** Registro de rotina de refeições, preferências, alergias, intolerâncias e restrições informadas pelo aluno.
* **Backend Relacionado:** `TrainerModuleController.java`
* **Endpoints:** `GET/POST /api/tenants/{tenantSlug}/trainer/nutrition/profiles`
* **Frontend Relacionado:** `src/components/NutritionModulePanel.tsx`
* **Tabelas / Migrations:** `public.trainer_nutrition_profiles` (V42)
* **Testes Relacionados:** `tests/fortnightly-nutrition-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Registro consentido pelo aluno com isolamento RLS.

### FEAT-NUT-02: Planos Nutricionais com Validação Profissional Externa
* **Domínio:** Nutrition
* **Descrição:** Gestão de planos alimentares com imutabilidade de versões e exigência legal de CRN e nome da nutricionista.
* **Backend Relacionado:** `TrainerModuleController.java`
* **Endpoints:** `GET/POST /api/tenants/{tenantSlug}/trainer/nutrition/plans`, `.../{id}/approve`
* **Frontend Relacionado:** `src/components/NutritionModulePanel.tsx`
* **Tabelas / Migrations:** `public.trainer_nutrition_plans`, `public.trainer_nutrition_plan_versions` (V30, V42)
* **Testes Relacionados:** `tests/fortnightly-nutrition-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Plano só é ativado com status `APPROVED` se houver nutricionista, CRN válido e data de aprovação registrada.

---

## 8. DOMÍNIO: COMMUNICATION (MENSAGERIA WHATSAPP)

### FEAT-COMM-01: Conexão e Monitoramento de Instâncias WhatsApp
* **Domínio:** Communication
* **Descrição:** Conexão nativa com Evolution API v2 para gerenciamento da instância do Studio RK e leitura de QR Code.
* **Backend Relacionado:** `WhatsAppTenantController.java`, `EvolutionApiClient.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/whatsapp/status`, `POST .../whatsapp/connect`
* **Frontend Relacionado:** `src/components/MessagesModulePanel.tsx`
* **Tabelas / Migrations:** `public.whatsapp_instances` (V39)
* **Testes Relacionados:** `tests/whatsapp-evolution-contract.test.mjs`, `EvolutionApiClientTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Instância isolada por tenant, segredos cifrados no cofre DPAPI, SSRF protection ativa.

### FEAT-COMM-02: Conversas, Mensagens e Outbox Transacional
* **Domínio:** Communication
* **Descrição:** Central de atendimento e envio de notificações via WhatsApp com fila outbox e retentativas exponenciais.
* **Backend Relacionado:** `WhatsAppTenantController.java`, `WhatsAppService.java`
* **Endpoints:** `GET .../whatsapp/conversations`, `POST .../whatsapp/send`
* **Frontend Relacionado:** `src/components/MessagesModulePanel.tsx`
* **Tabelas / Migrations:** `public.whatsapp_conversations`, `public.whatsapp_outbox` (V39)
* **Testes Relacionados:** `tests/whatsapp-evolution-contract.test.mjs`, `WhatsAppServiceTest.java`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Em desenvolvimento opera com `send-enabled: false` (modo simulação), sem disparar mensagens reais.

---

## 9. DOMÍNIO: AI & INTELLIGENCE (KOVIAN IA & ANALYTICS)

### FEAT-AI-01: Motor Determinístico de Analytics de Evolução
* **Domínio:** AI
* **Descrição:** Cálculo matemático puro de deltas de peso, IMC, 5 perímetros corporais, médias de adesão e triagem de atenção.
* **Backend Relacionado:** `PhysicalEvolutionAnalyticsEngine.java`
* **Endpoints:** Invocado internamente por `TrainerEvolutionController.java`
* **Frontend Relacionado:** `src/components/KovianAiEvolutionPanel.tsx`
* **Tabelas / Migrations:** `public.trainer_wellness_checkins`, `public.trainer_physical_assessments`
* **Testes Relacionados:** `PhysicalEvolutionAnalyticsEngineTest.java` (3/3)
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Arredondamento exato `HALF_UP`, categorização estrita em `URGENT`, `HIGH`, `MEDIUM`, `NORMAL`.

### FEAT-AI-02: Recomendações Estruturadas com Aprovação Humana
* **Domínio:** AI
* **Descrição:** Elaboração de ajustes de treino em 10 campos obrigatórios com fluxo estrito de aprovação pelo treinador.
* **Backend Relacionado:** `KovianAiPhysicalEvolutionService.java`, `TrainerRecommendationService.java`
* **Endpoints:** `POST .../ai-recommendation`, `POST .../recommendations/{id}/approve`, `.../reject`
* **Frontend Relacionado:** `src/components/KovianAiEvolutionPanel.tsx`
* **Tabelas / Migrations:** `public.trainer_ai_recommendations` (V41)
* **Testes Relacionados:** `TrainerRecommendationServiceTest.java` (3/3), `tests/kovian-ai-evolution-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Nenhuma alteração é aplicada diretamente pela IA; transição auditada para `APPLIED`.

---

## 10. DOMÍNIO: REPORTING (RELATÓRIOS & IMPRESSÃO)

### FEAT-REP-01: Relatório Executivo de Evolução Studio RK
* **Domínio:** Reporting
* **Descrição:** Emissão de relatório formatado em padrão folha A4 com identidade visual do Studio RK para impressão ou PDF.
* **Backend Relacionado:** `TrainerEvolutionController.java`
* **Endpoints:** `GET /api/tenants/{tenantSlug}/trainer/evolution/students/{id}/reports/generate`
* **Frontend Relacionado:** `src/components/KovianAiEvolutionPanel.tsx` (Modal de Impressão)
* **Tabelas / Migrations:** `public.trainer_evolution_reports` (V41)
* **Testes Relacionados:** `tests/kovian-ai-evolution-contract.test.mjs`
* **Status de Implementação:** `IMPLEMENTED` | **Status de Integração:** `TESTED` | **Status de Homologação:** `HOMOLOGATED`
* **Critério de Aceite:** Gráficos de evolução, deltas calculados, parecer do treinador e formatação CSS `@media print`.

---

## 11. NOVA FUNCIONALIDADE PLANEJADA (ETAPA C)

### FEAT-360-01: Visão Consolidada Aluno 360°
* **Domínio:** Customer / Shared Aggregator
* **Descrição:** Ficha única integrando as 8 dimensões do aluno (Perfil, Agenda, Treino, Avaliações, Nutrição, Financeiro, Comunicação, Inteligência).
* **Backend Planejado:** `Student360Service.java`, `CustomerController.java`
* **Endpoint Planejado:** `GET /api/tenants/{tenantSlug}/customers/{customerId}/student-360`
* **Frontend Planejado:** `src/components/Student360Modal.tsx` acionado diretamente na listagem de alunos
* **Tabelas / Migrations:** Utiliza tabelas existentes via joins indexados por `customer_id` (Zero novas migrations necessárias)
* **Testes Planejados:** `tests/student-360-contract.test.mjs`, `Student360ServiceTest.java`
* **Status de Implementação:** `NOT_IMPLEMENTED` | **Status de Integração:** `INTEGRATION_PENDING` | **Status de Homologação:** `NOT_IMPLEMENTED`
* **Critério de Aceite:** Retornar o snapshot completo e resiliente em menos de 150ms sem chamadas N+1.
