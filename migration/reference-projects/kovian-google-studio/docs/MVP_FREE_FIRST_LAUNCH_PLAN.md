# KOVIAN — Free-First MVP Launch Plan

**Updated:** 2026-09-26  
**Status:** Execution checklist; no merge or deployment authorized.

## Objective

Release usable MVPs for KOVIAN Central, Finance, Fitness and KOVI AI while keeping recurring costs at zero where practical. Prefer open-source software, existing free tiers and local validation. A free tier is not assumed to be production-suitable until its limits, persistence, security and availability are checked.

## Non-negotiable safeguards

- Do not merge pull requests, change `main`, publish or deploy without explicit approval.
- Do not remove routes, data, authentication, authorization, integrations or domain logic merely to reduce scope.
- Never put service-role keys, provider keys, signing secrets or internal API keys in frontend variables or committed real environment files.
- Keep domain data authoritative in its domain product; KOVI AI is the orchestration layer.
- Do not depend on GitHub Actions for validation while credits are unavailable. Do not interpret a missing CI result as a passing test.
- Record every validation as **passed**, **failed**, or **not run**, with the command/environment where applicable.

## Release order

### Gate 0 — Establish a reliable baseline
- [ ] Confirm each repository's default branch, active MVP branch, open PR, and exact base/head commit.
- [ ] Inspect the complete PR diff and verify it contains only intended changes.
- [ ] Identify current deployment URLs and whether each is a preview or a production URL.
- [ ] Capture current known-good URLs and rollback/recovery instructions.
- [ ] Check for committed credentials and accidental environment files; rotate any real exposed credential before release.

### Gate 1 — Free-tier and architecture audit
For each service, record provider, free-tier limits, sleep/hibernation behavior, database/storage limits, bandwidth, build minutes, domain/SSL support, backup/export path and what happens when a quota is exhausted.
- [ ] Classify every external dependency as **required for MVP**, **optional**, or **defer**.
- [ ] Remove no dependency until references, runtime paths and tests demonstrate it is unused.
- [ ] Prefer one existing database/service per domain over adding infrastructure.
- [ ] Avoid paid APIs as defaults. For AI, retain free-first routing and a clear failure state when no eligible provider is available; never silently incur charges.
- [ ] Confirm local development and production configuration are distinct.

### Gate 2 — Production configuration and security
- [ ] Inventory required environment variables from application code and deployment configuration.
- [ ] Provide safe example values only; no real secrets in Git.
- [ ] Configure production CORS with exact allowed origins.
- [ ] Verify JWT/session signing secrets are high entropy and unique per environment.
- [ ] Verify server-only credentials stay server-side.
- [ ] Verify authentication, role checks, workspace/tenant isolation and internal service authentication.
- [ ] Verify rate limits, request-size limits, error handling and safe logging.
- [ ] Verify database migrations, persistent storage, backup/export and restore procedure.
- [ ] Confirm health/readiness endpoints and useful logs without leaking sensitive data.

### Gate 3 — MVP scope by product

#### KOVIAN Central
- [ ] Product directory links to the intended live product URLs.
- [ ] Essential ecosystem configuration and contracts are documented.
- [ ] Product links distinguish unavailable, local-only and deployed services.
- [ ] No advanced orchestration is required for the central landing/control-plane MVP.

#### KOVIAN Finance
- [ ] Sign-in/session and user data isolation.
- [ ] Create, read, edit and delete financial transactions with validation.
- [ ] Accounts and balances remain consistent after refresh.
- [ ] Empty, loading, error and success states are understandable.
- [ ] Export/backup path exists before real financial data is used.
- [ ] Advanced reports, forecasting, AI insights and secondary modules may remain accessible but are not release blockers unless the core flow depends on them.

#### KOVIAN Fitness
- [ ] Authentication and CLIENT/TRAINER/ADMIN authorization.
- [ ] Core student, workout and calendar flows work for the correct role.
- [ ] A user cannot access another user's records by changing an identifier or URL.
- [ ] Data survives refresh and a new session.
- [ ] Safety-relevant fitness information is not hidden by navigation simplification.
- [ ] Advanced analytics and automation can be deferred only if core workflows do not depend on them.

#### KOVI AI
- [ ] Authentication, conversation creation, chat response and conversation history.
- [ ] Provider configuration fails safely when no free/eligible provider is available.
- [ ] Free-only policy is enforced in runtime selection, not just documented in an example file.
- [ ] Usage/rate limits and provider timeouts prevent runaway usage.
- [ ] Tool execution remains permission-scoped and confirmation-gated where required.
- [ ] Local model support is optional and documented with hardware requirements.
- [ ] Projects, development tools, research and automations remain secondary unless required by the MVP.

### Gate 4 — Local validation without paid CI
Run from a clean checkout using the repository's documented Node/Java versions and lockfiles.
- [ ] Install dependencies reproducibly (`npm ci`; Maven wrapper for Java).
- [ ] Run typecheck/build and lint for each changed frontend/backend.
- [ ] Run unit/integration tests available in the repository.
- [ ] Run migration/schema checks where available.
- [ ] Run local smoke checks and Playwright Chromium QA for changed user-facing flows.
- [ ] Test desktop and mobile layouts, language controls, navigation, refresh/deep links, loading/empty/error states.
- [ ] Test unauthorized access and cross-user/role boundaries.
- [ ] Record commands, outcomes and any skipped checks in the PR.
- [ ] Do not wait for or spend credits on GitHub Actions.

### Gate 5 — Cross-product integration
- [ ] Verify Central links to the intended Finance, Fitness and KOVI AI URLs.
- [ ] Verify production URLs are not localhost URLs or temporary preview URLs.
- [ ] Verify internal service calls use server-side credentials and exact origins.
- [ ] Verify contract versions and backward compatibility.
- [ ] Test failure behavior when another product is unavailable.
- [ ] Confirm one product's outage does not corrupt another product's data.

### Gate 6 — Release decision
A product is **MVP-ready for a release decision** only when:
- [ ] Core user journeys pass locally.
- [ ] Authentication, authorization and persistence are verified.
- [ ] Required production environment variables are known and configured.
- [ ] No unresolved critical security/data-integrity issue remains.
- [ ] Free-tier limits and cost exposure are understood.
- [ ] Rollback/backup path is known.
- [ ] Evidence is recorded in the relevant PR.

Passing this checklist does not itself authorize merge or deployment. Obtain explicit approval before either action.

## Initial repository observations (2026-09-26)

- Finance, Fitness and KOVI AI have frontend package scripts for build, lint, unit tests and Playwright QA. These are available validation paths, but they have **not been executed as part of this documentation change**.
- The three frontend package manifests specify Node.js `>=24 <25`; use a compatible Node 24 environment for reproducible validation and verify the selected free host supports the required runtime/build.
- Frontend environment examples contain localhost product URLs. Those are appropriate for local development but must not be used as production integration URLs.
- Fitness frontend's example config points its API proxy to a hosted API by default. Confirm that endpoint is intentionally the target for the environment being tested.
- KOVI AI's example config includes multiple provider keys and a free-only setting. Confirm the runtime enforces free-only routing and that provider quota exhaustion returns a controlled error without falling back to a billable provider.
- The KOVIAN central repository contains local Docker/Postgres/observability tooling. Treat it as local development/homologation infrastructure, not a requirement to run all components in production.

## Current known PRs

- Central hardening checkpoint: https://github.com/kovacsruan-stack/kovian/pull/8
- Finance navigation MVP: https://github.com/kovacsruan-stack/kovian-finance/pull/20
- Fitness navigation MVP: https://github.com/kovacsruan-stack/kovian-fitness/pull/23
- KOVI AI navigation MVP: https://github.com/kovacsruan-stack/kovi-ai/pull/26

## Validation record for this plan

- Repository metadata/tree and selected manifests/environment examples inspected remotely on 2026-09-26.
- No application build, unit test, browser test, security scanner or live production flow was executed by this documentation change.
- No PR was merged, no default branch was changed, and no deployment was performed.


## Repository-specific validation commands (verified against current manifests)

Run these from a clean checkout. These are commands to execute, not test results.

### KOVIAN Finance
- Frontend: `cd frontend && npm ci && npm run build && npm run lint && npm test`
- Browser QA: `cd frontend && npx playwright install chromium && npm run qa:chromium`
- Backend: `./mvnw test` (Java 21)
- Frontend scripts present: build, lint, Vitest, Playwright E2E and Chromium QA.
- Lockfile present: `frontend/package-lock.json`.
- Vite defaults the API proxy to `http://localhost:8082`; override `VITE_API_PROXY_TARGET` for the intended environment. Its non-hosted build writes into the backend static resources directory, so verify build output and packaging together.

### KOVIAN Fitness
- Frontend: `cd frontend && npm ci && npm run build && npm run lint && npm test`
- Browser QA: `cd frontend && npx playwright install chromium && npm run qa:chromium`
- Backend: `./mvnw test` (Java 21)
- Frontend scripts present: build, lint, Vitest, Playwright E2E and Chromium QA.
- Lockfile present: `frontend/package-lock.json`.
- Vite defaults `VITE_API_PROXY_TARGET` to a hosted API URL. Override explicitly for local QA; otherwise local tests may unintentionally exercise a remote backend. Confirm the default remains the intended public API before release.
- The backend declares PostgreSQL, Redis, mail, object storage/MinIO and observability-related dependencies. Verify which services are mandatory for core journeys and whether they can be disabled or replaced in the MVP without weakening persistence, authentication or required workflows. Do not remove dependencies solely based on this list.

### KOVI AI
- Backend/core: `npm ci && npm run check`
- Runtime bundle: `npm run build:runtime`
- Frontend: `cd frontend && npm ci && npm run build && npm run lint && npm test`
- Browser QA: `cd frontend && npx playwright install chromium && npm run qa:chromium`
- Lockfiles present: root `package-lock.json` and `frontend/package-lock.json`.
- Frontend Vite proxies `/v1` and `/health` to `127.0.0.1:3003` in development/preview. Verify deployment routing separately; a browser build must not assume that loopback points to the backend in a separate service.
- `npm run check` includes typecheck, lint, unit tests and PWA verification; it does not by itself prove that the bundled runtime starts or that provider calls succeed.

### KOVIAN Central
- The repository's README defines the central control-plane role and links the local QA standard. Follow the repository's documented QA standard for any code/UI change.
- Do not treat the central repository's local Docker/Postgres/observability setup as a production requirement without a specific need.

## Free-first cost-risk findings to verify

- A free application host does not imply a free or persistent database, Redis, object storage, email delivery, logs or AI inference.
- Fitness's declared Redis, mail and object-storage integrations may add operational cost or setup burden. Map them to actual MVP paths before deciding whether to defer them.
- Finance includes Redis and PostgreSQL integrations. Confirm whether Redis is required for authentication/session or caching and what happens when it is unavailable.
- KOVI AI's free provider strategy is documented, but the release gate must test actual runtime behavior: no configured provider, quota/rate-limit errors, provider timeout, and proof that a billable provider is never selected while free-only mode is enabled.
- Do not add a new vendor to solve a problem until the existing deployment and account limits have been checked.

## Next execution batch

1. Run the commands above in the available local environment using Node 24 and Java 21; do not rely on Actions.
2. If the environment or credentials needed for a test are unavailable, record the test as **not run** rather than passing.
3. Fix only reproducible blockers on the relevant work branch; add regression tests where practical.
4. Re-run the narrow failing test, then the applicable full validation set.
5. Update each PR with evidence and remaining risks. Keep all PRs unmerged until explicitly approved.

## Concrete MVP screen and feature reduction — 2026-09-26

This is the active scope boundary for the first launch. The objective is to reduce the **default user journey and visible navigation**, not to delete domain logic or data. Secondary routes stay in the codebase until usage, dependencies, authorization and data migration implications have been reviewed.

### KOVIAN Central — control plane only
**Keep in the first-launch surface**
- Ecosystem overview and links to the four canonical repositories/products.
- Product status/availability and environment-aware links.
- Essential contracts, architecture and release/health documentation.

**Defer from the user-facing MVP**
- New product surfaces for Business, Analytics and Marketplace until they have a working, independently validated product journey.
- Advanced orchestration, autonomous operations and observability dashboards as launch-critical UI.
- Duplicate product functionality that belongs in Finance, Fitness or KOVI AI.

### KOVIAN Finance — personal finance core
**Keep prominent**
- Overview/dashboard.
- Transactions.
- Accounts and balances.

**Secondary / defer from primary navigation**
- Transfers, cards, budgets, goals, reports, forecasting, net worth, insights, debts, notifications, calendar, recurring transactions, categories, settings and import/export.
- Keep settings, export/backup and any data-protection controls reachable when required; do not hide a safety or data-portability control merely to make the menu shorter.
- Do not remove routes, financial records, account calculations, or transaction mutation logic in this navigation pass.

### KOVIAN Fitness — training and coaching core
**Keep prominent by role**
- CLIENT: dashboard, workouts, calendar, progress.
- TRAINER: dashboard, calendar, students, trainer workouts.
- ADMIN: dashboard, calendar, students, finance.

**Secondary / defer from primary navigation**
- Advanced analytics, automations, content, commercial/marketplace, relationship/check-in monitoring, inventory, business units, brand studios, learning, knowledge management, platform expansion, and advanced administration.
- Keep account/profile, communication, notifications, privacy, nutrition, physical assessments and safety-relevant information reachable in role-appropriate secondary navigation.
- Preserve all route-level role checks and tenant/user isolation. Navigation visibility is not authorization.

### KOVI AI — assistant core
**Keep prominent**
- Overview.
- Chat and conversation history.
- Projects.

**Secondary / defer from primary navigation**
- Code workspace, development task orchestration, research/knowledge ingestion, automations/integrations and advanced settings/API-key management.
- Keep security settings, usage/cost visibility and key management reachable; do not remove them from the product.
- Do not enable paid-provider fallback to simplify the experience. Free-only policy and permission-gated tool execution remain release requirements.

### Implementation rules for this reduction
1. Keep the first screen/menu focused on the role's core journey; place secondary modules behind a clearly labeled **More** or equivalent entry.
2. Do not delete routes or database tables in this pass. A hidden route is not a security boundary; server-side authorization remains mandatory.
3. Preserve direct links and redirects for existing routes where feasible so bookmarks do not break.
4. Do not remove export, privacy, security, account recovery, billing/plan state, or other controls needed to protect user data.
5. Remove a screen/function permanently only after confirming it has no inbound route/link, no API consumer, no cross-product contract, no persisted data dependency and no required user workflow.
6. The current navigation PRs are a **navigation-scope reduction**, not proof that underlying features have been removed or that any product is release-ready.


## Execution status snapshot — 2026-09-26

This snapshot separates repository-level preparation from verified product readiness. It is intentionally conservative: source inspection and the existence of scripts are not runtime evidence.

| Product | Work currently represented by the open MVP PR | Build/typecheck | Unit/integration tests | Browser QA | Auth + persistence | Release status |
|---|---|---|---|---|---|---|
| KOVIAN Central | Ecosystem hardening and launch documentation | Not run in this checkpoint | Not run in this checkpoint | Not run in this checkpoint | Not verified in this checkpoint | Not release-cleared |
| KOVIAN Finance | Secondary navigation/deep-link behavior | Not run in this checkpoint | Not run in this checkpoint | Not run in this checkpoint | Not verified in this checkpoint | Not release-cleared |
| KOVIAN Fitness | Secondary navigation/deep-link behavior | Not run in this checkpoint | Not run in this checkpoint | Not run in this checkpoint | Not verified in this checkpoint | Not release-cleared |
| KOVI AI | Secondary navigation and provider environment guardrails | Not run in this checkpoint | Not run in this checkpoint | Not run in this checkpoint | Not verified in this checkpoint | Not release-cleared |

### Evidence required to advance a product

A product can move from **not release-cleared** only when its own PR contains:
1. Exact commit SHA and a reviewed, scoped diff.
2. Actual build/typecheck and test outcomes, including commands and runtime versions.
3. Browser evidence for the core journey and direct/deep links where applicable.
4. Authentication, authorization, tenant isolation and persistence checks.
5. A documented production configuration and cost/quota failure behavior.
6. A recorded decision on remaining defects and rollback/backup readiness.

A deployment status, successful build badge, or source-level review alone does not satisfy these requirements. If a validation environment, secret, service, or quota is unavailable, record **not run** and name the blocker; do not convert it to a pass.

### Safe execution boundary

- Keep work on isolated feature/documentation branches.
- Do not merge, change `main`, or manually publish/deploy without explicit approval.
- Before pushing application code, verify whether repository integrations automatically deploy from branch updates. If that behavior cannot be ruled out, limit the change to read-only review or documentation and report the constraint.


## Post-merge CI baseline — 2026-09-26

The MVP PRs were merged into each product's `main` with explicit approval. The first GitHub Actions runs observed immediately after those merges completed with failures. This is a **failed validation baseline**, not evidence that the applications themselves are broken; detailed step logs were not retrievable through the available connector, so the root causes remain unconfirmed.

| Repository | Main commit | Observed workflow result | Follow-up |
|---|---|---|---|
| Central | `8a490eb4daaf11af986930bdda787fa93f522b0c` | Platform validation: failed; other checks included failed/cancelled results | Inspect check annotations and job logs in GitHub Actions; run the local stack validation |
| Finance | `2e46c0843ff4d112d3dacda618416dabf48c4271` | CI build, diagnostic, security, frontend QA and PWA checks reported failures | Retrieve each job's annotations/artifacts; run Maven and frontend validation locally |
| Fitness | `d02132e7c864d528489f431294d74ca573d11db9` | Frontend/backend/build/QA/security/PWA checks reported failures; deploy check skipped | Retrieve annotations and logs; isolate whether failures are setup, dependency, test or build related |
| KOVI AI | `109cf1728d0fcd312db768ff7ff1a07168ae217d` | Frontend validation, security, diagnostic and check workflows reported failures | Retrieve annotations and logs; run root and frontend validation locally |

### Immediate validation actions

1. Open the linked Actions runs from each repository's **Actions** tab and inspect the first failing step and check annotations. The available connector returned no step summaries and could not retrieve the log blobs/artifacts for these runs.
2. Do not rerun workflows merely to obtain a green badge while CI credits or quotas are constrained.
3. Reproduce the first concrete failure locally with the repository's documented Node 24 / Java 21 toolchain and lockfiles.
4. Fix only a confirmed root cause, add a regression test where practical, and record the exact command and result.
5. Do not treat merge success as release readiness. All four products remain **not release-cleared** until their core journeys, security boundaries and persistence are verified.

