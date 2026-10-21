# KOVIAN SaaS — Production readiness and release gates

**Status:** blocked from real-user launch until identity, API hosting and runtime isolation are verified.  
**Last checked:** 2026-10-21. This document records release gates; it does not claim that a provider has been configured or that a live end-to-end test has passed.

## Current deployment boundary

- Frontend project: Vercel `kovian-app`, production alias `https://kovian-app.vercel.app`.
- The frontend fix that prevents business sign-in from fabricating a local identity or silently redirecting to `/demo` is deployed.
- Supabase project `rpvxcwhrqezietdmwvqa` exists and is healthy. That alone does **not** prove that a production OIDC client/provider is configured.
- The previously inspected Railway service `kovian-finance-api` is connected to the separate `kovian-finance` repository, and its last observed deployment failed at image build. Do not treat it as the API for this repository without a deliberate integration and runtime check.
- The API in this repository is `apps/api` (Spring Boot). It fails closed for protected routes when `KOVIAN_OIDC_ISSUER_URI` is unset. The Render Blueprint is a deployment template, not proof that the service has been deployed.
- The previously inspected Vercel environment list was empty. Re-check it before launch; this document does not change provider settings.

## Read-only live verification — 2026-10-21

The connected provider checks now confirm the following current blockers:

- Vercel project `kovian-app` has **zero configured environment variables**. The frontend's required API base URL, OIDC authority and client ID therefore are not configured.
- Supabase project `rpvxcwhrqezietdmwvqa` reports `ACTIVE_HEALTHY`, but the key account tables are empty: `auth.users=0`, `public.users=0`, `public.tenants=0`, `public.tenant_memberships=0`, `public.workspace_provisioning_requests=0` and `public.platform_admins=0`. No owner/workspace account exists yet.
- A read-only catalog check found RLS enabled on all **54/54** public tables, **0/54** with `FORCE ROW LEVEL SECURITY`, and **14** RLS-enabled tables with no policy. Tables with no policy deny rows to database roles that are subject to RLS; review the complete list before choosing a least-privilege runtime role, especially `tenants` and `users`.
- The four latest Actions workflows for commit `efab10222000c678042982d435d7bf84406e1d0f` report failure. The GitHub connector could not retrieve their job logs (the log artifacts returned 404), so test causes and test success remain unverified.
- No user, tenant, membership, policy, role, database password, Vercel variable or production secret was created or changed during this read-only verification.

These observations supersede the earlier "re-check before launch" environment note above. Do not create rows directly in `auth.users` or grant owner access by email alone. First configure a real identity provider, deploy the API from this repository with secure database credentials and verified RLS access, then create the owner through the authenticated server-side provisioning flow.


## Gate 1 — Choose and configure the identity provider

Select a real OIDC provider (hosted Keycloak, Auth0, Clerk-compatible OIDC, or another provider that supports authorization code + PKCE). Do not use the disposable local Keycloak realm for production.

Record these values from the provider:
- Issuer URL (must exactly match the JWT `iss` claim).
- Public SPA client ID.
- API audience value; the API defaults to `kovian-api`.
- Exact callback URL and post-logout callback URL.

Register the production frontend origin and callback URI in the identity provider. Use HTTPS. Do not enable implicit flow or password/direct-access grants for the SPA. Configure MFA for privileged accounts where supported.

### Frontend environment (Vercel)

Set these variables for **Production** and redeploy after changing them:

| Variable | Value |
| --- | --- |
| `VITE_KOVIAN_API_BASE_URL` | The verified HTTPS base URL of the API; do not point it at the unrelated finance service. |
| `VITE_KOVIAN_OIDC_AUTHORITY` | The chosen provider's issuer/authority URL. |
| `VITE_KOVIAN_OIDC_CLIENT_ID` | The public SPA client ID. |
| `VITE_KOVIAN_OIDC_REDIRECT_URI` | Exact registered callback URL on `https://kovian-app.vercel.app`. |
| `VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI` | Exact registered post-logout URL on the same frontend. |

These are public frontend configuration values, not secrets. Never put client secrets, database credentials, signing keys, or service-role keys in any `VITE_*` variable.

## Gate 2 — Deploy the correct API

Before deploying, run `node scripts/check-production-env.mjs` in a controlled shell with the intended production environment variables injected by the secret manager. A passing preflight validates only configuration shape; it does not connect to services or replace the tenant-isolation and OIDC smoke tests below. The script deliberately rejects enabled email, Gemini, API docs, or live Stripe billing for the initial release gate.

Use the API from this repository (`apps/api/Dockerfile`) and a managed PostgreSQL database. The repository's Render Blueprint is one possible deployment path. Configure:

| Variable | Requirement |
| --- | --- |
| `KOVIAN_DATABASE_URL` | Managed PostgreSQL JDBC URL with TLS and the correct database. |
| `KOVIAN_DATABASE_USERNAME` / `KOVIAN_DATABASE_PASSWORD` | Least-privilege runtime role; never use a database owner or role with `BYPASSRLS` for tenant requests. |
| `KOVIAN_FLYWAY_DATABASE_USERNAME` / `KOVIAN_FLYWAY_DATABASE_PASSWORD` | Dedicated migration credentials, distinct from the runtime role; required by the production preflight. Keep them in the host secret manager. |
| `KOVIAN_OIDC_ISSUER_URI` | Exact production issuer from Gate 1. |
| `KOVIAN_API_AUDIENCE` | Must match the audience claim in API access tokens; default `kovian-api`. |
| `KOVIAN_CORS_ALLOWED_ORIGINS` | Exact comma-separated frontend origins, including `https://kovian-app.vercel.app` only if it is used. No wildcard, path or trailing slash. |
| `KOVIAN_API_DOCS_ENABLED` | Keep `false` in production unless docs are explicitly approved and access-controlled. |
| `KOVIAN_STRIPE_LIVE_BILLING_ENABLED` | Keep `false` until test-mode checkout and webhook verification pass and live billing is approved. |
| `KOVIAN_EMAIL_ENABLED` | Keep `false` until verified sender/domain and delivery tests are complete. |
| `KOVIAN_GEMINI_ENABLED` | Keep `false` until model availability, privacy, spend limits and approval flow are reviewed. |

### Database role split

The Render Blueprint intentionally leaves the runtime JDBC URL and runtime credentials as manual settings. Set KOVIAN_DATABASE_URL to a JDBC URL using the database's private host, with ?sslmode=require, and without username/password embedded in the URL. Set KOVIAN_DATABASE_USERNAME and KOVIAN_DATABASE_PASSWORD to a separately provisioned runtime role. The Blueprint maps database owner credentials only to Flyway's migration settings.

Before starting the API, create a runtime role through the managed database's administrative connection and grant only the privileges needed by the application. At minimum, validate schema usage, table DML, sequence usage, and default privileges for future migrations. The role must not own the tables and must not have SUPERUSER, BYPASSRLS, CREATEDB, or CREATEROLE. Apply and test the grants in a disposable environment first; do not blindly copy an unreviewed grant script into production. Verify that every table with tenant data has a fail-closed RLS policy and that the API's actual role is subject to it.

If a runtime role has not been created and its grants have not been verified, the Render template is not ready to deploy. Flyway migrations use the separate migration credentials; local development falls back to datasource credentials when the optional migration variables are blank.

The API must expose:
- `GET /api/health` — liveness only; a successful response does not prove database readiness.
- `GET /api/health/ready` — readiness, including a database query.
- Protected business endpoints must reject missing, expired, wrong-issuer and wrong-audience tokens.

Do not put real secrets in this repository, chat, build arguments, frontend variables or logs. Store them only in the hosting provider's secret/environment manager. No deployment or external service configuration is performed by this checklist.

## Gate 3 — Verify tenant isolation and account ownership

Before creating the real owner workspace:
1. Use two disposable OIDC identities assigned to separate tenants.
2. Verify tenant A cannot read, mutate, export or delete tenant B's records by changing IDs, slugs, query parameters or request bodies.
3. Confirm the API database role is neither a table owner nor `BYPASSRLS`; test RLS using the **same role the live API uses**, not `postgres` or `service_role`.
4. Verify unauthenticated requests fail closed and cross-tenant requests return a generic denial without leaking record existence.
5. Verify audit events record privileged mutations without logging tokens, passwords, reset links or payment secrets.
6. Verify workspace provisioning is server-side, authenticated, idempotent and bound to the verified issuer/subject. Never trust an email or tenant ID supplied only by the browser.

## Gate 4 — Provision the primary owner account

The business owner and platform administrator are distinct identities:
- Business/workspace owner: `ruannpersonal@gmail.com` — grant `OWNER` only through the verified identity and server-side workspace provisioning flow.
- Platform administrator: `kovacsruan@gmail.com` — separate privileged account with its own authorization path.

Do not create either identity by writing browser storage or by treating the email prefix as proof of identity. Do not grant owner membership just because someone typed the email. Confirm the owner can sign in, create/open the intended workspace, persist data across a fresh browser session, and cannot access another tenant.

## Gate 5 — Release smoke tests

Run after each production deployment and record timestamp, commit SHA, environment, and sanitized results:

- [ ] Frontend loads over HTTPS; refresh/deep links do not return a 404.
- [ ] API `/api/health` and `/api/health/ready` return expected responses.
- [ ] OIDC discovery is reachable from the browser and issuer matches the API configuration.
- [ ] Sign-in and sign-out complete; no token is placed in local storage by custom code.
- [ ] Correct audience token succeeds; absent, expired, wrong-issuer and wrong-audience tokens fail.
- [ ] Owner workspace is persisted in PostgreSQL and survives reload/new session.
- [ ] Two-tenant isolation tests pass against the deployed runtime role.
- [ ] CORS preflight succeeds only for approved frontend origins.
- [ ] Rate limits and generic error responses behave correctly.
- [ ] Database backup restore has been demonstrated in a disposable database.
- [ ] Stripe remains in test mode; webhook signature, replay/idempotency and failure paths are tested.
- [ ] Email and Gemini remain disabled until their separate release gates are signed off.
- [ ] Logs and error reports contain no credentials, JWTs, personal data beyond operational need, or payment secrets.

## Release decision

**Do not call KOVIAN ready for real-user testing until Gates 1–5 have evidence.** A successful frontend build, a healthy Supabase project, or a READY Vercel deployment is not evidence that the production API, OIDC sign-in, database isolation, billing or account provisioning works end to end.
