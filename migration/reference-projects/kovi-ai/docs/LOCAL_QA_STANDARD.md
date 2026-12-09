# KOVIAN Local QA Standard

Local browser QA is the canonical validation layer for user-facing changes.

## Required validation

Before considering a frontend change complete:

1. Start the local application and verify the health/runtime endpoint.
2. Open the application with the local browser QA integration.
3. Verify the initial shell renders without a blank/black screen.
4. Verify PT-BR and EN language switching.
5. Verify direct/deep links resolve without a 404, blank or black screen.
6. Verify navigation, primary actions, forms and error states.
7. For changes affecting data, verify loading, success, empty and failure states.
8. Verify responsive/mobile layout and horizontal overflow.
9. Run the frontend unit suite and production build.
10. Run Playwright Chromium E2E coverage for the affected flow.
11. Run `git diff --check` before committing.

## Canonical browser command

From each affected frontend:

```powershell
npm run qa:chromium
```

The KOVI AI browser suite requires a healthy local control plane by default. Set `KOVI_QA_SKIP_HEALTH=true` only for intentional frontend-only runs.

## Local ecosystem validation

The KOVIAN control-plane repository provides the combined validation command:

```powershell
npm run kovian:validate
```

It checks service health, tracked environment files, KOVI typecheck/lint/tests/runtime build/PWA validation, backend tests, frontend lint/tests/build/Chromium QA and representative SPA routes.

When Docker Compose local environments are available:

```powershell
npm run kovian:up
npm run kovian:validate
```

The startup helper waits for started services to report healthy before returning.

For browser QA without hosted CI or Desktop Commander, use isolated frontend ports: KOVI AI `5176`, KOVIAN Fitness `5175` and KOVIAN Finance `5174`. The integrated KOVI runtime remains available at `http://127.0.0.1:3003/app/`.

## Runtime targets

| Product | Frontend | Runtime/API |
| --- | --- | --- |
| KOVI AI | `http://127.0.0.1:5176/app/` (QA) · `http://127.0.0.1:3003/app/` (integrated) | `http://127.0.0.1:3003/health` |
| KOVIAN Finance | `http://127.0.0.1:5174/app/` | `http://127.0.0.1:8082/actuator/health` |
| KOVIAN Fitness | `http://127.0.0.1:5175/` | `http://127.0.0.1:8081/actuator/health` |

## UX rule

End-user screens stay simple. Operational configuration, provider credentials, retry policies, budgets and infrastructure controls belong in backend/runtime configuration whenever possible.

## Regression rule

A browser regression found locally must be reproduced in an automated test when practical. Prefer stable semantic selectors and accessible labels over CSS implementation details.

## Safety

Do not print or commit `.env.local`, access tokens, API keys or provider secrets. Local QA must use the existing development credentials/session mechanism and must not require production secrets.

## Ecosystem rule

KOVI AI, KOVIAN Finance and KOVIAN Fitness share the same QA expectations while retaining their domain-specific workflows.
