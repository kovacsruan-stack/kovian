# KOVIAN Release Gates

Use this checklist before promoting any ecosystem product or shared contract.

## Product gates

- [ ] Build and type checks are green.
- [ ] Unit/integration tests are green.
- [ ] Local browser QA covers the critical user journeys.
- [ ] Loading, empty, error, retry and mobile states are reviewed.
- [ ] PT-BR and EN interfaces have matching translation keys where bilingual support exists.
- [ ] Accessibility labels and keyboard interactions are reviewed for critical controls.

## Security gates

- [ ] Dependency/security scans are reviewed.
- [ ] Secrets are not committed and production credentials are environment-managed.
- [ ] Authentication and authorization boundaries are verified.
- [ ] Workspace/domain isolation is verified for cross-product calls.
- [ ] Mutating endpoints have appropriate idempotency/retry semantics.
- [ ] Observability and audit evidence exists for sensitive operations.

## Integration gates

- [ ] Shared contracts are compatible with registered consumers.
- [ ] KOVI AI remains the intelligence/orchestration layer; domain facts remain owned by domain products.
- [ ] Failure and fallback behavior is documented.
- [ ] Rollback or migration steps are known.

## Evidence

Record the commit, QA scope, known limitations and release decision with the deployment artifact. A green CI pipeline alone is not sufficient evidence for production readiness.
