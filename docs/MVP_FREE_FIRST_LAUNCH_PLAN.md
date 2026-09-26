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
