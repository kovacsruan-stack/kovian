# KOVIAN Project Evolution

## Purpose

This file records the engineering evolution of the KOVIAN ecosystem control plane and the delivery gates used to coordinate its repositories.

## Current ecosystem

- KOVIAN: ecosystem control plane, registry, contracts, governance and release coordination.
- KOVI AI: intelligence, orchestration, agent runtime and development automation.
- KOVIAN Fitness: fitness domain product and source of truth.
- KOVIAN Finance: finance domain product and source of truth.

## Delivery standard

Every production change follows this order:

1. Inspect the affected repository and existing contracts.
2. Implement the smallest production-safe change.
3. Run static, type, compile and automated test validation applicable to the change.
4. Run security and dependency checks when applicable.
5. Run the real local runtime and Chromium browser QA for user-facing changes.
6. Review the diff and preserve unrelated work.
7. Commit with a focused message.
8. Promote only when validation evidence is available or a documented external blocker is isolated.

## Local QA

Chromium/Playwright is the canonical browser-validation approach for web products. Source inspection and build success do not replace runtime browser validation.

## Cross-repository principle

Domain repositories remain the source of truth for domain data. KOVI AI provides intelligence and orchestration. KOVIAN coordinates contracts, topology, compatibility and delivery without duplicating domain ownership.

## Change log

New evolution entries should record the date, affected repository, intent, validation evidence and any known blocker. Keep entries concise and factual.

## 2026-09-23 — Cline-derived KOVI foundation

- Created `feat/kovi-cline-foundation` from `main`.
- Added the Cline-derived architecture decision and attribution notice.
- Added KOVI agent roles and orchestration contracts.
- Added Project Factory, QA Engine, Cost Guard, Deployment Engine and Portfolio Engine specifications.
- Added initial TypeScript contracts for orchestration, project planning and resource protection.
- Preserved the boundary where KOVI AI owns intelligence/orchestration and KOVIAN remains the ecosystem control plane.

## 2026-09-23 — Cline runtime migration phase 1

- Frozen upstream Cline snapshot at `9c0e4aaee09f6593eb8d06ec4a35bf19b7dc33f1`.
- Added `docs/KOVI_CLINE_MIGRATION.md` with provenance, mapping and explicit exclusions.
- Added `packages/kovi-runtime` with initial runtime task/event/tool contracts and budget enforcement.
- Added runtime budget tests for tool calls and retries.
- Source-level migration remains incremental to avoid overwriting existing KOVI functionality.
