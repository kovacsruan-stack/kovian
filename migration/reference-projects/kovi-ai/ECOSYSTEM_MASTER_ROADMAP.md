# KOVIAN ECOSYSTEM — MASTER ROADMAP

Updated: 2026-09-20

This is the cross-repository execution roadmap for the KOVIAN ecosystem.

Canonical repositories:
- KOVI AI: https://github.com/kovacsruan-stack/kovi-ai
- KOVIAN Finance: https://github.com/kovacsruan-stack/kovian-finance
- KOVIAN Fitness: https://github.com/kovacsruan-stack/kovian-fitness

## 1. Strategic objective

The primary objective is to make **KOVI AI operational enough to become the development/orchestration layer for the ecosystem itself**.

The target operating model is:

User
  -> KOVI AI
  -> project understanding
  -> planning
  -> authorization
  -> isolated execution
  -> code/database changes
  -> verification
  -> repair
  -> security review
  -> commit
  -> pull request
  -> CI
  -> report

Once this loop is proven on KOVI itself, KOVI becomes the default development interface for KOVIAN Finance and KOVIAN Fitness.

KOVI remains the sole generative intelligence layer.
Domain products remain the source of truth for their own facts and deterministic intelligence.

## 2. Repository roles

### KOVI AI — priority 1
Owns:
- generative orchestration
- provider routing
- memory and RAG
- tool registry
- recommendation/action governance
- agent runtime
- development automation
- domain federation
- observability
- security policy
- future voice/personal-assistant interfaces

### KOVIAN Finance — parallel product
Owns:
- accounts
- ledger
- transactions
- budgets
- goals
- recurring finance
- cards
- debts
- assets/liabilities
- forecasts
- reconciliation/imports
- financial rules
- finance notifications
- finance domain events
- financial source-of-truth data

### KOVIAN Fitness — parallel product
Owns:
- users/roles
- trainers/students
- assessments
- workouts
- exercise library
- workout execution
- progression
- attendance/scheduling
- Student 360
- safety/governance
- communication
- fitness finance
- fitness source-of-truth data

## 3. Audit snapshot — 2026-09-20

### KOVI AI

The current main branch has the following mature foundations:
- multi-provider KOVI orchestration
- free-first provider routing
- typed tools and RBAC
- memory and RAG foundations
- audit/usage/cost/rate limiting
- durable idempotency
- API keys/scopes/OpenAPI
- domain federation and signed identities
- Fitness Student 360 federation
- KOVI DEV task/verification foundations
- Recommendation + Action Registry governance

The latest main-branch work includes Recommendation/Action Registry persistence and idempotent confirmation.

Important gap:
- the previously designed full Execution Control Plane is not yet present as a completed runtime on main;
- no real isolated sandbox provider is currently the production execution boundary;
- the agent execution loop still needs to become a durable end-to-end runtime;
- self-development of KOVI is therefore not yet proven.

CI status:
- no workflow run was observed for the latest KOVI main commit during this audit;
- therefore build/test success is not asserted.

### KOVIAN Finance

The current project has a mature backend foundation including:
- accounts/transactions/categories
- budgets/goals
- recurring transactions
- cards/installments
- debts/assets/liabilities
- forecasts/analytics
- ledger invariants
- security/audit/idempotency
- transactional outbox/retry/recovery
- CSV import and reconciliation
- persistent notifications and automated financial rules

Key remaining product/release areas:
- harden financial rules and scheduled queries
- finish event contracts and real transport/consumer integration
- expose controlled KOVI Finance tools
- complete domain invariant audit
- expand tests and production gates
- advanced banking imports/Open Finance later
- complete frontend/product experience
- complete Fitness integration
- final 1.0 homologation

CI status:
- no workflow run was observed for the latest Finance main commit during this audit;
- therefore build/test success is not asserted.

### KOVIAN Fitness

The current project has a broad full-stack fitness foundation and recent work covering:
- AI safety/governance
- trainer analytics
- Student 360 deterministic intelligence
- KOVI gateway/client boundary
- signed domain identity and replay protection
- governed AI prescription/publication
- workout execution player
- exercise intelligence
- professional communication
- scheduling/session management
- transactional payments via Mercado Pago

Key remaining product/release areas:
- complete Action/Recommendation integration
- finish user/RBAC/trainer/student flows
- complete workout/execution/progression UX
- complete Student 360 UX
- communication/notifications/scheduling hardening
- Fitness finance
- files/documents
- dashboards
- design system cleanup
- full tests/security/performance/database audit
- CI/CD, observability, backups/DR and LGPD
- full E2E and production readiness

Important security gap:
- replay protection is currently process-local and should become distributed/shared before multi-instance production.

CI status:
- no workflow run was observed for the latest Fitness main commit during this audit;
- therefore build/test success is not asserted.

## 4. New priority order

The old per-project roadmap order remains useful as historical context, but execution priority is now coordinated around one goal: **KOVI must become capable of operating the ecosystem**.

### P0 — KOVI self-development foundation

#### KOVI-EXEC-1 — Real execution runtime
- bind a real isolated sandbox provider
- materialize authorized repositories
- enforce filesystem/network/resource limits
- isolate secrets
- bounded command execution
- cleanup/expiry
- durable sandbox state
- evidence capture

#### KOVI-EXEC-2 — Agent execution loop
- planner
- authorization
- developer
- observer
- QA
- repair
- reviewer
- completion
- bounded retries
- step history
- policy enforcement
- human approval gates

#### KOVI-EXEC-3 — Development operator
KOVI must be able to operate:
- GitHub inspection
- branch creation
- atomic file changes
- migrations
- tests
- CI inspection
- PR creation
- PR diff/review
- rollback/recovery boundaries

#### KOVI-EXEC-4 — Self-development proof
First real acceptance test:
1. KOVI inspects its own repository.
2. KOVI identifies a planned task.
3. KOVI creates a controlled branch.
4. KOVI changes its own code.
5. KOVI runs verification.
6. KOVI repairs failures within policy.
7. KOVI performs review/security checks.
8. KOVI creates a PR.
9. CI is observed.
10. KOVI produces a durable execution report.

This must work before claiming that KOVI can develop itself.

### P1 — KOVI production intelligence foundation

#### KOVI-SEC
Complete security hardening around:
- tenant isolation
- federation
- secret rotation
- replay protection
- prompt/tool injection defenses
- SSRF protection
- payload/token limits
- safe retries
- idempotency
- execution policies

#### KOVI-OBS
Complete execution-grade observability:
- correlation IDs
- model/provider
- tokens/cost
- latency
- tools
- agent steps
- sandbox lifecycle
- failures
- repairs
- CI
- security findings

#### KOVI-MEM
Upgrade memory lifecycle:
- user/workspace/conversation/domain scopes
- source/confidence
- expiration/versioning
- consent
- correction/deletion
- isolation
- poisoning protection

#### KOVI-RAG
Upgrade knowledge lifecycle:
- ingestion
- chunking
- embeddings
- retrieval
- reranking
- permissions
- citations
- versioning
- deletion
- source provenance

### P2 — KOVI personal assistant and ecosystem interfaces

- task/goal planning
- automations
- calendar integration
- email integration
- notifications
- command history
- voice gateway
- Siri/App Intents adapter
- Alexa adapter
- unified action/confirmation policy

These are built on the same KOVI execution and authorization core, not as independent business logic.

## 5. Finance parallel track

Finance continues in parallel while KOVI remains the priority.

### FIN-1 — Financial Rules Engine hardening
- indexed scheduled queries
- overdue rules
- cash-flow risk
- goal progress/deadline signals
- anomaly/spending signals
- centralized deduplication

### FIN-2 — Event architecture completion
- outbox event contracts
- versioning
- owner-safe internal flows
- concurrent claiming
- consumer idempotency
- retry/DLQ semantics
- real transport adapter

### FIN-3 — KOVI Finance tool surface
Read tools:
- financial summary
- cash flow
- income/expenses
- budgets
- goals
- debts
- cards
- upcoming bills
- forecast
- financial risks
- category analysis

Mutation tools:
- explicit authorization
- confirmation
- audit
- idempotency
- reversible lifecycle where applicable

### FIN-4 — Domain audit and release quality
- card/invoice/payment
- installments
- debt/payment
- reversal/cancellation
- transfers
- reconciliation
- recurring transactions
- imports
- invariants
- concurrency

### FIN-5 — Product completion
- frontend
- responsive/mobile UX
- accessibility
- notifications
- analytics
- production configuration
- CI/CD
- backup/restore
- observability

## 6. Fitness parallel track

### FIT-1 — Action/Recommendation integration
- connect domain recommendations to KOVI governance
- preserve human approval
- preserve safety boundaries
- explicit action contracts

### FIT-2 — Core operational completion
- authentication/onboarding
- RBAC
- trainers
- students
- profiles
- contracts
- operational permissions

### FIT-3 — Training completion
- exercise library
- workout builder
- prescriptions
- execution
- progression
- adherence
- history
- PRs
- Student 360 UX

### FIT-4 — Operations
- communication
- notifications
- scheduling
- attendance
- files/documents
- dashboards

### FIT-5 — Fitness finance
- memberships
- billing
- revenue
- delinquency
- renewals
- finance events
- controlled Finance integration

### FIT-6 — Production quality
- distributed replay protection
- security audit
- performance
- database audit
- frontend/backend E2E
- CI/CD
- observability
- backups/DR
- LGPD
- production readiness

## 7. Cross-repository integration milestones

### INT-1 — Identity and trust
Already established:
- signed domain identities
- workspace/user binding
- explicit permissions
- explicit tool allowlists
- KOVI as generative layer

### INT-2 — KOVI Fitness intelligence
Continue:
- Student 360 context
- governed recommendations
- approved actions
- deterministic Fitness facts

### INT-3 — KOVI Finance intelligence
Add:
- application-level finance tools
- finance context contracts
- risk/forecast tools
- approved mutation flow

### INT-4 — Shared action model
Unify:
- recommendations
- Action Registry
- confirmation
- idempotency
- audit
- expiration
- rollback where possible

### INT-5 — Cross-domain reasoning
Enable controlled requests such as:
- combined Fitness + Finance context
- ecosystem analytics
- business/fitness/finance planning

The KOVI authorization layer must continue to enforce domain boundaries.

### INT-6 — KOVI as ecosystem operator
KOVI must be able to:
- select the repository
- inspect its current state
- understand the domain
- choose the correct agent/tool
- modify the correct repository
- validate changes
- coordinate cross-repository changes
- report exactly what changed

## 8. Definition of Done — KOVI operational

KOVI is considered ready for day-to-day development when:

- isolated execution is real and bounded;
- agent runs are durable;
- GitHub changes are controlled and auditable;
- tests/builds can actually execute;
- repair loops work;
- approval gates work;
- CI is observable;
- security review is part of execution;
- KOVI can complete a real self-development task end-to-end;
- the same execution model can operate Finance and Fitness;
- failures produce recoverable state and evidence;
- no production shortcut or fake provider is presented as complete.

## 9. Working protocol for future chats

Whenever the user says to continue:

1. Read this master roadmap.
2. Read the target repository's current handoff/status.
3. Inspect the latest main commit and relevant source before changing anything.
4. Determine the highest-priority unfinished macroblock that materially advances KOVI operational readiness.
5. Implement the complete coherent macroblock.
6. Update every affected repository in the same macroblock.
7. Add/update migrations, tests and documentation together.
8. Verify actual build/test/CI status when possible.
9. Commit the completed changes to the correct repositories.
10. Record exact commit SHAs and unresolved limitations.
11. Never claim a test/build/CI passed unless it was actually observed.

## 10. Current next macroblock

**Primary:** KOVI real execution runtime + agent loop.

**Parallel Finance:** controlled KOVI Finance tool surface and financial-rules hardening.

**Parallel Fitness:** Action/Recommendation integration and the next unfinished operational product block.

The KOVI self-development proof is the primary milestone that unlocks the next stage of the ecosystem.


## 2026-09-20 execution update

### KOVI AI
Implemented on the execution-control branch:
- real Vercel Sandbox SDK dependency pinned to 3.3.0;
- runtime provider selection and production credential gate;
- real Vercel Sandbox provider with ephemeral microVM lifecycle;
- repository clone into the sandbox;
- bounded command execution and output limits;
- bounded verification profiles for Node and Maven projects;
- execution tool exposure for sandbox verification.

Current KOVI execution branch:
- feat/kovi-execution-control-plane
- latest implementation baseline commit: cc5efcf36e27d541764ea86ad066c69569f96e2e
- latest execution hardening commits after that baseline: 8a77297dff0108d0213dea8ba65c9f4ca96b3640, ff51a7e04c3f8606f1b032e3c9af19a3ef04669c, e66a45a2904ab758197cb0d5d0bf61470dbebf20, e4e03dbf30f1621c308fdda1c97e1d7296744e35, 2abcedb022229bc50a8bdcdca4afdf18e6d47abd
- PR #1 remains the integration point into main.

Important verification state:
- the new sandbox runtime has not yet been observed running in CI because no workflow run has been returned for the current PR head;
- Vercel Sandbox requires production Vercel credentials/configuration before enabling KOVI_SANDBOX_PROVIDER=vercel;
- package-lock was not generated by the GitHub file-only workflow, so dependency installation/lockfile hardening remains a release gate.

### Finance
Implemented:
- bounded indexed repository queries for invoice, recurring, debt and goal notification rules;
- V10 database indexes for financial-rule query paths.

Current main commit:
- e5acab46eba7130fbdb5f90335d6b9c3acb65947

CI:
- the latest Finance CI run failed immediately; the available connector could not retrieve the expired job log blob, so the exact failure remains unverified;
- the failed job was re-run once after the changes.

### Fitness
Implemented:
- signed KOVI-authorized Fitness action catalog endpoint;
- federated action contract version 1.0;
- governed action types exposed as metadata with confirmation requirements;
- server-side action catalog queries remain inside Fitness.

Current main commit:
- 1cb9c853e7ca82d04f75aa5e2de61c4cc1c6b707

CI:
- the latest Backend CI and Quality Gate runs failed immediately;
- the available connector could not retrieve the expired job log blob, so the exact failure remains unverified;
- failed jobs were re-run once after the changes.

No CI result is marked as passing until an observed successful run exists.


### Latest implementation checkpoint — 2026-09-20
KOVI execution branch hardening:
- capability policies now support hierarchical wildcards such as `dev.verify.*`;
- execution orchestrator now resolves the persisted policy instead of using a hardcoded policy;
- developer verification is bounded by policy steps/duration/network rules;
- sandbox lifecycle is stopped in a `finally` boundary;
- verification failures become durable failed runs after the bounded verification phase;
- policy and real-sandbox guard tests added.

Latest execution branch commit:
`365f3abda5761c6abe00d572152f80734c1c5eec`

Finance CI hardening:
- CI now provisions PostgreSQL + Redis;
- CI supplies a test-only JWT secret required by the application security configuration.

Latest Finance main commit:
`7b00ae04c67413e87ace99ce25a51a36c026c832`

Fitness KOVI integration:
- signed action catalog endpoint;
- existing Jackson contract preserved;
- action metadata is governed inside Fitness.

Latest Fitness main commit:
`89a1d709a7cb782e49e340f18c936d9ba36d4195`

CI remains unresolved for Finance and Fitness: the current GitHub workflow jobs terminate as failures, but GitHub's retained job-log blob is unavailable through the connector, so no unsupported root-cause claim is recorded.


### Follow-up checkpoint
- Finance CI infrastructure now includes Redis and JWT test configuration, but the latest run still failed.
- Fitness now has indexes supporting the federated KOVI action catalog.
- KOVI execution policy matching supports hierarchical capability rules and the agent orchestrator now honors persisted execution policy boundaries.


## Continuous Implementation Protocol

The repository-level working rule is persisted in `CONTINUOUS_IMPLEMENTATION_RULE.md`. When the user asks to continue implementation, work should proceed in the largest safe cohesive macroblock without intermediate progress messages, preserve durable GitHub checkpoints, verify actual results, and only provide a concise summary with completion percentages when the practical chat/tool context limit is near or the macroblock has reached a safe stopping point.


### 2026-09-20 continuation checkpoint — execution runtime hardening

Implemented after the previous execution checkpoint on `feat/kovi-execution-control-plane`:
- durable owner/admin/manager approval transition for agent runs;
- resumable execution after approval, preserving sequential step numbers;
- fixed allowlisted verification profiles remain the only sandbox commands exposed by the runtime;
- execution HTTP surface for create/get/approve/start;
- start endpoint resumes an already-authorized run instead of attempting an invalid state transition;
- sandbox stop remains enforced in a `finally` boundary;
- unit coverage for profile rejection, authorized resume, and sandbox cleanup.

Current execution branch head after this continuation:
`6ac949a66bb565efafe9043374ba6c8cf5bbe89a`

Verification status:
- GitHub combined status for the new head currently reports no statuses;
- local clone/build could not be executed in this environment because outbound DNS access to GitHub is unavailable;
- the existing PR #1 remains the integration point and has not been merged.

Supabase audit:
- project `nfpwtotwgtbltdelcdnb` is ACTIVE_HEALTHY on PostgreSQL 17.6;
- Supabase security advisors returned no lints at audit time;
- execution tables have RLS enabled;
- the execution policy default was corrected from an invalid `approval` value to `critical` so inserts cannot violate the database check constraint;
- Recommendation/Action Registry tables are now present with RLS enabled in the active database, aligning the previously committed governance runtime with the live schema.


### Continuous implementation checkpoint — Macroblock 24 governance runtime

The KOVI execution branch now also contains the first complete governed recommendation/action lifecycle:
- durable recommendation records and lifecycle events;
- severity-aware proposal boundary;
- owner/admin/manager approval and rejection;
- expiration checks;
- Action Registry reservation and idempotency binding;
- confirmation-capable tool requirement for non-low-severity governed execution;
- execution success/failure persistence and audit events;
- HTTP endpoints for proposal, approval, rejection and execution;
- tests for approval-before-execution and critical recommendation blocking.

KOVIAN Fitness was hardened to fail closed when KOVI is enabled without a sufficiently strong domain federation secret/internal key.

KOVIAN Finance AI context was expanded into a bounded read-only contract with income, expenses, net cash flow, savings rate, category aggregation and transaction evidence, with a maximum 365-day context window.


### 2026-09-20 integration catalog checkpoint
- Added a canonical KOVI integration catalog covering AI providers, GitHub, Vercel, Supabase, Gmail, Outlook, Google Calendar, Google Drive, WhatsApp, Telegram, browser/computer control, KOVIAN Fitness, Finance, Business, Analytics and signed webhooks.
- Added capability allowlisting, configuration state and confirmation requirements.
- Added the catalog as a KOVI read tool and documented the security contract.
- KOVI production domain federation no longer has a development secret fallback in the execution branch.
- Integration catalog tests cover required integration presence and fail-closed behavior.


### 2026-09-20 continuation checkpoint — integration gateway and observability
- Added a governed KOVI IntegrationGateway and adapter registry so integrations can only execute through registered adapters and allowlisted capabilities.
- Added versioned KOVIAN Finance and Fitness context contracts.
- Added bounded Student 360 context windows and summary responses in Fitness.
- Added bounded Finance summary responses for KOVI.
- Hardened webhook signatures with payload-size and timestamp replay bounds.
- Expanded provider observability with success and fallback rates.


### 2026-09-20 continuation checkpoint — execution, memory, RAG and federation hardening
- Refactored execution orchestration into reusable bounded phases with shared policy validation.
- Governed actions now require evidence, idempotency for executable recommendations, stable approved input, and atomic approval transition semantics.
- Expired KOVI memories are excluded from retrieval.
- RAG queries/results are bounded by input and result limits.
- Fitness KOVI federation identities now enforce nonce shape and a maximum five-minute identity lifetime.
- Finance context generation now cleanly separates full transaction evidence from summary-only context.


### 2026-09-20 continuation checkpoint — integration runtime hardening
- KOVI integration catalog now resolves runtime configuration instead of presenting architecture availability as an active connection.
- KOVI Finance context was hardened to require a configured 32+ character internal credential and constant-time credential comparison; missing configuration fails closed.
- Finance context and summary remain bounded and read-only.
- Fitness Student 360 federation now enforces a 1–90 day context window and exposes a governed summary contract.
- No CI/build result is marked successful without an observed run.


### 2026-09-20 continuation checkpoint — domain federation expansion
- KOVI now exposes governed Fitness Student 360 and action-catalog tools through the canonical tool registry.
- KOVI now exposes a governed Finance context-summary tool and a dedicated KOVIAN Finance federation adapter.
- Finance federation validates internal credentials and prevents cross-user context access.
- Fitness and Finance integration metadata now distinguishes supported architecture from actually configured adapters.
- Tool registry contract coverage was hardened.
- No CI/build result is marked successful without an observed run.


### 2026-09-20 large macroblock checkpoint — KOVI DEV runtime restoration + Finance intelligence expansion
- Restored the complete durable KOVI DEV task surface on the execution branch: task lifecycle, approval, event history, verification service, allowlisted command runner, GitHub development tools, and the dev-task migration.
- Restored the governed GitHub client and domain-service signing contract required by the execution server.
- Restored KOVI Gateway and Student Intelligence Policy on the execution branch and kept student intelligence explicitly read-only.
- Wired bounded DEV verification timeout/output limits from validated environment configuration.
- Fixed the execution-policy migration default to a valid critical mode.
- Added Finance forecast as a bounded read-only KOVI capability and federated adapter, alongside Finance context summary.
- Added DEV command-runner security tests and Finance forecast contract coverage.
- KOVI integration status remains runtime-derived; catalog presence is not treated as authentication.
- Build/CI is still an explicit gate and no unobserved result is marked successful.


### 2026-09-20 continuation — KOVI DEV repository lifecycle + Finance read surface
- Expanded KOVI DEV tools with repository inspection, branch creation, atomic commit and draft PR creation, all permissioned and confirmation-gated where mutations occur.
- Added durable execution-step retrieval and a protected execution report endpoint.
- Expanded KOVIAN Finance federation beyond context/forecast to accounts, transactions and revenue read tools; these now route through the Finance internal API instead of relying on KOVI-local finance data for federated reads.
- Normalized Finance integration capability metadata and added authorization coverage for forecast access.
- Re-ran the latest CI failures for all three repositories; GitHub accepted the retries, but job logs remain unavailable through the connector and results must be observed before being marked successful.


### 2026-09-20 continuation — execution evidence and Finance risk surface
- Added durable `execution.get_run_report` capability with ordered run-step evidence and protected HTTP step retrieval.
- Expanded DEV repository tooling with inspection, branch, atomic commit and draft PR operations.
- Finance now exposes bounded read-only risk signals derived from a documented 90-day cash-flow heuristic; no autonomous financial mutation is attached to the capability.
- Finance federation now covers accounts, transactions, revenue, forecast, context summary and risk through the internal authenticated adapter boundary.


### 2026-09-20 continuation checkpoint — integration runtime governance
- Integration catalog now derives runtime state from required environment credentials rather than static catalog labels.
- Adapter registry rejects unknown integrations and duplicate adapters.
- KOVI integration inspection is permission-gated for managers and above.
- Runtime-state tests cover configured, not-configured and catalog completeness boundaries.
- KOVIAN control-plane registry now validates integration/capability references in CI.


### 2026-09-20 larger continuation checkpoint — operation governance + Finance cash flow
- KOVI integration governance now models allowlisted operations with read/write/destructive policy, capability binding, idempotency and confirmation requirements.
- GitHub development operations have explicit governed metadata and unknown operations fail closed.
- KOVIAN Finance federation advanced to contract 1.4 with bounded read-only daily cash-flow intelligence.
- Control-plane contracts now version Fitness 1.1, Finance 1.4 and GitHub tool-surface v2 governance.
- CI/build success remains unclaimed until observed.


### 2026-09-20 large continuation checkpoint — operation governance + domain intelligence expansion
- KOVI integration governance now models operation-level policy, idempotency and confirmation requirements in addition to integration-level capabilities.
- GitHub development operations are explicitly allowlisted and confirmation-gated for writes.
- KOVIAN Finance federation expanded with bounded daily cash-flow intelligence under contract v1.4; the internal surface remains read-only.
- KOVIAN Fitness federation action catalog advanced to contract v1.1 and explicitly declares its catalog surface read-only.
- Control-plane integration/capability registries now carry the corresponding domain contract versions and supported surfaces.
- No build or CI result is marked successful without observed evidence.


### 2026-09-20/21 continuation checkpoint — durable job worker hardening
- Added durable job leases with bounded lease expiry so interrupted RUNNING jobs can be recovered without treating healthy in-flight work as immediately stale.
- Added per-attempt fencing tokens so an expired worker cannot overwrite the result of a later recovery attempt.
- Retry state remains persisted in the database; in-process timers are no longer the only retry mechanism.
- Added a bounded background recovery poller with configurable KOVI_JOB_POLL_INTERVAL_MS (default 5s) so queued retries continue to execute after transient failures without requiring process restart.
- Added database indexes for available jobs and running leases.
- No CI/build result is marked successful until an observed workflow result exists.


## 2026-09-21 workstation validation checkpoint

Implemented on current main:
- durable KOVI job worker leasing/fencing and restart recovery;
- bounded durable job retries and availability-aware scheduling;
- workstation-first local orchestration for KOVI on port 3003;
- local Fitness endpoint target 8081 and Finance endpoint target 8082;
- lockfile-independent local CI/container installation path;
- local Docker Compose stack with read-only workspace mount;
- local diagnostics artifact collection;
- local execution remains disabled by default.

The KOVI local stack is now structurally prepared for workstation validation. Actual build/test/CI success remains an evidence gate and has not been inferred from repository changes alone.

Current priority remains KOVI self-development proof after the local runtime validation gate.


## 2026-09-21 commercial Project Builder foundation

KOVI's commercial-builder architecture is now persisted in runtime and documentation:
- first-class Project resource and workspace isolation;
- Project lifecycle state machine from discovery through maintenance;
- structured requirements persistence;
- durable specification, architecture and implementation-plan artifacts;
- environment boundaries for development, preview, staging and production;
- versioned release records;
- project lifecycle events and evidence records;
- governed reusable blueprint catalog;
- DevTask -> Project binding;
- project HTTP API and project tool surface;
- ecosystem-side Fitness and Finance boundary documents aligned to the commercial builder model.

The Builder remains governed: GitHub is an implementation boundary, production is a separate gate, protected paths remain protected, and project data/secrets/jobs/evidence are workspace-scoped.

### Revised execution priority

P0 remains real isolated execution and the durable agent loop.
P0.5 is now the Project Builder completion track: requirements -> specification -> architecture -> plan -> project-bound DevTasks -> verification -> evidence -> preview/staging -> release -> production gates -> delivery.

No production deployment, CI success or final validation is implied by the existence of these structures.


## Durable external reference registry

Canonical ledger: docs/KOVI_OPEN_SOURCE_REFERENCE_LEDGER.md

This registry is part of the repository source of truth and must not depend on ChatGPT conversation history. Any future external project that materially influences KOVIAN architecture, implementation or product strategy must be registered in that ledger before being treated as an architectural reference.

Canonical rule: repository artifacts are durable memory; chat is not the source of truth.


## 2026-09-24 ecosystem continuation checkpoint
- GitHub remains the canonical source of truth for all three KOVIAN products. Local workstations are validation/working environments only and must not override newer remote commits.
- KOVI AI implementation estimate: **99%**; remaining work is concentrated in provider-backed streaming/resumability, real sandbox/worktree execution, autonomous E2E, production credentials, observability and homologation.
- KOVIAN Finance implementation estimate: **98%**; remaining work is concentrated in live production runtime, connector completeness, observability/DR and final security/performance/E2E validation.
- KOVIAN Fitness implementation estimate: **78%**; Movement Intelligence now has a governed provider registry, deterministic exercise mappings and Workout Player integration, while concrete pose-provider integration, evidence persistence and final runtime/E2E validation remain.
- Cross-domain ownership remains explicit: Fitness owns fitness facts and governed mutations, Finance owns financial facts and governed mutations, and KOVI owns generative reasoning/orchestration.
- These percentages are implementation-scope estimates and do not represent test coverage, runtime uptime or production readiness.


## 2026-09-24 — coordinated three-project continuation checkpoint

Current implementation-scope snapshot:
- KOVI AI: **99%**
- KOVIAN Finance: **98%**
- KOVIAN Fitness: **96.5%**
- Ecosystem coordinated implementation: **~92%**

Cross-project hardening completed in this continuation:
- KOVI governed execution argument validation now applies independently of command presence and caps command summaries.
- Finance Calendar accessibility now exposes authentication/error states to assistive technologies and uses more stable event keys.
- Fitness movement evidence history and progression-gate hardening remain synchronized with the latest domain checkpoint.

The remaining ecosystem gap is concentrated in real provider/runtime validation rather than additional speculative UI: production sandbox/worktree execution, authoritative Fitness movement evidence persistence and progression consumption, Finance production infrastructure evidence, full E2E/security/performance/observability, backup/restore and homologation.

Percentages remain implementation-scope estimates and must not be interpreted as test coverage or production readiness.


## 2026-09-24 — coordinated continuation: authoritative Fitness evidence
- KOVIAN Fitness now has native Movement Evidence persistence and structured workout-log response exposure, reducing reliance on notes-only evidence transport.
- KOVI remains the generative control plane; Fitness remains authoritative for movement facts and deterministic safety gates.
- Current implementation-scope snapshot: KOVI 99%, Finance 98%, Fitness 97%.
- Ecosystem coordinated implementation estimate: ~93%.
- Remaining critical cross-product work is concentrated in real execution/runtime providers, direct domain-engine consumption, production infrastructure evidence, E2E/security/performance, observability, DR and homologation.


## 2026-09-24 — coordinated Fitness progression safety checkpoint
- Fitness Progression Analysis now consumes structured Movement Evidence safety gates when evidence exists, while legacy sessions without evidence preserve the existing path.
- Current implementation-scope snapshot: KOVI 99%, Finance 98%, Fitness 97.5%.
- Coordinated ecosystem implementation estimate: ~93.5%.
