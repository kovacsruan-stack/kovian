# Database migration notes

- Migrations are append-only once applied to shared environments.
- Do not edit a migration that has been applied; add a new versioned migration.
- Every tenant-owned entity must carry `tenant_id`.
- Cross-tenant references are guarded with composite foreign keys where applicable.
- Authentication and membership checks must be enforced in the API before exposing tenant data.
- Never treat a request header or request body tenant ID as authorization.
- Before production use, add PostgreSQL integration tests that apply every migration and verify tenant boundary constraints, uniqueness, deletion behavior and concurrent booking rules.


## Recent customer-portal migrations

- V9 retires duplicate outstanding invitations and enforces at most one unconsumed, unrevoked invitation per tenant/customer. Validate the cleanup against representative legacy data before rollout.
- V10 replaces the tenant/customer-only booking index with a composite index ordered by tenant, customer, start time descending and booking ID descending, matching the portal's recent-booking query.
- Apply all migrations against a disposable PostgreSQL database and verify Flyway validation plus the portal invitation/revocation and booking-history queries before production rollout. Source-contract tests do not replace database execution.
