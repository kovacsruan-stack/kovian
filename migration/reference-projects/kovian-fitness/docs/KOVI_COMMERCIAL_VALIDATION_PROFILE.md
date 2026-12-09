# KOVIAN Fitness — Commercial Validation Profile

## Required gates
- Maven compile/package
- unit tests
- integration tests
- security tests
- Flyway migration validation
- actuator health
- frontend TypeScript/build
- frontend lint
- API smoke checks
- tenant/authorization contract checks

## Domain-specific gates
- Student 360 remains Fitness-owned.
- KOVI federation remains bounded and authenticated.
- Fitness persistence cannot be mutated through generic KOVI tools.
- Safety/provenance controls remain intact.
- Production mutations remain behind Fitness-owned services.

## Delivery evidence
A commercial delivery candidate must include commit SHA, validation profile version, backend/frontend results, migration result, security result, federation checks, known limitations and release approval evidence.

## Failure handling
Failed gates become KOVI DEV repair tasks. Repairs occur in isolated worktrees and must pass the complete mandatory gate set before release readiness.
