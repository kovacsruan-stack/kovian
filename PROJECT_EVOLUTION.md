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

## 2026-09-23 — Ecosystem continuous hardening

- Created isolated hardening branches for KOVI AI, KOVIAN Fitness, KOVIAN Finance and the control plane.
- Added durable continuation checkpoints to all four repositories.
- Preserved domain ownership and KOVI orchestration boundaries.
- Standardized the next validation order across products: static/type/compile → tests → security/dependencies → runtime → Chromium QA → cross-repository contract review.
- No cross-product production promotion is implied by these checkpoint commits.


## 2026-09-28 — Local validation and registry hardening

- Added a local control-plane validation script that does not require GitHub Actions, Docker, deployment, or external services.
- Documented the local validation entry point in the repository README and QA standard.
- Extended registry checks to validate schema versions, integration-to-contract references, and owner-scoped governance integrations.
- Corrected the `kovi-events` integration to reference the registered `kovi-event-runtime-v1` contract.
- Added portfolio regression coverage for duplicate integration/contract IDs and unresolved contract references.
- Validation script and unit tests were not executed in this session; no production readiness is implied.
