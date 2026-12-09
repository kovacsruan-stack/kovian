Code, controller contracts and V163 were applied directly to GitHub. No Maven/Testcontainers/CI execution was available in this session, so build/test status is not declared green.

### Next macroblock
Controlled Retrieval/RAG using approved knowledge only, preserving provenance, applicability, limitations and evidence confidence in every retrieval result.


## 2026-09-20 — Macroblock 10 — Controlled Retrieval/RAG

### Goal

Connect the governed Knowledge Engine to a controlled retrieval layer that can safely feed the AI without creating a second knowledge store.

### Implemented

- Added KnowledgeRetrievalService as the canonical retrieval layer over the existing Knowledge Engine.
- Added PostgreSQL full-text retrieval over approved knowledge_chunks.
- Retrieval is restricted to active chunks, active documents, and documents with status APPROVED.
- Added bounded candidate retrieval and a maximum of 50 final results.
- Added contextual filters for concepts, evidence levels and source types.
- Added context-aware reranking using lexical coverage, concept/applicability matches and evidence strength.
- Added evidence-level weighting for guidelines, systematic reviews, meta-analyses, consensus, position stands and other stronger evidence labels.
- Added structured provenance for every result: source, authors, publication year, publisher, URL/license, document, document type/version/status.
- Added applicability, limitations, citation and matched-term data to every result.
- Added POST /api/v1/knowledge/retrieval for ADMIN/TRAINER.
- Added frontend TypeScript contracts and retrieveApprovedKnowledge.
- Replaced the older AI retrieval implementation with an adapter over the canonical Knowledge Engine retrieval service.
- AIRecommendationService continues to use the existing adapter, so recommendations now consume the governed retrieval layer without changing the human-review workflow.
- Added unit coverage for provenance and rejection of non-approved evidence.

### Architectural rule

There is now one retrieval path:
Knowledge Source → Document → Chunk → Governance → Retrieval → Evidence Ranking → AI Context

The old AI retrieval code no longer owns a separate knowledge schema or query model.

### Retrieval boundary

The retrieval layer is still lexical/relational. It is intentionally structured so semantic/vector retrieval can be added later without changing the public AI contract.

No vector extension, embedding provider or external AI provider was introduced in this macroblock.

### Safety boundary

Retrieval does not publish, mutate training, mutate nutrition, or execute AI actions. It only returns governed evidence for downstream reasoning.

### Validation

Code and tests were added directly to GitHub. No Maven/Testcontainers/CI execution was available in this session, so build/runtime status is not declared green.

### Next macroblock

AI Safety Engine integration: use retrieved evidence plus student context to enforce applicability, restrictions, contraindications, referral signals and human-review gates before AI recommendations can be generated or applied.

## 2026-09-20 — Identidade KOVIAN Fitness — FECHADO

A identidade visível do produto foi oficialmente alterada de Team RK/FitHub para **KOVIAN Fitness**.

### Arquitetura de marca

**KOVIAN — Technology Ecosystem**

Produtos futuros planejados, mas ainda não implementados:
- KOVIAN Fitness;
- KOVI AI;
- KOVIAN Finance;
- KOVIAN Business;
- KOVIAN Analytics;
- KOVIAN Marketplace.

Nesta etapa, somente **KOVIAN Fitness** faz parte do produto em implementação.

### Implementado

- identidade centralizada em `frontend/src/config/kovian-brand.ts`;
- logo principal e ícone KOVIAN Fitness adicionados aos assets públicos;
- BrandMark evoluído para suportar KOVIAN + FITNESS;
- shell profissional atualizado para KOVIAN Fitness;
- login e cadastro atualizados;
- landing page atualizada;
- favicon, metadados e PWA atualizados;
- tokens visuais principais atualizados para:
  - fundo `#080B0F`;
  - texto `#FFFFFF`;
  - texto secundário `#AEB7C2`;
  - destaque Fitness `#00D68F`;
- ThemeContext passa a aplicar a identidade KOVIAN como padrão da plataforma;
- branding de unidades continua separado e pode manter identidade própria;
- referências técnicas internas não foram renomeadas para evitar quebra de banco, migrations, pacotes ou histórico.

### Regra arquitetural

A mudança de marca não cria um novo produto ou domínio.

O modelo passa a ser:

KOVIAN
→ KOVIAN Fitness
→ Coaches / Personal Trainers / Students
→ Training / Exercises / Performance / Communication / Management / Analytics

Os futuros produtos do ecossistema devem ser adicionados como domínios independentes e não devem ser acoplados diretamente ao domínio Fitness.

### Validação

As alterações foram aplicadas diretamente na branch `main`. Não houve execução real de build frontend ou CI nesta sessão, portanto a identidade visual foi atualizada no código, mas o build não é declarado aprovado sem execução observável.

### Próximo macrobloco funcional

**AI Safety Engine**, mantendo o roadmap oficial da Fase 1.


## 2026-09-20 — Macroblock 11 — AI Safety Engine (foundation)

### Implemented

- Centralized safety decision logic in `KnowledgeSafetyService`, reusing the existing `knowledge_safety_rules` table instead of creating a second rule store.
- Added a structured `SafetyDecision` result with:
  - generation block decision;
  - referral signal;
  - critical/stop signal;
  - human-readable decision message;
  - compact audit context identifying the matched rules.
- Workout generation now consults the centralized safety decision before calling the AI provider.
- Safety-blocked generation does not call the provider and is recorded in the existing AI generation audit path with `AI_SAFETY_BLOCKED`.
- Added `safety_blocked` AI generation metric.
- Added `V164__ai_safety_engine.sql` with the persistence structure for future first-class safety decision auditing.
- Added focused unit tests for allow/block safety decisions.

### Architectural rule

The Safety Engine is a policy gate around the existing AI/RAG flow:

`Student Context → Approved Retrieval → Safety Decision → AI Generation → Human Review`

No parallel knowledge base, exercise library, workout schema or provider-specific safety implementation was introduced.

### Current boundary

This block establishes the centralized decision gate. The next hardening step is to persist the actual `SafetyDecision` rows through the same service and expose a read-only operational audit endpoint, then expand matching beyond free-text condition strings to governed restrictions/applicability from the Knowledge Engine.

### Validation

Changes were written directly to GitHub. Maven/Testcontainers/CI execution is still not observable in this session, so build and test status are not declared green.

### Next macroblock

First-class AI Safety audit + governed applicability/restriction matching, followed by integration of the resulting safety envelope into AI recommendations and program publication.


## 2026-09-20 — Macroblock 12 — First-class AI Safety Audit & Applicability

### Implemented

- Expanded `ai_safety_decisions` into a first-class audit store with condition, population, age and matched-rule metadata.
- `KnowledgeSafetyService` now persists every safety decision used by workout generation and student recommendations.
- Added a bounded read-only safety audit endpoint:
  - `GET /api/v1/ai/safety/audit`
  - ADMIN can inspect the operational audit globally.
  - TRAINER access is restricted to the trainer's authorized client.
- Student AI recommendations now build the safety envelope from the existing 360° Student Context:
  - age;
  - minor/adult population;
  - governed assessment context;
  - existing `knowledge_safety_rules`.
- Student recommendations are blocked before the AI provider when the safety engine returns a critical/stop/referral decision.
- No second knowledge/rules repository was introduced.

### Security boundary

Safety audit data follows the same trainer/client access policy already used by AI recommendation review and student context. A trainer cannot request the global audit.

### Architectural rule

`Student Context → Governed Evidence → Safety Envelope → AI Recommendation → Human Review`

The safety envelope is now shared by workout generation and 360° student recommendations rather than being implemented independently in each AI flow.

### Validation

GitHub changes were applied directly. CI/Maven execution is not observable in this session, so build and test status remain unverified.

### Next macroblock

Safety envelope expansion into program publication: publication must re-evaluate the approved recommendation against the current safety state and persist the safety snapshot that authorized publication.

## 2026-09-20 — KOVIAN Fitness Branding Consistency Pass

A identidade KOVIAN Fitness já existente foi consolidada também na experiência pública.

### Ajustes finais
- título HTML atualizado para **KOVIAN Fitness**;
- landing page passou a usar o componente centralizado `BrandMark` no header e footer;
- elementos visuais genéricos de marca foram reduzidos na landing, priorizando a identidade KOVIAN;
- paleta principal foi alinhada ao sistema visual KOVIAN, com `#080B0F`, `#FFFFFF`, `#AEB7C2` e `#00D68F`;
- a landing continua consumindo a configuração central `KOVIAN_BRAND`;
- nenhuma rota, autenticação, autorização, regra de negócio ou domínio funcional foi alterado.

### Regra
A marca visível é **KOVIAN Fitness**. Referências técnicas internas, histórico de migrations, pacotes e identificadores de domínio não são renomeados apenas por causa da identidade visual.

### Validação
As alterações foram aplicadas diretamente na branch `main`. Não houve execução local observável de build frontend nesta sessão; portanto o build continua sem declaração de aprovação.


## 2026-09-20 — Macroblock 13 — Safety-Gated Program Publication

### Implemented

- AI program publication now re-evaluates the student's current safety state immediately before creating the workout plan.
- Publication uses the existing KnowledgeSafetyService; no duplicated safety rules were introduced.
- Current student safety context includes:
  - age;
  - minor/adult population;
  - latest assessment anamnesis/posture/neuromotor notes.
- A blocked safety decision prevents program publication.
- Every publication re-check is written to the existing AI safety audit stream.
- Added ai_program_publication_safety_snapshots to persist the exact safety envelope and SHA-256 hash of the approved recommendation content used for publication.
- The snapshot is unique per review and linked to the client, reviewer and recommendation.
- Generic safety rules can now match even when there is no condition text, while condition-specific rules remain context-bound.
- Student recommendation population matching was corrected to use MINOR / ADULT instead of gender.
- Corrected deterministic recommendation consumption of the existing safetySignals context.

### End-to-end AI governance

Student Context → Governed Retrieval → Safety Decision → AI Generation → Human Review → Publication Safety Re-check → Inactive Plan → Final Human Activation

The publication layer never assumes that an earlier approval is permanently safe. It re-checks the current student context at publication time.

### Architectural rule

Approval and publication are separate trust boundaries. A recommendation can be approved and still be blocked at publication if the student's current governed safety context has changed.

### Validation

Changes were applied directly to GitHub. Maven/Testcontainers/CI execution is not observable in this session, so build and test status remain unverified.

### Next macroblock

Complete the operational AI governance surface: expose publication safety snapshots in review/audit views, add explicit stale-context detection between approval and publication, and harden the frontend so blocked/approved/publication states are visible without bypass paths.
## 2026-09-20 — Macroblock 14 — End-to-End AI Governance Surface

### Implemented

- Safety context is now centralized in KnowledgeSafetyService.evaluateCurrentStudent(...).
- AI program approval now captures an approval-time safety snapshot.
- AI program publication requires an approval-time safety snapshot.
- Publication re-evaluates the current student safety state and compares a deterministic safety hash with the approval snapshot.
- If the student's governed safety context changed, publication is rejected and the recommendation must pass through review again.
- Publication captures its own safety snapshot after the re-check succeeds.
- Added GET /api/v1/ai/programs/{reviewId}/safety for the authorized trainer/admin review surface.
- Frontend review panel now exposes approval safety state, publication safety state, blocked/authorized status, population, age, matched safety-rule count and critical/stop/referral signals.
- Frontend publication errors now communicate that a stale or changed safety context requires renewed review.
- Added explicit APPROVAL and PUBLICATION phases to safety snapshots.

### Governance model

Generate → Safety Gate → Human Approval → Approval Safety Snapshot → Current Safety Re-check → Publication Safety Snapshot → Inactive Plan → Final Human Activation

The approval snapshot prevents an approved recommendation from silently crossing a changed safety boundary.

### Architectural rule

Safety state is calculated through the canonical Safety Engine implementation. Publication does not maintain a second interpretation of safety rules.

### Validation

Changes were applied directly to GitHub. Maven/Testcontainers/CI execution is not observable in this session, so build and test status remain unverified.

### Next macroblock

Harden final plan activation and assignment so the inactive AI-generated plan can only become active when its publication safety snapshot is valid and current, then connect the complete lifecycle to the operational audit timeline.

## 2026-09-20 — Macroblock 15 — AI Activation & Assignment Governance

### Implemented

- Added a canonical AIProgramGovernanceService for the final activation boundary.
- AI-generated programs can only be activated when:
  - the originating review is still APPROVED;
  - the review publication_id points to the exact workout plan;
  - APPROVAL and PUBLICATION safety snapshots exist and are not blocked;
  - the current recommendation content hash matches both safety snapshots;
  - the current student safety context produces the same safety hash captured at approval/publication;
  - the published workout-plan fingerprint is unchanged since publication.
- Published AI workout plans now receive a deterministic SHA-256 structural fingerprint covering plan metadata, hierarchy nodes and prescribed exercises.
- Generic WorkoutPlan activation now invokes the AI governance gate only for AI-published programs, preserving the existing activation path for manually authored plans.
- Client assignment now performs the same AI governance re-check before assigning an AI-generated plan to a student.
- Added ai_program_governance_events for authorized and blocked activation attempts.
- Added GET /api/v1/workout-plans/{workoutPlanId}/ai-governance to expose the operational governance timeline to authorized ADMIN/TRAINER users.
- The governance layer records the reason for blocked activation, safety hash, recommendation hash and plan hash for forensic traceability.

### End-to-end lifecycle

Generate → Safety Gate → Human Review → Approval Snapshot → Publication Re-check → Publication Snapshot → Inactive Plan → Activation Governance → Active Plan → Assignment → Student Execution

### Architectural rule

No AI-generated workout plan crosses from inactive publication state to active/assigned state without re-validating the current governed safety context and the integrity of the published program.

### Validation

Changes were applied directly to GitHub. Maven/Testcontainers/CI execution is not observable in this session, so build and test status remain unverified.

### Next macroblock

Move from the AI lifecycle boundary into the operational product surface: strengthen activation/assignment UX, expose the governance state in the trainer workflow, and then consolidate analytics/financial/CRM domains without duplicating existing services.

## 2026-09-20 — Macroblock 16 — Trainer Operational Surface & Analytics Foundation

### Implemented

- Added a trainer portfolio analytics service on top of the existing attendance, adherence, client and workout-plan domains.
- Reused the existing AdherenceService instead of duplicating adherence/streak calculations.
- Added a trainer-scoped operational portfolio endpoint:
  - GET /api/v1/analytics/trainers/me/portfolio
  - configurable analysis window from 7 to 90 days;
  - trainer access is derived from the authenticated trainer.
- Portfolio metrics now include:
  - active clients under the trainer;
  - clients with an active workout plan;
  - clients requiring operational attention;
  - average adherence;
  - completed sessions;
  - total visits;
  - per-client adherence;
  - current/best streak;
  - missed sessions;
  - last visit;
  - active plan;
  - operational status.
- Added frontend service contracts for the operational portfolio.
- Trainer dashboard now surfaces the operational portfolio directly, including:
  - portfolio KPIs;
  - active-plan coverage;
  - average adherence;
  - at-risk/attention count;
  - client operational table;
  - direct navigation to analytics.
- Existing ADMIN analytics and CLIENT experience flows were preserved.

### Operational model

Trainer Dashboard → Portfolio Analytics → Client Signal → Operational Follow-up

The analytics layer is an aggregation surface over existing domain services and repositories. It does not become a second source of truth for attendance, adherence or workout assignments.

### Architectural rule

Analytics may aggregate and interpret existing domain data, but domain ownership remains with the existing workout, attendance, adherence, membership, assessment and client modules.

### Validation

Changes were applied directly to GitHub. Maven/Testcontainers/CI execution is not observable in this session, so build and test status remain unverified.

### Next macroblock

Extend the operational surface from portfolio analytics into actionable client intelligence: unified client 360 analytics, progression/assessment signals, prioritized follow-up queues and governed AI insights, while keeping each domain as the source of truth.

## 2026-09-20 — Macroblock 17 — Client 360 Operational Intelligence

### Implemented

- Added a governed operational intelligence layer on top of the existing Student Context and domain services.
- Added Student360IntelligenceService and endpoint:
  - GET /api/v1/ai/students/{clientId}/intelligence?days=28
  - analysis window constrained to 7–90 days.
- The intelligence layer consolidates existing context from:
  - client profile;
  - workout plans;
  - attendance/adherence;
  - workout execution;
  - assessments;
  - check-ins;
  - existing retention/safety signals.
- Added deterministic operational signals:
  - no active plan;
  - low adherence;
  - moderate adherence;
  - broken attendance streak;
  - missing assessment;
  - stale assessment;
  - recent high-effort/RPE signal;
  - elevated stress check-in;
  - low sleep-quality check-in;
  - existing safety/retention signals.
- Signals contain:
  - code;
  - priority;
  - explanation;
  - recommended professional follow-up;
  - source domain.
- Added aggregate operational status:
  - ON_TRACK
  - MONITOR
  - ATTENTION
  - REVIEW_REQUIRED
- Added frontend contract and Student360IntelligencePanel.
- Integrated the panel into the existing Student 360 workspace.
- The panel explicitly does not change workout prescriptions or execute actions automatically.

### Governance rule

This macroblock is intentionally deterministic. It is an intelligence/triage layer, not an autonomous decision-maker.

Student 360 data -> deterministic signals -> professional review -> optional governed AI/action flow

Existing AI safety, human approval, Action Registry and publication governance remain the source of truth for AI-generated or operational changes.

### Architectural rule

The intelligence layer consumes domain-owned data and must not become a second source of truth. Attendance remains owned by attendance, adherence by the adherence service, assessments by the assessment domain, workouts by the workout domain and safety by the safety engine.

### Validation

Changes were applied directly to GitHub. Maven/Testcontainers/CI execution is not observable in this session, so build and test status remain unverified.

### Next macroblock

Connect prioritized Client 360 signals to the professional follow-up/task ecosystem and expose governed AI copilot context, while preserving human approval for operational changes.
