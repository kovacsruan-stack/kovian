# Cline-Derived KOVI Runtime Migration Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Migrate the relevant Cline repository skeleton and runtime foundations into KOVIAN as the source-level base of KOVI, while preserving Apache-2.0 attribution and integrating KOVI's project-factory, QA, security, deployment, portfolio, memory/evolution, and cost-guard capabilities.

**Architecture:** KOVI adopts Cline's current monorepo shape and agent/runtime abstractions as the upstream foundation, while KOVI-specific orchestration remains the control layer for Architect, Builder, Reviewer, QA, Security, DevOps, and Portfolio agents. Migration is incremental and evidence-driven.

**Tech Stack:** TypeScript, Bun, Vitest, Biome, Cline workspace conventions, KOVI packages, GitHub, Vercel/Railway integration points.

**Spec:** KOVI_CLiNE_FOUNDATION.md; docs/KOVI_AGENT_ARCHITECTURE.md; docs/KOVI_PROJECT_FACTORY.md; docs/KOVI_QA_ENGINE.md; docs/KOVI_COST_GUARD.md; docs/KOVI_DEPLOYMENT_ENGINE.md; docs/KOVI_PORTFOLIO_ENGINE.md.

## Global Constraints

- Preserve Cline Apache-2.0 license and applicable copyright/attribution notices.
- Do not represent KOVI as affiliated with or endorsed by Cline.
- Preserve KOVI control-plane boundaries; kovian remains the ecosystem control plane and kovi-ai owns intelligence/orchestration.
- Do not copy secrets, credentials, private configuration, generated artifacts, or environment-specific state.
- Migrate source in bounded batches; every batch must remain reviewable and testable.
- Enforce KOVI Cost Guard limits for agent turns, tool calls, retries, browser QA, deployments, concurrency, and model/token budgets.
- Quality gates must include typecheck/build, lint, tests, security/dependency checks, runtime verification, browser QA where applicable, and smoke verification.
- Do not silently overwrite existing KOVI functionality; adapt or namespace conflicting Cline modules.
- Record each migration batch in PROJECT_EVOLUTION.md.

## Review Focus

1. Upstream API drift: adapted contracts must be pinned by tests.
2. Namespace collisions: Cline paths and KOVI packages must not create ambiguous imports or duplicate runtime ownership.
3. License/attribution loss: migrated files and repository notices must retain required Apache-2.0 information.
4. Cost runaway: agent/tool/retry/deploy loops must terminate through Cost Guard and circuit-breaker behavior.
5. Runtime boundary leaks: domain repos must not become coupled to Cline-specific internals.

---

### Task 1: Freeze the upstream Cline snapshot and migration manifest
- Record the exact Cline upstream commit/ref used.
- Map upstream directories and files to KOVI destinations.
- Exclude secrets, generated state, caches, credentials, and unrelated product services.
- Document attribution and modification rules.
- Commit the manifest.

### Task 2: Recreate the Cline repository skeleton
- Add the missing top-level structure and required configuration placeholders.
- Preserve existing KOVI packages and docs.
- Add an upstream-to-KOVI mapping.
- Verify that no existing KOVI file is overwritten.
- Commit the skeleton.

### Task 3: Migrate the core agent/runtime engine
- Port the smallest coherent Cline runtime units into a KOVI runtime namespace.
- Adapt imports and configuration to KOVI boundaries.
- Add task lifecycle, tool approval, cancellation, retry, and persistence tests.
- Run typecheck and unit tests.
- Commit the batch before continuing.

### Task 4: Migrate tool and MCP infrastructure
- Port tool contracts, registry, MCP integration, approval, and result contracts.
- Integrate Cost Guard before tool execution.
- Test unknown tools, malformed arguments, denial, timeout, retry exhaustion, and circuit breaking.
- Commit the batch.

### Task 5: Migrate provider/model and prompt infrastructure
- Port provider-neutral model abstractions, prompt construction, streaming/event contracts, and failure normalization.
- Preserve future multi-provider routing.
- Test selection, missing credentials, provider failure, and fallback behavior.
- Commit the batch.

### Task 6: Integrate KOVI multi-agent orchestration
- Expand kovi-orchestrator into Architect, Builder, Reviewer, QA, Security, DevOps, and Portfolio role contracts.
- Route all agent actions through shared runtime/tool policies.
- Enforce IDEA → REQUIREMENTS → ARCHITECTURE → IMPLEMENTATION → VALIDATION → QA → SECURITY → DEPLOYMENT → SMOKE TEST → DOCUMENTATION → PORTFOLIO.
- Test valid/invalid transitions, cancellation, retries, and evidence requirements.
- Commit the batch.

### Task 7: Integrate Project Factory
- Expand ProjectTemplate into a registry.
- Map Cline runtime capabilities into web, fullstack, SaaS, API, and AI-agent templates.
- Generate README, architecture, security, evolution, QA, and applicable API/database docs.
- Test artifact and quality-gate generation.
- Commit the batch.

### Task 8: Make QA, Security, Deployment, Portfolio, and Cost Guard executable
- Turn documentation contracts into enforceable runtime policies.
- Require structured QA evidence.
- Block promotion on configured critical security findings.
- Require quality gates before preview/production promotion.
- Publish portfolio claims only from verified capabilities.
- Enforce cost limits at agent/tool/deploy boundaries.
- Test circuit breakers.
- Commit the batch.

### Task 9: Migrate CLI/headless runtime
- Port the minimum Cline CLI runtime needed by KOVI.
- Replace Cline branding/configuration with KOVI equivalents while retaining upstream notices.
- Connect CLI execution to the KOVI orchestrator and Cost Guard.
- Run CLI unit/integration tests.
- Commit the batch.

### Task 10: Migrate host/VS Code integration selectively
- Port generic host abstractions, terminal/file/editor bridges, and diagnostics.
- Keep KOVI intelligence in shared core.
- Add workspace, file, terminal, and diagnostics smoke tests.
- Commit the batch.

### Task 11: Migrate SDK/export surfaces
- Port public/runtime-relevant SDK contracts.
- Rename exports to KOVI namespaces.
- Add API contract tests.
- Commit the batch.

### Task 12: Add migration provenance
- Create docs/KOVI_CLINE_MIGRATION.md.
- Record upstream snapshot, migrated modules, KOVI modifications, divergences, and attribution requirements.
- Add migration status to PROJECT_EVOLUTION.md.
- Commit documentation.

### Task 13: Full quality gate
- Run format/lint, typecheck/build, unit/integration, security/dependency, and repository tests.
- Run browser QA only where applicable and within Cost Guard limits.
- Reconcile the result against the migration manifest.
- Record failures and repairs.
- Commit the verified state and update the PR.

### Task 14: Final review and merge readiness
- Review the full diff for secrets, generated files, accidental upstream-only configuration, and domain leakage.
- Confirm attribution and Apache-2.0 notices.
- Confirm Cost Guard prevents unbounded retries/deployments/QA.
- Confirm KOVI lifecycle and agent roles are executable.
- Publish completed, partial, and intentionally excluded areas.