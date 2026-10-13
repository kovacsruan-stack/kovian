# Database migration notes

- Migrations are append-only once applied to shared environments.
- Do not edit a migration that has been applied; add a new versioned migration.
- Every tenant-owned entity must carry `tenant_id`.
- Cross-tenant references are guarded with composite foreign keys where applicable.
- Authentication and membership checks must be enforced in the API before exposing tenant data.
- Never treat a request header or request body tenant ID as authorization.
- Before production use, add PostgreSQL integration tests that apply every migration and verify tenant boundary constraints, uniqueness, deletion behavior and concurrent booking rules.
