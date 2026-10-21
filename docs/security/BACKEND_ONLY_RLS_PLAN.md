# KOVIAN backend-only database access and RLS rollout

Status: design and rollout gate. Do not apply tenant RLS to the shared Supabase project until the API runtime uses a dedicated non-owner database role and tenant context is set transaction-locally.

## Target architecture

- The browser calls only the KOVIAN API. It must never receive a database password, Supabase `service_role` key, or direct database credential.
- The API authenticates OIDC access tokens, validates issuer and audience, resolves the authenticated subject to an active tenant membership, and derives the tenant ID server-side. Never trust a tenant ID supplied by the browser as authorization.
- The API connects using a dedicated PostgreSQL role with only the required table/sequence/function grants. It must not be the schema/table owner, a superuser, or a role with `BYPASSRLS`.
- Every tenant-scoped operation executes in a database transaction and sets `kovian.tenant_id` with `SET LOCAL` (or `set_config('kovian.tenant_id', tenant_id, true)`) before tenant-scoped SQL. Transaction-local context prevents pooled connections from leaking one tenant's context to another.
- RLS policies compare each row's `tenant_id` with `current_setting('kovian.tenant_id', true)` using a fail-closed expression. Missing/blank context must match no tenant rows. INSERT/UPDATE policies must have both `USING` and `WITH CHECK` as applicable.
- Tables without `tenant_id` must be classified explicitly as platform-global, append-only audit, lookup/reference, or tenant-owned through a parent relation. Do not blanket-enable RLS without a matching policy and negative tests.

## Rollout phases

1. Inventory every public table, its tenant ownership path, grants, views, functions, triggers, and policies. Include tenant ownership through foreign keys for child tables.
2. Add API tenant context propagation and transaction-bound context; test that it is reset automatically at transaction end and never survives connection-pool reuse.
3. Create a dedicated least-privilege runtime role. Keep migration/owner credentials separate and only available to deployment/migration jobs.
4. In a staging database, enable RLS and add explicit policies per classified table. Apply `FORCE ROW LEVEL SECURITY` only after verifying the runtime role is not owner and all maintenance jobs have a separate safe path.
5. Add integration tests for tenant A vs tenant B on SELECT, INSERT, UPDATE, DELETE, missing context, invalid tenant IDs, pooled-connection reuse, and cross-tenant foreign-key references.
6. Run migrations and the full PostgreSQL integration suite against staging. Confirm API health and all required workflows before promotion.
7. Apply the same reviewed migration to production only after staging passes and rollback/recovery is documented.

## Immediate blockers

- The API currently supports OIDC issuer/audience validation, but production issuer and audience configuration is not yet confirmed.
- The live database currently has public tables without RLS. Do not treat that database as safe for real customer data until the reviewed policies are applied.
- The API datasource must be configured with a dedicated runtime role; using the Supabase project owner/postgres role can bypass RLS and defeats this defense-in-depth boundary.
- The frontend demo currently contains browser-local demonstration state. Do not use it as a source of truth for business records.

## Secret handling

- Store database credentials only in the backend hosting provider's secret/environment settings.
- Never commit `.env` files, credentials, database URLs with passwords, Supabase service-role keys, or OIDC client secrets.
- Browser-exposed publishable keys are not database credentials, but direct database access from the browser remains outside this architecture.
- Rotate any secret if it is accidentally logged or committed.

## Release gate

No real customer/financial data until: dedicated DB runtime role confirmed; OIDC configured; tenant resolution server-side; RLS policy coverage reviewed; cross-tenant integration tests pass; backup and restore verified; frontend no longer treats demo/local state as real data.
