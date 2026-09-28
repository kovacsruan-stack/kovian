# Integrating domain rules into product services

## Suggested request path

1. Authenticate the request in the product backend.
2. Resolve tenant, actor, and roles from verified server-side identity.
3. Authorize the requested operation and tenant scope.
4. Validate the payload with a domain constructor.
5. Persist within a transaction, applying uniqueness and concurrency constraints.
6. Emit a minimized audit event and an outbox event in the same transaction when supported.
7. Return a DTO that excludes secrets and internal-only fields.

## Financial and inventory operations

- Store monetary amounts as integer minor units. Convert from user-entered decimal currency at the API boundary.
- Use a database transaction and row lock/conditional update for stock reservation; the pure `reserveStock` helper alone cannot prevent concurrent overselling.
- Use an idempotency key with a server-side unique constraint for retryable payment creation and monthly billing generation.
- Do not mark a payment as paid until the trusted payment workflow confirms it.
- Keep payment provider credentials and webhook secrets server-side.

## Product ownership

Each product owns its operational records and migrations. Cross-product reporting should consume authorized projections or events rather than querying another product's private tables. Fitness, Finance, and KOVI AI remain canonical in their own repositories; this package supplies reusable rules, not replacement implementations.
