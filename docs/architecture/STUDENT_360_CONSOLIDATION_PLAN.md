# KOVIAN 2.0 — Plano de Consolidação Técnica: Aluno 360°
## Studio RK | Especificação Funcional, Contratos de Dados e Arquitetura de Interface

**Documento:** `docs/architecture/STUDENT_360_CONSOLIDATION_PLAN.md`  
**Data da Versão:** 09 de Novembro de 2026  
**Status:** **ESPECIFICAÇÃO TÉCNICA APROVADA (ETAPA C)**  
**Objetivo:** Unificar as 8 dimensões operacionais do aluno em uma ficha única, resiliente, segura e sem atrito.

---

## 1. VISÃO FUNCIONAL E AS 8 ÁREAS DO ALUNO 360°

O Aluno 360° resolve a fragmentação de navegação identificada na auditoria. Em vez de obrigar o treinador a navegar por 5 módulos isolados na barra lateral, a ficha consolida todos os dados em abas contextuais:

```mermaid
flowchart TD
    CustomerList["Listagem de Alunos / Busca Rápida / Meu Dia"] -->|Clique no Aluno| Student360["Ficha Aluno 360° (Student360Modal)"]
    
    Student360 --> Tab1["1. Perfil (Cadastral & Contatos)"]
    Student360 --> Tab2["2. Agenda (Aulas, Turmas & Frequência)"]
    Student360 --> Tab3["3. Treinamento (Ficha Ativa, Séries & Cargas)"]
    Student360 --> Tab4["4. Avaliações (Anamnese, Dobras & Comparativo)"]
    Student360 --> Tab5["5. Nutrição (Hábitos, Restrições & Plano Validado)"]
    Student360 --> Tab6["6. Financeiro (Contratos, Mensalidades & Vencimentos)"]
    Student360 --> Tab7["7. Comunicação (Histórico WhatsApp & Disparo de Link)"]
    Student360 --> Tab8["8. Inteligência IA (Recomendações, Triagem & Alertas)"]
```

### Detalhamento das 8 Áreas Funcionais:

1. **Aba 1 — Perfil**:
   - Dados pessoais básicos (nome completo, data de nascimento, idade calculada).
   - Contatos auditados (telefone/WhatsApp com link direto, e-mail).
   - Vínculo com responsáveis ou dependentes quando aplicável (módulo Funcional Kids).
   - Status cadastral (`ACTIVE`, `INACTIVE`), data de matrícula e anotações operacionais restritas da equipe.
2. **Aba 2 — Agenda & Presença**:
   - Próximos horários e turmas regulares matriculadas.
   - Histórico das últimas sessões com status (`ATTENDED`, `MISSED`, `CANCELLED`).
   - Saldo de aulas no ciclo mensal (`monthly_class_target` vs aulas realizadas).
   - Banco de créditos de reposição (`makeup credits`) disponíveis e expirados.
3. **Aba 3 — Treinamento**:
   - Ficha de treino ativa com divisão de rotinas (A, B, C), exercícios, séries, repetições e intervalos.
   - Últimas cargas registradas pelo aluno ou treinador.
   - Histórico de fichas arquivadas.
   - Botão de ação rápida: *Prescrever / Editar Treino*.
4. **Aba 4 — Avaliações Físicas & Antropometria**:
   - Resumo da última anamnese inicial (patologias, cirurgias, medicamentos, dores e objetivo primário).
   - Última avaliação física completa (Protocolo Pollock 3/7 dobras, peso, altura, IMC, 5 circunferências corporais).
   - Comparativo temporal dos últimos 6 meses com gráfico simplificado de tendência.
   - Botão de ação rápida: *Gerar Link de Avaliação / Check-in via WhatsApp*.
5. **Aba 5 — Nutrição Supervisionada**:
   - Perfil nutricional (rotina de horários, preferências alimentares, aversões, alergias e intolerâncias).
   - Plano alimentar ativo validado por nutricionista externa parceira (com exibição do nome do profissional e CRN).
   - Botão de ação rápida: *Visualizar / Imprimir PDF Nutricional Studio RK*.
6. **Aba 6 — Financeiro Gerencial**:
   - Situação financeira resumida (`UP_TO_DATE`, `PENDING`, `OVERDUE`).
   - Contrato ativo de adesão (plano, vigência, valor da mensalidade e dia de vencimento).
   - Últimos 5 lançamentos financeiros ou cobranças registradas no livro razão.
   - Botão de ação rápida: *Registrar Baixa Manual de Mensalidade*.
7. **Aba 7 — Comunicação & Mensageria**:
   - Histórico das últimas interações WhatsApp via Evolution API.
   - Status da última notificação enviada (entregue, lida, pendente no outbox).
   - Atalho de conversa rápida e disparo de lembrete com 1 clique.
8. **Aba 8 — Inteligência & Recomendações IA**:
   - Card de Triagem de Risco (`URGENT`, `HIGH`, `MEDIUM`, `NORMAL`) gerado pelo motor determinístico.
   - Histórico de queixas de dores relatadas em check-ins recentes.
   - Recomendações de treino estruturadas em 10 campos aguardando aprovação do treinador (`PENDING`).
   - Botões de governança humana: *Aprovar*, *Editar e Aprovar*, *Rejeitar com Motivo*.

---

## 2. ESPECIFICAÇÃO DO CONTRATO: `Student360View`

O DTO é modelado para garantir **isolamento de falhas parciais**: cada seção possui sua própria estrutura e indicador de status (`AVAILABLE`, `UNAVAILABLE`, `EMPTY`), assegurando que se um subsistema (ex.: WhatsApp) estiver offline, as demais abas carregam instantaneamente.

### 2.1 Contrato TypeScript (`src/lib/api.ts`)
```typescript
export type ModuleSectionStatus = "AVAILABLE" | "UNAVAILABLE" | "EMPTY";

export interface Student360ProfileSection {
  status: ModuleSectionStatus;
  id: string;
  fullName: string;
  email: string | null;
  phone: string | null;
  birthDate: string | null;
  age: number | null;
  active: boolean;
  enrolledAt: string;
  notes: string | null;
  guardiansCount: number;
}

export interface Student360SchedulingSection {
  status: ModuleSectionStatus;
  monthlyTarget: number;
  attendedThisMonth: number;
  missedThisMonth: number;
  makeupCreditsAvailable: number;
  upcomingSessions: Array<{
    sessionId: string;
    title: string;
    startsAt: string;
    roomOrArea: string;
    status: "ENROLLED" | "WAITLIST";
  }>;
  recentAttendance: Array<{
    date: string;
    sessionTitle: string;
    status: "ATTENDED" | "MISSED" | "CANCELLED";
  }>;
}

export interface Student360TrainingSection {
  status: ModuleSectionStatus;
  activeWorkoutPlanId: string | null;
  planTitle: string | null;
  phase: string | null;
  updatedAt: string | null;
  routinesCount: number;
  exercisesSummary: string[];
  lastSessionDate: string | null;
}

export interface Student360AssessmentsSection {
  status: ModuleSectionStatus;
  lastAssessmentDate: string | null;
  currentWeightKg: number | null;
  weightDeltaKg: number | null;
  bmi: number | null;
  anamnesisRecorded: boolean;
  primaryObjective: string | null;
  reportedPains: string[];
  totalAssessmentsCount: number;
}

export interface Student360NutritionSection {
  status: ModuleSectionStatus;
  hasProfile: boolean;
  dietaryRestrictions: string[];
  activePlanId: string | null;
  activePlanTitle: string | null;
  nutritionistValidated: boolean;
  nutritionistName: string | null;
  nutritionistCrn: string | null;
  validatedAt: string | null;
}

export interface Student360FinanceSection {
  status: ModuleSectionStatus;
  financialStanding: "UP_TO_DATE" | "PENDING" | "OVERDUE" | "NO_CONTRACT";
  activeContractTitle: string | null;
  monthlyAmount: string | null;
  currency: string;
  nextDueDate: string | null;
  openDocumentsCount: number;
}

export interface Student360CommunicationSection {
  status: ModuleSectionStatus;
  whatsappConfigured: boolean;
  conversationId: string | null;
  unreadCount: number;
  lastMessageText: string | null;
  lastMessageAt: string | null;
}

export interface Student360AiSection {
  status: ModuleSectionStatus;
  triagePriority: "URGENT" | "HIGH" | "MEDIUM" | "NORMAL";
  triageTags: string[];
  pendingRecommendationsCount: number;
  latestRecommendationId: string | null;
  latestRecommendationSummary: string | null;
}

export interface Student360View {
  customerId: string;
  tenantSlug: string;
  generatedAt: string;
  profile: Student360ProfileSection;
  scheduling: Student360SchedulingSection;
  training: Student360TrainingSection;
  assessments: Student360AssessmentsSection;
  nutrition: Student360NutritionSection;
  finance: Student360FinanceSection;
  communication: Student360CommunicationSection;
  ai: Student360AiSection;
}
```

---

## 3. ESPECIFICAÇÃO DO ENDPOINT AGREGADO (BACKEND)

### 3.1 Rota e Verbo HTTP
* **Endpoint:** `GET /api/tenants/{tenantSlug}/customers/{customerId}/student-360`
* **Controller:** Integrado diretamente ao [`CustomerController.java`](file:///D:/GitHub/kovian/apps/api/src/main/java/com/kovian/api/customer/CustomerController.java).
* **Segurança & Autorização:**
  - Exige papel `OWNER`, `ADMIN` ou `MANAGER` do Studio RK.
  - Executa sob aspecto `@TenantScoped`, vinculando o banco de dados exclusivamente ao `tenant_id` correspondente.
  - Validação estrita: se o `customerId` não pertencer ao tenant resolvido, o sistema falha fechado retornando `404 Not Found`.

### 3.2 Estratégia de Consultas (Zero Chamadas N+1)
O serviço agregador (`Student360Service.java`) **não dispara requisições HTTP internas** nem executa iterações em loop.
Ele orquestra consultas diretas aos repositórios JPA e JdbcTemplate com limites parametrizados:
1. `customerRepository.findByTenantAndId(tenantId, customerId)` (1 query)
2. `sessionEnrollmentRepository.findRecentByCustomer(tenantId, customerId, limit: 5)` (1 query)
3. `trainerWorkoutRepository.findActivePlan(tenantId, customerId)` (1 query)
4. `trainerAssessmentRepository.findLatestWithAnamnesis(tenantId, customerId)` (1 query)
5. `trainerNutritionRepository.findActiveProfileAndPlan(tenantId, customerId)` (1 query)
6. `membershipContractRepository.findActiveWithPendingDocs(tenantId, customerId)` (1 query)
7. `whatsappRepository.findLatestConversationSummary(tenantId, customerId)` (1 query)
8. `aiRecommendationRepository.findPendingAndLatestTriage(tenantId, customerId)` (1 query)

**Tempo total estimado de execução:** Menos de 40ms em banco de dados local PostgreSQL.

### 3.3 Resiliência a Falhas Parciais
Cada bloco de dados do serviço é envolvido por bloco `try-catch` granular:
```java
// Exemplo de resiliência: se o serviço de WhatsApp lançar exceção temporária,
// o restante da ficha é retornado perfeitamente com status UNAVAILABLE na seção communication.
try {
    section = communicationAggregator.buildSection(tenantId, customerId);
} catch (Exception ex) {
    logger.warn("Falha não-bloqueante ao carregar comunicação para aluno {}", customerId, ex);
    section = Student360CommunicationSection.unavailable("Comunicação temporariamente indisponível.");
}
```

---

## 4. ESPECIFICAÇÃO DA INTERFACE (FRONTEND)

### 4.1 Componente: `src/components/Student360Modal.tsx`
* **Design Pattern:** Modal responsivo amplo (`max-width: 1100px`, altura adaptável com scroll interno independente).
* **Navegação:** Cabeçalho fixo com identificação rápida do aluno (Avatar com iniciais, Nome, Idade, Telefone WhatsApp clicável, Tag de Triagem IA e Status de Contrato) e barra de 8 abas horizontais com scroll lateral em telas menores.
* **Pontos de Entrada no Sistema:**
  1. Clique na linha da tabela na tela de **Alunos** (`AuthGate.tsx`).
  2. Clique em qualquer card de aluno na tela **Meu Dia** (`MyDayPanel.tsx`).
  3. Clique nos cards de **Alunos em Atenção** no painel KOVIAN IA (`KovianAiEvolutionPanel.tsx`).
  4. Clique nos participantes da turma no painel de **Presença** (`SessionAttendancePanel.tsx`).

### 4.2 Reutilização Inteligente de Componentes Existentes
Para evitar duplicidade de código (DRY), o modal embute visualizações leves dos componentes já existentes:
- Aba Treino: embute a visualização de fichas de `TrainerModulePanel`.
- Aba Avaliação: embute o comparativo e deltas de `KovianAiEvolutionPanel`.
- Aba Nutrição: embute as preferências alimentares de `NutritionModulePanel`.
- Aba IA: embute os botões de 1 clique de aprovação de `TrainerRecommendationService`.

---

## 5. SEGURANÇA, PRIVACIDADE E CONFORMIDADE COM A LGPD

1. **Minimização de Dados Sensíveis:**
   - Dados médicos da anamnese inicial são visíveis apenas para operadores com perfil autenticado de treinador ou administrador.
   - Tokens públicos criptográficos (`token_hash`) NUNCA são expostos no DTO `Student360View`.
2. **Auditabilidade de Acesso:**
   - Toda consulta à ficha 360° é registrada na tabela `tenant_audit_events` com a ação `STUDENT_360_VIEWED`, gravando o ID do operador e data/hora.
3. **Restrição Nutricional Ética:**
   - Informações nutricionais exibidas na ficha trazem aviso visual claro de que se trata de rotina alimentar informada pelo aluno ou plano elaborado por nutricionista com CRN, sem geração autônoma de dietas por IA.
