# KOVIAN Master Specification

## Purpose

KOVIAN is a technology ecosystem whose central intelligence is KOVI AI. KOVI AI is not only an assistant: it is the governed commercial software-building platform for turning client requirements into deployable software.

## Product architecture

- KOVI AI: intelligence, orchestration, project understanding, agent coordination and commercial delivery control plane.
- KOVI DEV: engineering/build engine inside KOVI AI.
- KOVIAN Fitness: first product and source of truth for fitness-domain data and deterministic fitness capabilities.
- KOVIAN Finance: source of truth for financial-domain data and deterministic financial capabilities.
- Future products: KOVIAN Business, Analytics and other domain systems.

## Commercial Builder lifecycle

Briefing -> requirements -> functional specification -> technical specification -> architecture -> implementation plan -> approval -> scaffold -> implementation -> verification -> repair -> review -> preview -> staging -> release -> deployment -> observation -> delivery -> maintenance.

## Project is a first-class resource

Every commercial build must be represented by a Project. A Project owns requirements, specification, architecture, repository, environments, tasks, jobs, builds, deployments, releases, integrations, secrets references, approvals, audit evidence, usage, costs and delivery artifacts.

DevTask is a unit of work inside a Project, not the project itself.

## Isolation

Projects and clients must be isolated by tenant/workspace/project boundaries. Data, files, Git operations, secrets, jobs, logs, costs, integrations, deployments and AI context must never cross project boundaries without an explicit governed contract.

## Domain ownership

KOVI consumes domain information through governed contracts. Cross-domain access is read-only by default. Writes require explicit capability, authorization, auditability and approval where risk warrants it.

## Engineering governance

KOVI must never become an unrestricted GitHub agent. Repository access is allowlisted, path-aware, permissioned and auditable. Protected security/configuration paths remain governed. Production changes require controlled release gates.

## Environment lifecycle

Development -> Preview -> Staging -> Production. Build execution and production deployment are separate capabilities.

## Evidence

Important engineering actions must produce durable evidence: requirements, architecture, changes, verification, security results, approvals, build/deployment records and release identity.

## Reusable construction

KOVI should support blueprints, templates, reusable components, integrations, workflows and industry packs so future projects can be assembled from governed building blocks instead of being recreated from zero.

## Completion model

A capability is not complete merely because code exists. Track: specified, designed, implemented, integrated, secured, observable, documented, validated and production-ready.

## Strategic invariant

Every architectural change should strengthen KOVIAN's ability to build, deliver and maintain secure commercial software while preserving domain ownership, isolation, human control and auditability.


## Commercial Project Builder — implementation baseline

The Project Builder foundation is now represented in the KOVI runtime, not only in documentation.

### First-class Project resources
- projects define the commercial delivery boundary.
- project_requirements preserve structured client/business requirements.
- project_artifacts preserve durable engineering evidence.
- project_environments model Development, Preview, Staging and Production separately.
- project_releases provide immutable release identities.
- project_events preserve lifecycle transitions.
- project_blueprints provide governed reusable construction patterns.
- dev_tasks.project_id binds engineering work to the owning Project.

### Builder invariant
The commercial workflow is:

Briefing -> Project -> Requirements -> Specification -> Architecture -> Plan -> Approval -> Dev Tasks -> Verification -> Evidence -> Preview -> Staging -> Release -> Production -> Delivery -> Maintenance.

GitHub remains an implementation boundary. The Project is the business/engineering source of truth.

### Blueprint baseline
Initial governed blueprints:
- saas.standard
- fitness.platform
- finance.platform
- business.crm

Blueprints are reusable starting points, not permission to copy client data, secrets or unrestricted production configuration.

### Evidence baseline
The runtime can persist requirements, architecture/specification artifacts, verification/security evidence, deployment evidence and delivery records. This creates a durable project history independent of conversation history.


## Commercial controls baseline

Projects now have explicit hooks for:
- execution resource/network policy;
- project usage/cost events;
- billing profile metadata without payment credentials;
- release identity;
- delivery package assembly.

These are control-plane foundations. They do not authorize unrestricted execution, payment collection or automatic production deployment.


## KOVIAN OS canonical layer

KOVIAN OS is now an official product architecture layer of the ecosystem. It is the governed operating environment connecting humans, agents, runtimes, nodes and domain applications.

Canonical documents:
- docs/KOVIAN_OS_ARCHITECTURE.md
- docs/KOVIAN_OS_REFERENCE_REGISTRY.md
- docs/KOVIAN_OS_IMPLEMENTATION_ROADMAP.md

The OS layer does not replace host operating systems initially. It provides an agent-native operating layer with identity, capabilities, execution, applications, workspaces, federation and governance.

## 2026-09-24 runtime hardening checkpoint
- Autonomous development repair cycles now reserve the daily AI attempt budget exactly once per repair decision.
- Project orchestration assignment completion is guarded by ACTIVE status to prevent duplicate completion/phase advancement under concurrent requests.
- Orchestration now routes architecture, QA, security and release phases to dedicated registered KOVI agents instead of collapsing every engineering specialty into KOVI DEV.
- These changes preserve governed tools, workspace isolation, approval gates, evidence and production release controls.

## KOVI Chat + Code Runtime Blueprint — 2026-09-24

KOVI adopts a shared Agent Core with two primary user surfaces: **KOVI Chat** for general conversation/research/orchestration and **KOVI Code** for governed software engineering. This follows the useful separation demonstrated by current agent runtimes: a stateless agent loop with tool execution and event hooks, a stateful session/runtime layer, explicit workspace tools, approvals, and optional remote execution. Cline's current SDK separates agents, core/session persistence, model gateways and shared tool/hook contracts; its CLI exposes Plan/Act, MCP, checkpoints, sub-agents and scheduled execution. OpenHands similarly separates the agent SDK/server, workspaces, events and client surface, with local or ephemeral remote workspaces. citeturn0search0turn0search1turn0search2turn0search5turn0search6

### Target KOVI topology

```text
KOVI UX
├── Chat
│   ├── conversation/session history
│   ├── research + knowledge
│   ├── memory + project context
│   └── governed tools
└── Code
    ├── Plan / Code / Review / Debug
    ├── workspace + branch context
    ├── task / orchestration timeline
    ├── diff / terminal / browser tool surface
    └── approvals + evidence + release gates
             │
             ▼
KOVI AGENT CORE
├── provider gateway
├── agent loop
├── tool registry + executor
├── permission / approval policy
├── event stream
├── session + checkpoint state
├── specialized agents / teams
└── context retrieval + memory
             │
             ▼
KOVI WORKSPACE RUNTIME
├── project worktree
├── governed sandbox
├── CI / verification
├── evidence ledger
├── release control
└── local / remote execution adapters
```

### Implementation boundary

Existing KOVI services already provide the core governance primitives: conversations, memory/RAG, provider routing, tool execution, approvals, development tasks, project orchestration, worktrees, sandbox policies/runtime adapters, evidence, release controls and autonomous development. The new Code surface is therefore an orchestration UX layer rather than a second independent agent runtime.

The current Code foundation exposes four explicit modes:
- **Plan** → architecture/specification without execution.
- **Code** → governed build orchestration.
- **Review** → verification/QA orchestration.
- **Debug** → build/test/repair workflow.

The same project/workspace identity and specialized agents are reused across Chat and Code. Human approval remains the boundary for high-risk actions; production execution remains behind release control.

### Remaining runtime work

1. Provider-level token streaming and resumable event transport.
2. First-class file tree/editor/diff tool contracts surfaced in Code.
3. Browser/preview tool adapter with the same permission/approval model.
4. Checkpoint snapshots and rollback at workspace + conversation level.
5. Remote Agent Server adapter for long-running cloud sessions.
6. End-to-end autonomous self-development proof across real GitHub -> worktree -> sandbox -> CI -> evidence -> release.
7. Production observability/homologation and external credential validation.

The Code UI intentionally does not claim token streaming or direct production execution until those runtime contracts are implemented and verified.
