# Kovian API foundation

This is an independently implemented API foundation for the unified Kovian SaaS. It is not a copy of FitHub. FitHub is being used as a feature/architecture reference while its repository currently has no declared license; source copying is on hold pending authorization.

## Stack

- Java 21
- Spring Boot 3.4.x
- Spring Web, Spring Data JPA, Bean Validation, Flyway and PostgreSQL

## Current scope

- Service health endpoint at `GET /api/health`
- PostgreSQL/Flyway wiring
- Initial schema for tenants, users, tenant memberships, customers, services and bookings
- Tenant-scoped customer list/create/update endpoints with role-based write restrictions
- Tenant-scoped service list/create/update endpoints with inactive-service visibility restricted to managers and above
- Tenant ownership represented explicitly in SQL queries and composite foreign keys
- KOVIAN platform subscription billing endpoints backed by Stripe Checkout in test mode, with signed webhook verification and event idempotency
- Docker Compose development environment

## Security status

This is a development foundation, not production-ready. Customer and service endpoints exist, but booking, team, finance, branding, onboarding and other business endpoints are not yet implemented. When `KOVIAN_OIDC_ISSUER_URI` is absent, every route except health is denied. When configured, the API validates bearer JWT signature, issuer, time claims and the configured audience (`KOVIAN_API_AUDIENCE`, default `kovian-api`). Each customer/service request also requires an active database membership matching the validated issuer, subject and requested tenant. A caller-supplied tenant slug never grants access. User-to-identity-provider mappings must be provisioned through a controlled administrative workflow. The current schema is an initial migration baseline and needs migration review before deployment against existing data. PostgreSQL integration tests, real OIDC tests and browser end-to-end tests are still required.

## Run with Docker

From this directory:

```bash
docker compose up --build
```

Then check `http://localhost:8080/api/health`. PostgreSQL is exposed on port 5433 to avoid colliding with a local database. The default password is for local development only; override `KOVIAN_DATABASE_PASSWORD` for your own environment. Do not use the sample password outside a disposable local setup.

## Run tests locally

Requirements: Java 21 and Maven.

```bash
mvn test
mvn package
```

## KOVIAN subscription billing (sandbox only)

The platform billing API is intentionally separate from the tenant's business finance.

- `GET /api/tenants/{tenantSlug}/saas-billing/plans` lists the published Starter, Pro and Business monthly plans.
- `GET /api/tenants/{tenantSlug}/saas-billing/subscription` returns the tenant's persisted subscription state (OWNER/ADMIN only).
- `POST /api/tenants/{tenantSlug}/saas-billing/checkout` accepts `{ "planCode": "STARTER|PRO|BUSINESS", "idempotencyKey": "..." }` and returns a hosted Checkout URL. The server resolves the configured Stripe Price ID; clients cannot submit arbitrary price IDs.
- `POST /api/billing/stripe/webhook` verifies the `Stripe-Signature` and handles checkout completion, subscription lifecycle and invoice paid/failed events. Event IDs are deduplicated in PostgreSQL, and the raw payload is not persisted.
- Checkout requires an OWNER or ADMIN membership, a valid configured app URL, a configured Price ID, and a Stripe test secret key (`sk_test_` or `rk_test_`). The endpoint deliberately rejects live keys.

Configure `KOVIAN_STRIPE_SECRET_KEY`, `KOVIAN_STRIPE_WEBHOOK_SECRET`, `KOVIAN_PUBLIC_APP_URL`, and the three monthly Price IDs in the environment. Never commit credentials. For local webhook testing, use the Stripe CLI to forward test events to `/api/billing/stripe/webhook` and supply the generated signing secret. The Stripe account itself must have matching test-mode products/prices and a webhook endpoint configured.

This is a backend integration foundation, not a production billing launch: the current UI does not yet start checkout, entitlement enforcement is not yet connected to subscription status, customer self-service portal and cancellation are not implemented, and a real Stripe sandbox end-to-end test has not been run. Do not use live keys or accept real payments with this branch.
