# KOVIAN Chat Continuity State

> Canonical durable handoff state. Repository artifacts are the source of truth; chat history is not.

## Working mode
- Implement the maximum coherent amount per block.
- Do not send progress updates while implementing.
- Summarize only after the block is complete or the chat is nearing its practical limit.
- Tests and runtime validation are deferred to the final phase unless explicitly requested.
- Completion percentages represent implementation scope, not test status.
- Do not use ChatGPT Work; use direct repository tooling.
- Preserve fail-closed security, domain ownership, approvals, auditability and rollback.

## Product architecture
KOVIAN = technology ecosystem.
- KOVIAN OS: agent-native operating layer/environment.
- KOVI AI: central intelligence and commercial project builder/software factory.
- KOVI DEV: governed engineering/build engine inside KOVI AI.
- KOVIAN Fitness: authoritative fitness domain application.
- KOVIAN Finance: authoritative financial domain application.
- Future: KOVIAN Business, Analytics and other domain products.

KOVI AI commercial builder lifecycle:
briefing → requirements/research → architecture → database/API/backend/frontend → integrations → implementation → verification → repair → documentation → deploy preparation → delivery → maintenance/versioning.

KOVIAN OS is initially an agent-native operating layer on existing OSes, not a new kernel.

## Current implementation checkpoint
- KOVI AI: ~99%
- KOVIAN OS: ~86%
- KOVIAN Fitness: ~93%
- KOVIAN Finance: ~98%
Percentages are implementation scope only. Latest blocks were not test/runtime validated.

## KOVI AI current foundations
Existing/hardened:
- durable jobs, memory governance/API, RAG hardening, federation, approvals, observability, usage/cost events;
- governed KOVI DEV task lifecycle;
- bounded verification and allowlisted command runner;
- GitHub repository allowlist/protected paths/atomic commits/PR/CI checks;
- integrations registry and project grants;
- pricing engine and commercial quote/proposal/outcome tracking;
- project execution, sandbox control plane, release/deployment control;
- evidence and cost ledger;
- project agent orchestration;
- frontend commercial builder command center;
- mobile-first PWA foundation;
- strategic architecture/roadmap/ADR/reference docs.

## KOVIAN OS implemented foundations
Canonical docs:
- KOVIAN_OS_ARCHITECTURE.md
- KOVIAN_OS_REFERENCE_REGISTRY.md
- KOVIAN_OS_IMPLEMENTATION_ROADMAP.md
- KOVIAN_OS_RUNTIME_PROVIDER_PLAN.md
- KOVIAN_OS_NEXT_EXECUTION_BLOCK.md

Control plane:
- os_nodes with node type, status, capabilities, resource capacity, trust state, allowed workloads, heartbeat and metadata;
- node registry;
- node heartbeat;
- capability discovery;
- application manifests;
- workload requests;
- workload scheduler;
- trusted-node requirement;
- capability-aware automatic node selection;
- automatic workload assignment;
- stale heartbeat handling that marks eligible stale nodes OFFLINE;
- OS platform tools;
- OS scheduler tools.

Current OS flow:
Human/Agent → KOVI AI → OS workload → capability/trust scheduler → KOVIAN Node → Runtime Provider → execution/evidence.

Latest added files:
- src/application/os/node-scheduler-service.ts
- src/domain/tools/os-scheduler-tools.ts
- supabase/migrations/20260921165000_kovian_os_node_heartbeat_integrity.sql

Latest server wiring:
- NodeSchedulerService
- createOsSchedulerTools
- os.node_select
- os.workload_auto_assign

## Latest runtime progress
- governed GitHub branch/worktree provisioning;
- GitHub Check Runs → CI feedback ledger bridge;
- durable project evidence recording;
- builder runtime tools;
- server wiring for the above.

## Latest model/runtime progress
- capability-aware free-first multi-provider model gateway;
- provider specialties/cost classes;
- concrete Docker sandbox provider;
- governed CPU/memory/process/output/time limits;
- network-deny enforcement;
- workspace path isolation;
- Docker terminal execution;
- runtime/model gateway documentation.

## Latest execution progress
- project execution jobs can provision and execute through the governed sandbox when a command is supplied;
- runtime results are automatically recorded as project evidence;
- project execution commands/args persist durably;
- OS scheduler now considers CPU/memory/disk resource requirements;
- Docker sandbox uses network-deny by default and rejects unsupported allowlist networking.

## Latest hardening progress
- project evidence and CI feedback are workspace/project scoped;
- sandbox policies validate command/host/time/output bounds;
- node registration and heartbeat reject suspended/revoked nodes;
- workload creation validates project ownership;
- deployment requests validate release ownership;
- execution commands are validated before persistence.

## Runtime progression
The next major implementation sequence is:
1. real container SandboxRuntimeAdapter;
2. GitHub repository/worktree provisioning;
3. bounded terminal capability;
4. filesystem capability scoped to project worktree;
5. automatic evidence/resource records;
6. CI feedback into repair loop;
7. preview URL lifecycle;
8. node heartbeat worker;
9. resource-aware scheduler;
10. OS activity center;
11. unified KOVIAN desktop shell;
12. browser;
13. full agent computer.

Runtime provider policy:
- control plane owns authorization/policy;
- provider cannot increase authority;
- default deny network;
- bounded CPU/memory/disk/process/time/output;
- isolated filesystem;
- ephemeral cleanup;
- production execution remains behind release/deployment control.

## Domain boundaries
Fitness:
- KOVIAN OS application, not execution-node authority.
- Fitness owns student/training/assessment/attendance/progression/safety data.
- KOVI access is bounded/read-only by default.
- Mutations stay inside Fitness services.
- Preserve LGPD, tenant isolation, provenance and approvals.

Finance:
- KOVIAN OS application, not execution-node authority.
- Finance owns accounts/transactions/balances/reconciliation/close/forecasts/exports.
- KOVI cannot write directly to financial persistence or bypass Finance services.
- Preserve RLS, owner isolation, idempotency, reconciliation, evidence and production gates.

## Open-source reference strategy
Canonical durable ledger:
- docs/KOVI_OPEN_SOURCE_REFERENCE_LEDGER.md
Adoption taxonomy:
REFERENCE / STUDIED / ADAPTED / INTEGRATED / REJECTED.
External repositories are references only, never authoritative.
Important references include Open SWE, sandboxd, Kube Foundry, theFactory, Startup Factory, Codex, Cline, OpenHands, SWE-agent, mini-SWE-agent, Aider, AOSSIE CodingAgent, FactoryOS, Machinist, SomaOS, AnythingLLM Open Computer, ClawDesk and AgentOS-family projects.

## Important previous architectural decisions
- KOVI AI is explicitly the commercial project builder/software factory.
- KOVI DEV is the governed engineering engine, not unrestricted GitHub automation.
- KOVIAN OS connects humans, agents, runtimes, nodes and domain applications.
- Domain applications remain authoritative over their own data.
- Federation is read-only by default unless explicitly governed.
- Production changes require approval/gates.
- Security-sensitive paths remain protected.
- Repository artifacts are durable memory and should be updated as architecture evolves.

## Continuation rule
When continuing in a new chat, read this document plus:
- KOVIAN_MASTER_SPECIFICATION.md
- KOVIAN_GLOBAL_ROADMAP.md
- KOVIAN_STRATEGIC_BLUEPRINT.md
- KOVI_PROJECT_BUILDER_ARCHITECTURE.md
- KOVI_COMMERCIAL_DELIVERY.md
- KOVI_EVIDENCE_MODEL.md
- KOVI_SECURITY_CONTROL_MATRIX.md
- KOVI_PRODUCT_FACTORY.md
- KOVI_OPEN_SOURCE_REFERENCE_LEDGER.md
- KOVIAN_OS_IMPLEMENTATION_ROADMAP.md
- KOVIAN_OS_ARCHITECTURE.md

Then inspect current server wiring before editing it. Do not assume previous chat state beyond repository artifacts.


## Local PC Validation Strategy

A validação final será executada localmente no PC do usuário, após a fase de implementação. O ambiente local deverá validar build, typecheck, lint, testes, migrations, integração entre KOVI AI, KOVIAN OS, KOVIAN Fitness e KOVIAN Finance, runtime Docker Sandbox, execução de workloads, GitHub/CI, evidências, release/deployment gates e fluxos principais da interface. Testes locais são uma etapa posterior à implementação e não devem ser usados para inflar os percentuais de implementação.


## Automated Local Online/Test Flow

Local PC operation is being standardized around `npm run local:up`, `npm run local:validate`, and `npm run local:down`. The validation command checks KOVI AI, Fitness and Finance health endpoints, runs KOVI typecheck when available, writes `artifacts/local-validation/latest.json` plus a timestamped JSON report, prints the result and exits non-zero on failure. This is the intended automatic test-result delivery foundation for local validation.


## Validation Engine Expansion — 2026-09-21

Implemented a unified local validation engine foundation. Commands: `npm run kovian:up`, `npm run kovian:validate`, `npm run kovian:down`. The validator checks KOVI AI health/typecheck/lint/tests, Fitness and Finance backend tests, both frontend builds, and writes machine-readable JSON plus an HTML report under `artifacts/local-validation/`. The report is designed for future KOVI DEV repair-loop consumption. Local validation remains a separate phase from implementation percentages and must be executed on the user's PC.
