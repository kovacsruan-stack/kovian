# Tenant RLS rollout status

Updated: 2026-10-21

## Verified state

- The repository is on `main`, matching `origin/main` at `49ab24a` before the current uncommitted work.
- Supabase migration history includes `20261021112016 add_fail_closed_tenant_context_policies` (application migration V27).
- The live database reports `kovian_tenant_isolation` on all 39 public tables with UUID `tenant_id`; each policy checks `current_setting('kovian.tenant_id', true)` for both reads/writes and fails closed when unset. Migration V28 is also applied: `tenant_membership_onboarding_preferences` now derives ownership through its active `tenant_memberships` row for both `USING` and `WITH CHECK`.
- RLS is enabled on all inspected public tables. The tenant policy is currently the only policy on the 39 tenant-id tables inspected.
- Public tables without a `tenant_id` still exist (including identity/bootstrap, customer portal sessions and password resets, platform administration, webhook events and shared plan tables). These require table-specific relationship/ownership policy design before a non-owner runtime role is adopted; onboarding preferences are now covered by V28.
- The live FK audit found these tenant-dependent tables without their own `tenant_id`: `customer_password_resets.customer_account_id -> customer_accounts.id` and `customer_portal_sessions.customer_account_id -> customer_accounts.id`. Their policies must derive scope through the parent relation; V28 separately protects `tenant_membership_onboarding_preferences.membership_id -> tenant_memberships.id`. Platform-admin tables (`platform_admin_sessions`, `platform_admins`, `platform_audit_events`, `platform_settings`) are platform-scoped, not tenant-scoped; global `users`/`tenants`, shared `saas_plans`, and webhook/rate-limit tables need explicit purpose-specific rules rather than a generic tenant predicate.
- Supabase roles `postgres` and `service_role` have `BYPASSRLS=true`; this confirms that successful policy inspection alone does not prove runtime isolation. The deployed API connection identity has not been independently verified here.
- Vercel reports the production deployment for commit 49ab24a29d161d2932e5e9229aa178e0f8fad53e as READY; an HTTP GET to https://kovian-app.vercel.app returned 200 text/html. This validates the deployed frontend response, not authenticated API/OIDC or end-to-end production flows.

## Current implementation

`TenantTransactionExecutor` runs work in a Spring `TransactionTemplate`, resolves the tenant from the validated JWT issuer/subject plus an active membership, then calls `set_config('kovian.tenant_id', ?, true)` so PostgreSQL scopes the value to the current transaction/connection. It rejects incomplete membership records and propagates failures so Spring can roll back.

Unit tests cover context setup ordering, missing/invalid membership failure, incomplete membership rejection, and aspect delegation. The separate disposable PostgreSQL integration suite verifies actual RLS enforcement and pool reuse for the covered tables.
- The first disposable PostgreSQL `clean verify` run exposed a concrete migration deadlock: V25 attempted `ALTER TABLE public.flyway_schema_history ENABLE ROW LEVEL SECURITY` while Flyway held a lock on its own history table. V25 now excludes only that metadata table from the application-table lockdown sweep; a regression assertion was added. The corrected disposable PostgreSQL 16 `clean verify` run passed: 227 Java tests, 0 failures/errors/skips, including V28. The new PostgreSQL RLS test exercised missing context, cross-tenant read/write denial, invalid UUID context and reuse of a size-one Hikari pool. This proves the tested `customers` policy and transaction-local setting behavior, not that every application route is already using the executor.
- The live Supabase database does not currently contain `public.flyway_schema_history`, so the inspected Supabase project does not show a Flyway checksum row to reconcile. Any other database that already applied V25 through Flyway must have its migration history checked before deploying the modified V25 file.

## API transaction integration progress

- Added `TenantScoped` and `TenantTransactionAspect`; the aspect requires a validated `JwtAuthenticationToken`, extracts `tenantSlug` from Spring MVC's matched route variables, and executes the controller body through `TenantTransactionExecutor`. Missing authentication, request context, or tenant route variable is denied.
- Applied the aspect to 17 database-focused controllers: bookings, customer records, manual customer payment ledger, make-up credits, CRM retention, finance journals/documents, membership management, scheduling resources/sessions/availability, services, tenant audit, business profile, onboarding preferences, team directory, and payment settings. Controllers that mix public/webhook or email/network side effects are intentionally excluded until their method-level boundaries are split safely.
- Added unit tests for aspect rejection paths and successful delegation. Frontend contract suite now has 183 passing tests; the full Java/PostgreSQL suite has 227 passing tests with zero failures, errors, or skips, including the new V28 policy test for cross-tenant onboarding-preference reads/writes and pool reuse. The tests validate the executor and policy behavior; they do not prove every excluded portal/webhook route is isolated.
- This is an incremental rollout, not complete isolation. Tables without a `tenant_id` and the identity/membership lookup bootstrap remain unresolved for a future `NOBYPASSRLS` runtime role. Do not rotate the runtime DB credential yet.

## Remaining gates before claiming isolation

1. Expand `@TenantScoped` coverage to the remaining tenant endpoints after splitting mixed webhook, public portal, branding-storage, and invitation/email methods into safe transaction boundaries.
2. Design and test policies for tables that derive tenancy through foreign keys or represent global/platform data.
3. Expand real PostgreSQL tests to cover the remaining dependent tables, portal auth/reset flows, and application-level requests under a non-owner runtime role.
4. Identify and validate the actual API runtime database role. Do not use a superuser, owner role, or `BYPASSRLS` role for application runtime; do not rotate credentials until all bootstrap and dependent-table paths are covered.
5. Continue expanding PostgreSQL RLS integration coverage across dependent tables and application workflows; the previous timeout root cause is fixed and the full suite now passes.
6. Verify OIDC, build/test results, live deployment readiness and essential production flows independently.

Do not treat the presence of V27/V28 or passing unit tests as proof that multi-tenant isolation is complete. Do not enable real Stripe billing or outbound email as part of this rollout.