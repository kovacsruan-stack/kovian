# Security integration contract

- Authenticate the caller before invoking domain functions. Never accept a tenant ID, role, or actor identity from an untrusted client as proof of access.
- Derive tenant and actor identity from verified server-side session/token claims.
- Apply tenant scoping to every read, update, delete, background job, export, and aggregate. A tenant filter in application code is defense in depth, not a substitute for database row-level security where available.
- Authorize each action on the server, not only by hiding UI controls.
- Use transactions or equivalent atomic operations for inventory reservations, payment generation, and other read-modify-write workflows.
- Do not log secrets, payment details, or unnecessary personal data. Audit events should avoid sensitive payloads.
- Validate webhook signatures and make external side effects idempotent.
- Add product-specific integration tests against the actual backend before release.
