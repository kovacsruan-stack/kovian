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

## 2026-10-13 — Unified app and FitHub-referenced foundation

- Expanded the existing unified SaaS branch with a React demo shell hardening pass (local date handling, storage-failure resilience and duration-aware appointment overlap checks).
- Added `apps/api`, an independently written Java 21/Spring Boot API foundation, health endpoint, Flyway/PostgreSQL schema baseline for tenants, memberships, customers, services and bookings, and a Java CI workflow.
- Added local Docker Compose instructions, FitHub adoption constraints, a staged migration plan, and a map of existing Kovian repositories and the capabilities to evaluate.
- FitHub (`QuiK000/FitHub`) is used as a requirements/architecture reference only: GitHub reports no declared license and the root has no `LICENSE`; its source has not been copied. Reuse remains blocked pending explicit permission or a license grant.
- Validation observed on commit `9dbeed386538f11713d4bc7ed91d354c413f6b9c`: platform validation and control-plane CI succeeded; API unit test and package steps succeeded. Later container/documentation commits have separate runs still to verify.
- Known blockers: no production authentication or tenant authorization yet; domain write endpoints intentionally remain unexposed. Cross-repository release matrix still blocks where private sibling repositories return HTTP 404 unless a token with appropriate read access is configured. Artifact quota issues were isolated from validation steps.
- No merge to `main`, production deployment, data migration or production-readiness claim is implied.
