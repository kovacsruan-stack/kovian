# KOVIAN Fitness — Production Operations

## Domain ownership
Fitness is the source of truth for students, assessments, workouts, execution, attendance, progression and Fitness safety governance. KOVI provides generative reasoning and must not bypass Fitness authorization.

## Runtime invariants
- Production federation requires KOVI_DOMAIN_FEDERATION_SECRET.
- Distributed replay protection requires shared Redis.
- Storage credentials remain externalized.
- AI mutations remain behind safety, approval and activation governance.
- Owner/workspace boundaries must be enforced server-side.

## Release gates
1. Database migration review.
2. Storage configuration review.
3. Federation secret review.
4. Observability review.
5. Backup/restore review.
6. Frontend/backend compatibility review.
7. Final E2E and security validation.

## Incident handling
- Federation failures should fail closed.
- Storage failures must not expose object credentials.
- AI recommendation failures must preserve deterministic Fitness behavior.
- Authentication/RBAC anomalies are P0 security events.
- Preserve correlation IDs, audit events and affected workspace/user identifiers.

## Recovery
- Restore database and storage consistently.
- Reconcile pending professional/outbox events.
- Rebuild derived operational intelligence after source-of-truth recovery.
- Revalidate federation nonce state before reopening privileged KOVI access.

Automated tests and final production validation are intentionally deferred to the final gate.
