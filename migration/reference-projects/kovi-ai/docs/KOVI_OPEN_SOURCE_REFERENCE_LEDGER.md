# KOVI Open Source Reference & Adoption Ledger

> Living architecture record — updated 2026-09-21.
> References are architectural sources, not permission to copy code. Code reuse requires license, security and attribution review.

## 1. Current KOVIAN checkpoints

| Product | Implementation scope |
|---|---:|
| KOVI AI | 96% |
| KOVIAN Fitness | 89% |
| KOVIAN Finance | 95% |

These percentages measure implementation scope, not production readiness or test completion.

## 2. Highest-priority software-factory references

### Open SWE
Repository: https://github.com/langchain-ai/open-swe
Focus: asynchronous coding agents, repository work, CI feedback, PR delivery and long-running engineering tasks.
Already represented in KOVI: durable development tasks, task state machine, project execution jobs, GitHub operations, branches, atomic commits, CI inspection, PR lifecycle, review/repair states and commercial delivery.
Adoption estimate: ~80% of relevant architectural patterns.
Remaining: real autonomous execution runtime and continuous CI/repair loop.

### Kube Foundry
Repository: https://github.com/kube-foundry/kube-foundry
Focus: Kubernetes-native software factory, isolated execution, agents, ephemeral environments and PR delivery.
Already represented: project workspaces, sandbox policies, sandbox sessions, execution runs, release gates, deployments, evidence and project isolation.
Adoption estimate: ~70%.
Remaining: real infrastructure-backed sandbox provisioning and ephemeral runtime orchestration.

### sandboxd
Repository: https://github.com/tastyeffectco/sandboxd
Focus: isolated coding environments, repository import, agent execution and preview URLs.
Already represented: sandbox policy, sessions, base commits, resource limits, execution evidence and preview/release concepts.
Adoption estimate: ~65%.
Remaining: actual runtime adapter, process supervision and live preview provisioning.

### theFactory
Repository: https://github.com/kherrera6219/theFactory
Focus: AI software factory, specialized agents, isolated workspaces, QC, evidence and control-center concepts.
Already represented: agent specialties, assignments, orchestration runs, evidence, verification, security gates, release gates and commercial builder UI.
Adoption estimate: ~75%.
Remaining: complete autonomous orchestration and production QC execution.

### Startup Factory
Repository: https://github.com/alexrolls/startup-factory
Focus: idea-to-product workflows, multi-agent delivery and quality/security gates.
Already represented: briefing, specification, architecture, agents, build, verification, security, release and deployment approval.
Adoption estimate: ~70%.
Remaining: deeper automated product discovery and requirements decomposition.

## 3. Coding-agent references

| Reference | Repository | Main influence | Adoption |
|---|---|---|---:|
| OpenAI Codex | https://github.com/openai/codex | coding tools, sandbox, approvals | ~75% |
| Cline | https://github.com/cline/cline | HITL, MCP, providers | ~70% |
| OpenHands | https://github.com/All-Hands-AI/OpenHands | agent runtime, isolation, long sessions | ~65% |
| SWE-agent | https://github.com/SWE-agent/SWE-agent | issue-to-patch, repository exploration, evaluation | ~80% |
| mini-SWE-agent | https://github.com/SWE-agent/mini-swe-agent | bounded agent loop | ~75% |
| Aider | https://github.com/Aider-AI/aider | codebase mapping, Git, diffs | ~85% |
| AOSSIE CodingAgent | https://github.com/AOSSIE-Org/CodingAgent | memory, scratchpad, agent loop, MCP | ~75% |
| cl-agent | https://github.com/dattgoswami/cl-agent | replay, evaluation, skill distillation | ~45% |

## 4. Factory/workflow references

| Reference | Repository | Main influence | Adoption |
|---|---|---|---:|
| FactoryOS | https://github.com/bymilon/factoryos | durable intent/spec/task/execution artifacts | ~80% |
| Singulary | https://github.com/sammwyy/singulary | app builder, Docker, snapshots, debugging | ~60% |
| Machinist | https://github.com/owainlewis/machinist | repeatable engineering workflows | ~65% |

## 5. Finance references

### Finance Tracker
Repository: https://github.com/montanarograziano/finance-tracker
Useful patterns: accounts, transactions, recurring operations, CSV/XLSX import, validation and duplicate detection.
Already represented in Finance: accounts, transactions, financial isolation, RLS, idempotency, reconciliation and exports.
Adoption estimate: ~45%.

### Finance Dashboard
Repository: https://github.com/tballochi/finance-dashboard
Useful patterns: analytics, large transaction views, virtualized tables, calendar/heatmap concepts and financial assistant patterns.
Already represented: dashboard, analytics, cash flow, forecast, risk, KOVI financial context and mobile experience.
Adoption estimate: ~45%.

## 6. Fitness strategy

No reviewed open-source fitness project is currently authoritative enough to replace the KOVIAN Fitness domain.

KOVIAN Fitness remains the source of truth. External projects may later be evaluated only for isolated capabilities such as workout player, exercise media, wearables, charts, nutrition visualization, video, calendar, messaging and analytics.

## 7. What we have already added to KOVI

### Repository intelligence
- repository inspection
- tree/file/code search
- repository allowlists
- protected paths
- branch creation
- atomic commits
- PR creation
- CI status inspection

### Agent platform
- architect, developer, frontend, backend, database, security, DevOps, QA, research, product, design and operations specialties
- project agent assignments
- orchestration runs
- provider-neutral KOVI DEV

### Development lifecycle
- queued, inspecting, planned, approval, implementing, testing, repairing, reviewing, CI, human review, completed and failed states
- durable development tasks
- approval boundaries

### Verification
- typecheck
- lint
- test
- build
- security
- bounded commands
- timeout/output limits
- no-network default
- workspace enforcement

### Sandbox control plane
- sandbox policies
- CPU/memory/disk/process/output limits
- network policy
- command allowlist
- filesystem mode
- sandbox sessions
- execution evidence

Important: the real infrastructure-backed sandbox runtime is still a remaining implementation item.

### Release/deployment control plane
- BUILD, VERIFY, SECURITY, PREVIEW, STAGING and PRODUCTION gates
- deployment records
- approval
- evidence
- rollback model
- release tracking

### Evidence and cost
- command/build/test/security/diff/artifact/deployment/rollback/approval/review evidence
- model, sandbox, build, hosting, database, storage, integration and human cost ledger
- pricing engine
- quotes
- proposals
- estimate-vs-actual outcomes

### Commercial project builder
Current target flow:

BRIEFING → SPECIFICATION → ARCHITECTURE → AGENTS → BUILD → VERIFY → SECURITY → PREVIEW → STAGING → APPROVAL → DEPLOY → MONITOR → MAINTAIN

## 8. Consolidated adoption view

| Reference family | Current coverage |
|---|---:|
| Software factory | ~70–80% |
| Coding-agent workflow | ~65–85% |
| Sandbox/runtime control plane | ~60–70% |
| Multi-agent orchestration | ~65–75% |
| Evidence/release governance | ~75–85% |
| Continuous learning/evaluation | ~45% |
| Finance-specific external patterns | ~45% |

These are engineering estimates of relevant pattern coverage, not source-code reuse percentages.

## 9. What KOVIAN must not do

- clone an external architecture wholesale
- copy code without license review
- introduce a framework only because it is popular
- expose provider credentials to agents
- bypass approval gates
- allow unrestricted shell execution
- let external agents become KOVIAN's source of truth
- replace Fitness or Finance domain ownership with generic applications

## 10. Adoption procedure

Whenever a new GitHub project is discovered:

1. record repository and exact version/commit;
2. identify license;
3. evaluate commercial compatibility;
4. classify as Reference, Studied, Adapted, Integrated or Rejected;
5. document capability gained;
6. identify existing KOVI overlap;
7. perform security review;
8. add tests around any integration;
9. update this ledger;
10. preserve KOVIAN's isolation, permissions and audit boundaries.

## 11. Durable architectural decision

KOVI AI is not being built as another coding chatbot. It is being built as a commercial AI software factory/project builder.

External open-source projects accelerate the work, but the KOVIAN architecture remains authoritative.

Important project knowledge must live in durable repository artifacts rather than only in conversation history.

## 12. Next priority

1. Open SWE patterns → strengthen commercial orchestration.
2. Kube Foundry + sandboxd → implement the real sandbox runtime adapter.
3. theFactory + Startup Factory → deepen multi-agent delivery and QC.
4. Aider + SWE-agent → advance repository intelligence and repair loops.
5. FactoryOS → strengthen durable project specifications and artifacts.
6. cl-agent → later build evaluation/replay/skill-distillation.
7. Finance/fitness references → selectively adopt specialized UX/workflow components.
## 13. 2026-09-21 code-reuse audit

The initial reference scan was followed by a license/repository verification pass. Confirmed examples include:
- Open SWE: MIT license; active software-factory implementation with isolated environments, CI monitoring, PR review and pluggable sandboxes.
- sandboxd: MIT license; self-hosted isolated-container app builder with preview URLs and a headless API. Its own documentation warns that its default auth/isolation posture needs hardening for untrusted multi-tenancy.
- Kube Foundry: Apache-2.0 license.
- theFactory: dual AGPL-3.0/commercial licensing strategy according to its repository documentation.

Sources checked during this audit are the repositories themselves; no external code is being copied automatically.

### Ready-to-adapt code candidates

**P0 — sandbox runtime adapter**
- sandboxd is the strongest immediate code-level reference because its problem is closest to our missing runtime adapter.
- We should not copy the repository wholesale.
- First implementation target: a KOVI SandboxRuntimeAdapter interface with provider adapters, lifecycle mapping, preview URL capture, resource usage and evidence.
- KOVI control-plane policy remains authoritative.

**P0 — software-factory orchestration**
- Open SWE provides directly relevant patterns for plan/investigate → isolated execution → validate → PR → review/CI feedback.
- We can adapt the workflow concepts into our existing KOVI jobs/tasks without importing the Python/LangGraph stack.
- Its MIT license makes selective code reuse legally simpler than projects with copyleft/commercial terms, but every copied file/dependency still requires review.

**P0 — mission/evidence/QC patterns**
- theFactory has unusually close concepts to KOVI: event-driven missions, specialist agents, isolated workspaces, runtime QC and audit-ready evidence.
- Because its repository documents a dual AGPL-3.0/commercial strategy, treat it primarily as an architectural reference until a specific component is reviewed for commercial compatibility.

**P1 — Kubernetes runtime**
- Kube Foundry should be used to shape a future Kubernetes-backed sandbox provider.
- Its Apache-2.0 license is compatible with commercial distribution subject to preserving required notices.
- Do not introduce Kubernetes as a hard dependency before the KOVI runtime abstraction is complete.

### What can be implemented now without importing third-party source

1. Add a provider-neutral SandboxRuntimeAdapter contract.
2. Add sandbox provider selection and health state.
3. Add workspace/worktree provisioning lifecycle.
4. Add execution event/evidence mapping.
5. Add preview endpoint registration.
6. Add CI feedback ingestion and repair-loop state transitions.
7. Add reusable project skills and repository instructions.
8. Add mission/event correlation to project orchestration.
9. Add runtime QC result persistence.
10. Add provider capability discovery.

### What must remain deferred

- direct source-code import from copyleft/commercially dual-licensed repositories without a formal license decision;
- making an external sandbox the authoritative security boundary;
- production deployment based only on an external project's defaults;
- replacing the existing KOVI task, approval, evidence or release models.

## 14. Adoption status taxonomy

Every reference should be classified as one of:
- **REFERENCE** — architecture/pattern only.
- **STUDIED** — source inspected for a specific capability.
- **ADAPTED** — KOVI implementation reproduces the pattern.
- **INTEGRATED** — reviewed code/dependency is actually incorporated.
- **REJECTED** — intentionally not used.

Current high-priority status:
- Open SWE: ADAPTED / STUDIED
- sandboxd: STUDIED
- Kube Foundry: STUDIED
- theFactory: STUDIED / ADAPTED
- Startup Factory: REFERENCE
- Codex: ADAPTED
- Cline: ADAPTED
- OpenHands: ADAPTED
- SWE-agent: ADAPTED
- mini-SWE-agent: ADAPTED
- Aider: ADAPTED
- AOSSIE CodingAgent: ADAPTED
- cl-agent: REFERENCE
- FactoryOS: ADAPTED
- Singulary: STUDIED
- Machinist: ADAPTED
- Finance Tracker: REFERENCE
- Finance Dashboard: REFERENCE

## 15. Implementation checkpoint — 2026-09-21

The reference research has now produced additional KOVI-native implementation foundations:
- `SandboxRuntimeAdapter` provider-neutral contract;
- sandbox runtime provider registry;
- governed project runtime service;
- runtime health and bounded execution tools;
- project worktree provisioning service;
- CI feedback service and persistence;
- runtime provider persistence with workspace RLS;
- Fitness and Finance commercial-builder integration contracts.

These additions intentionally do not import external source code. They make the architecture ready for reviewed provider adapters.

Current product checkpoints:
- KOVI AI: **97% implementation scope**
- KOVIAN Fitness: **90% implementation scope**
- KOVIAN Finance: **96% implementation scope**

Next code-level reference adoption:
1. sandboxd/Open SWE patterns → concrete container runtime adapter;
2. Aider/SWE-agent patterns → repository/worktree and repair loop;
3. Open SWE patterns → CI feedback and long-running orchestration;
4. Kube Foundry patterns → optional Kubernetes runtime provider;
5. theFactory/FactoryOS patterns → mission/QC/evidence enrichment.

No external repository is authoritative over KOVIAN. KOVIAN contracts, security controls, domain ownership and approval boundaries remain authoritative.


## 16. Expanded GitHub research — 2026-09-21

A second focused GitHub scan identified additional projects relevant to the commercial software-factory and KOVIAN OS architecture. These are research inputs only; no external source is automatically copied or made authoritative.

| Reference | Repository | Primary capability | Status | Planned use |
|---|---|---|---|---|
| Paddock | https://github.com/racecraft-lab/Paddock | GitHub issue-driven factory, isolated sandboxes, governance, artifacts, review packets, MCP/REST/CLI | STUDIED | orchestration, review packets, governance and resource controls |
| Foundry | https://github.com/ai-supervisor-foundry/foundry | persistent control plane, worker routing, sandbox lifecycle, deterministic validation, retries and crash recovery | STUDIED | durable orchestration and recovery model |
| factory | https://github.com/watt-mind/factory | tracker as control plane, git as truth, CI as gate, one ticket/worktree/agent loop | STUDIED | repair loop, merge gates and recommendation graph |
| FactoryOS | https://github.com/bymilon/factoryos | intent → spec → plan → tasks → agents → verify → approval → ship | ADAPTED | durable product/task artifacts and human approval boundaries |
| fab | https://github.com/nanohype/fab | multi-phase factory, specialist roles, SDK/Kubernetes execution | STUDIED | role taxonomy and optional Kubernetes execution model |
| Paddock governance plane | https://github.com/ViktorWelbers/paddock | per-user Kubernetes sandboxes, budgets, policy gateway and audit | STUDIED | enterprise governance, metering and governed egress patterns |
| Kube Foundry | https://github.com/kube-foundry/kube-foundry | Kubernetes-native SoftwareTask/Skill CRDs, sandbox pods and PR delivery | STUDIED | optional Kubernetes runtime provider |
| theFactory | https://github.com/kherrera6219/theFactory | event-driven factory, specialist agents, isolated workspaces, runtime QC and audit evidence | STUDIED / ADAPTED | mission/QC/evidence patterns |

### Newly identified architectural patterns

1. **Verifier-owned completion** — an agent cannot declare completion; deterministic gates and reviewers determine readiness.
2. **Persistent control plane** — execution state survives process/provider failure and can resume from the last durable checkpoint.
3. **Worktree-per-task isolation** — each task receives a bounded workspace and explicit source-of-truth branch.
4. **Review packet** — delivery evidence, PR, tests, governance decisions, costs and unresolved gates are bundled into a reviewable artifact.
5. **Provider-neutral worker nodes** — orchestration selects an execution provider without coupling project lifecycle to one agent vendor.
6. **Resource governance** — WIP, budgets, concurrency and degraded windows become first-class scheduling inputs.
7. **Declarative project skills** — reusable project-specific instructions, tools and environment requirements can be versioned with the repository.
8. **Crash recovery** — every meaningful execution phase persists state so long-running commercial builds can resume safely.

### License/security disposition

The research pass must distinguish architectural study from source reuse. Paddock explicitly describes itself as alpha software; Foundry describes itself as active beta; theFactory states that it is not production-ready. These maturity statements mean KOVI should use the projects primarily as references until component-level review is completed. KOVI's own governance, sandbox, approval and domain-ownership controls remain authoritative.

### New priority queue

**P0**
- verifier-owned completion and automatic release readiness;
- durable execution checkpoints and crash recovery;
- review packet generation;
- worktree-per-task lifecycle;
- resource/budget-aware scheduling;
- provider-neutral worker abstraction.

**P1**
- declarative project skills;
- GitHub issue/task synchronization;
- agent recommendation graph;
- richer CI/PR feedback loop;
- optional Kubernetes runtime provider;
- enterprise governed-egress provider.

**P2**
- advanced multi-agent parallelism;
- provider-specific optimizations;
- graph-based learning/recommendation;
- broader marketplace of runtime providers.

### Research rule

Do not import entire external factories into KOVI. Implement the required behavior behind KOVI-native contracts, then selectively reuse permissively licensed components only after exact-version license, security, dependency and maintenance review.


## 17. Latest reference scan — 2026-09-21

Additional GitHub references reviewed for the next implementation block:

- Software Factory research corpus: https://github.com/Chipagosfinest/software-factory — deterministic verification, LLM review, bounded retries, isolated sandboxes, queue dispatch, PR gates and cost governance. Treat as REFERENCE/STUDIED; research corpus maturity does not make it a production dependency.
- Foundry: https://github.com/ai-supervisor-foundry/foundry — persistent orchestration/control plane, isolated task sandboxes, deterministic validation, retry limits and crash recovery. STUDIED. Its repository states it is active beta, so KOVI should adapt concepts rather than depend on it.
- Sandcastle: https://github.com/mattpocock/sandcastle — TypeScript provider-neutral sandbox orchestration with Docker, Podman and Vercel providers, worktree/branch handling and structured output. STUDIED; strong reference for our provider adapter and worktree lifecycle.
- Agent Forge: https://github.com/akoita/agent-forge — stateful ReAct coding loop with Docker tool isolation and persisted runs. STUDIED; useful for bounded execution state and repair-loop mechanics.
- MCO: https://github.com/mco-org/mco — explicit multi-agent selection, parallel execution, comparison and provider adapter contracts. STUDIED; useful for future reviewer councils and cross-model validation.
- AIWG: https://github.com/jmagly/aiwg — specialist-agent workflows, parallel review, synthesis and human gates. REFERENCE; useful for review-council and artifact patterns.
- OpenAI Symphony: https://github.com/openai/symphony — project-board-driven continuous agent orchestration where tasks become agent work. STUDIED; useful for future issue/task control-plane integration.

### New KOVI priorities derived from this scan

P0:
1. durable validation state and resumable runs;
2. verifier-owned completion;
3. worktree-per-task isolation;
4. review packets;
5. bounded repair loop;
6. provider-neutral sandbox adapters;
7. machine-readable artifacts and evidence.

P1:
1. multi-agent reviewer council;
2. cross-model comparison;
3. issue/board-driven agent dispatch;
4. persistent project event log;
5. provider health/capability routing;
6. Kubernetes/remote runtime providers.

P2:
1. parallel task execution with dependency graph;
2. advanced reviewer synthesis;
3. evaluation/replay datasets;
4. automated benchmark harness.

All external repositories remain non-authoritative. KOVIAN security, isolation, domain ownership, approvals and release controls remain the source of truth.


## 17. Latest reference scan — implementation implications

The latest GitHub research confirms patterns that should be implemented natively rather than copied: persistent control-plane state, deterministic validation, bounded retries, crash recovery, sandbox isolation, repo-owned specifications, reusable skills, role-based capability envelopes, provider-neutral sandbox abstraction, parallel workers, structured outputs, cost tracking and independent review.

KOVIAN mapping:
- persistent control plane -> durable jobs, project orchestration and task state
- deterministic verification -> Validation Engine and release gates
- bounded retries -> KOVI DEV repair cycles
- crash recovery -> durable jobs and execution state
- repo-owned truth -> project specs, task records and evidence
- role envelopes -> agent specialties and governed tools
- provider-neutral sandbox -> SandboxRuntimeAdapter
- parallel workers -> OS workload scheduler and project agent assignments
- structured outputs -> domain tool contracts
- cost tracking -> usage service and project cost ledger
- independent review -> review packet and future adversarial review

Invariant: no agent-generated claim can advance a commercial project without machine-readable evidence or an explicit human approval gate.

### Next implementation block
1. Persist validation runs and individual check results in KOVI.
2. Bind validation results to project commit/worktree.
3. Convert failed checks into governed repair tasks.
4. Persist repair-cycle counters and stop on policy limits.
5. Generate immutable review packets from evidence.
6. Add release readiness evaluation from gates and evidence.
7. Expose validation/release state to the Command Center.
8. Add blueprint templates with validation profiles at project creation.
9. Add provider-neutral browser/UI smoke contract.
10. Add optional Kubernetes runtime provider contract.
