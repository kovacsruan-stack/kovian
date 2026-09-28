# Domain package release gate

This checklist is a required handoff before any product consumes `@kovian/domain` in production.

## Local verification

- [ ] Use Node.js 20 or newer.
- [ ] Run `npm test` from this package directory and retain the complete output.
- [ ] Import the package through its public entry point, not only internal file paths.
- [ ] Verify declared TypeScript types against a minimal consumer project.
- [ ] Run a dependency and license audit; this package currently declares no runtime dependencies.

## Security and correctness

- [ ] Confirm actor identity, tenant identity, and roles come from trusted server-side authentication.
- [ ] Enforce authorization on every read/write path; domain helpers are not an authorization boundary.
- [ ] Enforce tenant isolation in the database and background jobs, including exports and aggregates.
- [ ] Use transactions/unique constraints for idempotency, payment generation, inventory, and state transitions.
- [ ] Validate external webhook signatures and make retries safe.
- [ ] Ensure audit payloads contain only necessary, non-sensitive JSON data.
- [ ] Define retention, deletion, access, and export behavior for personal data.

## Product integration

- [ ] Integrate one product at a time behind a feature flag.
- [ ] Add service-level tests against the actual database and authorization layer.
- [ ] Add migration/rollback plans where schemas change.
- [ ] Confirm API DTOs do not expose internal fields or secrets.
- [ ] Run concurrency tests for inventory, payments, scheduling, and other read-modify-write operations.
- [ ] Document operational ownership, monitoring, and incident response.

## Release decision

Do not mark the package production-ready until all required checks have evidence attached to the pull request. A passing unit suite alone does not establish production readiness. No deployment or merge is implied by this checklist.
