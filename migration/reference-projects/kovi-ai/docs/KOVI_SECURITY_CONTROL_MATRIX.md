# KOVI Security Control Matrix

## Platform identity
Authentication, sessions, workspace membership, service identity and role lifecycle.

## Authorization
Capability-based tools, project isolation, repository allowlists, protected paths, approval gates and production boundaries.

## AI safety
Prompt/data isolation, memory governance, provider fail-closed behavior, tool permissions and auditable decisions.

## Builder execution
Sandboxing, filesystem boundaries, network policy, process/resource quotas, command allowlists and deterministic evidence.

## Git/GitHub
Repository allowlist, branch policy, protected paths, atomic commits, PR lifecycle, CI evidence and rollback references.

## Secrets
No secret material in prompts, logs, repositories or evidence artifacts. Project secrets are referenced by scoped identifiers rather than copied into model context.

## Supply chain
Dependency provenance, lockfiles, vulnerability scanning, build reproducibility and release evidence.

## Operations
Observability, alerts, backups, restore procedures, deployment gates and incident response.

Each control must be tracked through the canonical lifecycle dimensions in the KOVIAN capability matrix.
