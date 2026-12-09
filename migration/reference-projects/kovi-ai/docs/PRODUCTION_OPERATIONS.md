# KOVI AI — Production Operations

## Runtime invariants
- KOVI is the sole generative intelligence layer.
- Domain products remain authoritative for domain facts.
- Production local execution is forbidden.
- Federation secrets and internal API keys are mandatory in production.
- GitHub access is allowlisted by repository.
- N8N production endpoints must use HTTPS.
- Memory and knowledge ingestion remain governed by scope, workspace and privacy policy.

## Release gates
1. Reproducible build.
2. Database migration review.
3. Security/dependency scan.
4. Integration validation with Fitness and Finance.
5. Observability validation.
6. Backup/restore validation.
7. E2E validation.
8. Rollback plan confirmed.

## Incident priorities
- P0: authentication bypass, tenant isolation failure, unsafe tool execution, data exposure.
- P1: domain federation failure, provider routing failure, persistence failure.
- P2: degraded AI latency, non-critical integration failure.
- P3: UX/documentation issues.

## Recovery
- Disable unsafe tools/providers before changing domain data.
- Preserve correlation IDs and audit records.
- Prefer fail-closed behavior for federation and privileged operations.
- Restore data only after identifying the affected migration/version.
- Re-run reconciliation after recovery.

## Deferred final gate
Automated tests, performance baselines, security penetration checks and disaster-recovery exercises remain final validation work and are intentionally not represented as passed here.
