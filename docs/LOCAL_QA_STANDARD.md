# KOVIAN Local QA Standard

## Purpose

Use this checklist for every KOVIAN user-facing change. It complements automated tests and does not replace them.

## Before QA

- Confirm the affected repository and running environment.
- Confirm the build/type/compile step passes.
- Confirm the relevant automated tests pass, or record the exact blocking failure.
- Verify no secrets or local-only configuration were committed.
- Review the changed files and confirm unrelated work was preserved.

## Control-plane validation without hosted CI

From the KOVIAN control-plane repository root, run:

    bash scripts/validate_local.sh

This local gate checks Ruby/Python syntax, JSON/YAML parsing, registry consistency, platform foundations, release-readiness metadata and Python unit tests. It does not invoke GitHub Actions, Docker, deployments or external services. It is a control-plane gate only; it does not replace product builds, integration tests or browser QA in the affected product repositories.

## Browser smoke flow

For a web application, validate the real running build in a browser:

1. Application loads without a blank screen or uncaught startup error.
2. Main navigation works.
3. Project identity/logo and primary header are correct.
4. Search opens and behaves correctly when present.
5. Theme toggle works in both directions and persists when designed to persist.
6. Language selector is visible and changes the interface when supported.
7. Primary dashboard/home content is readable at desktop and mobile widths.
8. Forms validate invalid and valid input paths.
9. Loading, empty and error states are usable.
10. Authentication and protected routes do not expose private content.
11. No critical console errors occur during the smoke flow.

## Regression rules

- Prefer deterministic selectors and accessibility-visible labels.
- Test the actual local runtime, not a mocked screenshot.
- Record failures with the route, action, expected result and observed result.
- Do not weaken production authorization or validation merely to make QA pass.
- Do not hide functional defects behind visual-only changes.

## Completion gate

A change is ready to promote only when automated validation and applicable local QA both pass, or when a documented blocking dependency is explicitly known and isolated from the change.

## Local Playwright runner

The canonical browser QA is local and does not depend on Desktop Commander, GitHub Actions credits or another hosted CI service.

From the KOVI AI repository:

    npm run kovian:up
    npm run kovian:qa

The local runner installs the Chromium browser when necessary and executes the Playwright suites for KOVI AI, KOVIAN Fitness and KOVIAN Finance. Each suite covers desktop Chromium and mobile Chromium.

For a single frontend:

    cd frontend
    npm run qa:chromium
    npm run test:e2e

`qa:chromium` is the fast desktop release smoke. `test:e2e` runs the complete configured browser matrix.

### Browser evidence

Playwright retains traces and screenshots on failure. The ecosystem validator writes machine-readable and HTML validation reports under `artifacts/local-validation/`. The ecosystem browser runner writes its summary under `artifacts/local-qa/latest.json`. Browser failures make the corresponding local QA command fail.

### Exploratory browser layer

Opera Browser Connector may be used for manual visual/exploratory inspection after deterministic Playwright QA. It is complementary, not the source of truth for automated regression.

### QA contract

A smoke test must verify the real rendered application, not a mocked component tree. At minimum it checks:

- HTTP navigation succeeds.
- The document is visible and has a language.
- Critical product identity is rendered.
- Known startup/runtime error text is absent.
- Uncaught page errors and browser console errors are zero.
- Desktop Chromium is covered by the release gate.
- Mobile Chromium is available through the full local suite.
- Browser QA must be run against the real local application after rebuilding the affected frontend.
- If the local runtime and repository source disagree, stop and refresh the runtime before interpreting UI evidence.
- A green source-level test/build does not override a failing browser smoke test.
- SPA deep-link routes are explicitly smoke-tested where applicable.
