# KOVIAN Local QA Standard

## Purpose

Use this checklist for every KOVIAN user-facing change. It complements automated tests and does not replace them.

## Before QA

- Confirm the affected repository and running environment.
- Confirm the build/type/compile step passes.
- Confirm the relevant automated tests pass, or record the exact blocking failure.
- Verify no secrets or local-only configuration were committed.
- Review the changed files and confirm unrelated work was preserved.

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


## Local Chromium runner

The canonical local ecosystem validation is orchestrated from KOVI AI:

```bash
npm run kovian:up
npm run kovian:validate
```

The validation sequence includes the Fitness, Finance and KOVI AI frontend Chromium smoke suites after the relevant frontend builds. Each frontend exposes:

```bash
npm run qa:chromium
```

The suites run real Chromium against the local application, including desktop Chromium in the ecosystem gate. Mobile Chromium remains available in each Playwright configuration for responsive regression runs.

### Browser evidence

Playwright retains traces and screenshots on failure. The ecosystem validator writes machine-readable and HTML validation reports under `artifacts/local-validation/`. A Chromium failure makes the ecosystem validation fail and therefore prevents the local gate from being considered ready.

### QA contract

A smoke test must verify the real rendered application, not a mocked component tree. At minimum it checks:

- HTTP navigation succeeds.
- The document is visible and has a language.
- Critical product identity is rendered.
- Known startup/runtime error text is absent.
- Uncaught page errors and browser console errors are zero.
- Desktop Chromium is covered by the release gate.
- SPA deep-link routes are explicitly smoke-tested because server fallback failures can otherwise produce false-positive root-page QA.
