# KOVIAN Validation Engine

The Validation Engine is the local quality gate for the complete KOVIAN ecosystem.

## Commands

- `npm run kovian:up` — brings up every local project whose repository is available as a sibling directory and has `docker-compose.local.yml`.
- `npm run kovian:validate` — executes health checks, KOVI typecheck/lint/tests, Fitness/Finance backend tests and both frontends' builds.
- `npm run kovian:down` — stops the local compose stacks.
- `npm run local:validate` — runs the KOVI-focused validation flow.

## Automatic result

Every validation creates:

- `artifacts/local-validation/latest.json`
- `artifacts/local-validation/latest.html`
- timestamped JSON history

The command exits with code 1 when any check fails, allowing CI, scripts or the KOVI agent to consume the result.

## Release readiness

A project is not considered locally validated merely because implementation is complete. Release readiness requires the relevant checks to pass and the report to contain no failed checks. Implementation percentages remain independent from validation results.

## Repair loop

The report is intentionally machine-readable so KOVI DEV can consume failed checks, create a governed repair task, apply a bounded correction cycle and request validation again. Production changes remain behind existing approval/release controls.
