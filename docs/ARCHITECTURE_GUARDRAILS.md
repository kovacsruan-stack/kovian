# Architecture guardrails

## Source of truth
- Fitness data belongs to the Fitness domain repository/service.
- Financial data belongs to Finance; other products must not write around its domain rules.
- KOVI AI is an intelligence/orchestration layer, not the source of truth for business records.
- The KOVIAN repository is the ecosystem control plane, not a duplicate implementation of every product.

## Security baseline
- Never put secrets, API keys, credentials or personal data in source control, fixtures or screenshots.
- Enforce authentication and authorization on the server; hiding a UI button is not authorization.
- Every query and mutation must be scoped to the authenticated organization/tenant.
- Validate inputs at trust boundaries; use parameterized database access.
- Record actor, action, target, timestamp and outcome for privileged or sensitive changes.
- Require explicit confirmation for destructive actions, external publication, money movement or actions with material consequences.
- Apply least privilege to service credentials and integrations.

## Data and APIs
- Version public contracts and document ownership, units, timestamps, timezone and nullability.
- Use idempotency keys for retryable financial or order mutations.
- Make migrations reversible where feasible; document backup and rollback steps.
- Avoid cross-product direct database access. Integrate through APIs/events with defined ownership.
- Use synthetic fixtures in demos and tests.

## Frontend reliability
- Every asynchronous screen has loading, empty, success and error states.
- Avoid full-page flicker caused by conditional remounts; preserve stable layout and state.
- Forms validate input, expose accessible labels and prevent accidental double submission.
- Do not claim that local/demo interactions persist remotely.

## Dependency and open-source reuse
- Review license compatibility, maintenance activity, security advisories, transitive dependencies and integration cost.
- Pin versions for reproducible builds; avoid unbounded versions in production manifests.
- Record upstream attribution and modifications when required by the license.

## Release controls
- Feature branches and pull requests only.
- No direct commits to main for feature work.
- No production deployment or PR merge without explicit authorization.
- Do not use GitHub Actions for this project unless the owner explicitly changes that constraint.
