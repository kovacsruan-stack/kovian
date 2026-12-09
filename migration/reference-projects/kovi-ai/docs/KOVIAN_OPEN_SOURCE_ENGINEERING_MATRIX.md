# KOVIAN Open Source & Engineering Matrix

Updated: 2026-09-22

## Adopted baseline

| Reference | Project(s) | Decision | Practical use |
|---|---|---|---|
| TanStack Query 5 | KOVI AI / Finance / Fitness | ADOPT | Server-state caching, retries, deduplication and invalidation |
| React Hook Form 7 | KOVI AI / Finance / Fitness | ADOPT | Typed, performant forms |
| Zod 4 | KOVI AI / Finance / Fitness | ADOPT | Runtime and TypeScript validation at boundaries |
| Vitest | KOVI AI / Finance / Fitness | ADOPT | Fast Vite-native unit tests |
| Playwright | KOVI AI / Finance / Fitness | ADOPT | Browser/E2E regression testing |
| Testcontainers | Finance / Fitness | ADOPTED | Real PostgreSQL integration testing; already present in Maven builds |
| OpenTelemetry | Ecosystem | PLAN | Shared traces/metrics after collector contract is defined |
| Spring Modulith | Backend | PLAN | Architecture validation after module boundaries are audited |
| shadcn/ui | Frontends | SELECTIVE | Accessible primitives without replacing KOVIAN visual identity |
| TanStack Table / Virtual | Finance / Fitness | PLAN | High-volume tables and lists |

## Reference-only projects

- Actual Budget: finance architecture and UX reference.
- Firefly III: finance domain reference for budgets, categories, imports, rules and reporting. AGPL-3.0: no code incorporation without legal review.
- Admin templates: information architecture reference only; do not copy application code wholesale.

## License and security policy

1. Prefer MIT, Apache-2.0, BSD and similarly permissive licenses for incorporated code.
2. Audit transitive dependencies, not only top-level licenses.
3. Treat AGPL/GPL components as reference-only unless the intended distribution model is legally approved.
4. Lock versions and run dependency audits before releases.
5. Prefer upstream CLI/library usage over abandoned wrapper actions.
6. Reject dependencies with unacceptable maintenance, security, bundle or architectural cost.

## Implementation status

- QueryClient providers and bounded cache/retry defaults are available across the three frontends.
- Vitest + jsdom test infrastructure is available across the three frontends.
- Playwright is installed as the browser regression baseline.
- React Hook Form and Zod are installed as the shared form/validation baseline.
- Finance has budget-period regression coverage.
- Finance and Fitness already include Testcontainers PostgreSQL dependencies.
- Production dependency audits with development dependencies excluded report zero vulnerabilities for all three frontends.

## Next migration wave

1. Convert manual fetch + window.location.reload() flows to query/mutation hooks.
2. Add Playwright smoke tests for authentication and critical navigation.
3. Expand PostgreSQL integration coverage around financial transactions/budgets and Fitness authentication/workouts.
4. Introduce OpenTelemetry with one shared exporter/collector contract.
5. Evaluate Spring Modulith boundaries before enforcing architecture rules.
6. Add TanStack Table/Virtual only where real dataset size justifies it.
