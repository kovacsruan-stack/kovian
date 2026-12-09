# Shared Contracts

Contracts describe ecosystem boundaries; domain repositories own implementations.

Backward-incompatible changes require a version bump and migration note. Security-sensitive changes require threat review. Documentation alone does not make a contract production-ready.


## Contract readiness checklist

Before promoting a shared contract, verify:

- The owning domain remains the source of truth for domain data.
- Request and response schemas are explicit and versioned when compatibility requires it.
- Authentication, authorization, workspace isolation, and least-privilege scope are defined.
- Idempotency and retry behavior are documented for mutating operations.
- Error semantics are stable enough for consumers to act safely.
- Observability fields such as correlation/request identifiers are preserved across boundaries.
- Backward compatibility is verified against every registered consumer.
- Security-sensitive changes include a threat review and migration note.
- Deprecated fields have an explicit removal policy and migration path.

## Promotion gates

A contract is ready for production only when its schema, compatibility evidence, security review, consumer impact, and rollback/migration path are recorded. Runtime implementations belong in the owning product repository; this repository governs the boundary rather than duplicating domain logic.
