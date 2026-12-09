# KOVIAN Full Validation Runbook

## Purpose

This runbook is the final evidence gate for the ecosystem. It must be executed from the registered Windows workspace before declaring production readiness.

## Local topology

- KOVI AI: 3003
- KOVIAN Fitness API: 8081
- KOVIAN Fitness frontend: 5173
- KOVIAN Finance API: 8082
- KOVIAN Finance frontend: 5174
- Fitness PostgreSQL: 55433
- Fitness Redis: 56380
- Finance PostgreSQL: 55434
- Finance Redis: 56381
- MailDev: 1081 / 1026

## Canonical commands

From KOVI AI:

```bash
npm run kovian:up
npm run kovian:validate
npm run kovian:qa
npm run kovian:down
```

The validator also checks:

- KOVI typecheck/lint/tests/runtime build
- ecosystem verification
- Fitness and Finance backend tests
- all three frontend lint/test/build gates
- Chromium QA
- health/readiness endpoints
- SPA route smoke
- tracked environment files
- credential-pattern scans
- git diff cleanliness

## Cross-domain proof

The runtime proof must exercise:

1. authenticated user/workspace;
2. Fitness Student 360 read path;
3. KOVI orchestration;
4. Finance read-only federation;
5. explicit permission/tool scope;
6. signed identity and replay protection;
7. idempotent retry;
8. domain failure propagation;
9. recovery/retry behavior;
10. audit/evidence output.

## Release rule

Do not convert static implementation percentages into 100% until the runtime evidence exists. A green build is necessary but is not equivalent to full production readiness.
