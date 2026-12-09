# ADR-003: Project Isolation and Domain Ownership

## Status
Accepted

## Decision

Every project operates inside explicit tenant/workspace/project boundaries. KOVI is the orchestration layer; domain products remain authoritative for their own data.

KOVI federation is read-only by default. Cross-domain writes require explicit contracts, authorization, audit and risk-aware approval.

## Consequences

No shared implicit context may be used to bypass ownership. Secrets, files, jobs, logs, usage, costs and repository operations must be project-scoped. Domain contracts must be versioned and backward compatible.
