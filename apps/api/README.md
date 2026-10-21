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
- Docker Compose development environment

## Security status

This is a development foundation, not production-ready. Customer and service endpoints exist, but booking, team, finance, branding, onboarding and other business endpoints are not yet implemented. When `KOVIAN_SECURITY_ISSUER_URI` is absent, every route except health is denied. When configured, the API validates bearer JWT signature, issuer, time claims and the configured audience (`KOVIAN_SECURITY_AUDIENCE`, default `kovian-api`). Each customer/service request also requires an active database membership matching the validated issuer, subject and requested tenant. A caller-supplied tenant slug never grants access. User-to-identity-provider mappings must be provisioned through a controlled administrative workflow. The current schema is an initial migration baseline and needs migration review before deployment against existing data. PostgreSQL integration tests, real OIDC tests and browser end-to-end tests are still required.

## Supabase Auth integration

The API can validate Supabase-issued access tokens as an OAuth2 resource server when configured with the project's issuer and the Supabase access-token audience. This does not replace tenant membership provisioning: a valid Supabase user must still have an active Kovian tenant membership before accessing tenant-scoped resources.

Configure the API environment (never put server secrets in Vite/Vercel frontend variables):

- `KOVIAN_SECURITY_ISSUER_URI=https://<project-ref>.supabase.co/auth/v1`
- `KOVIAN_SECURITY_AUDIENCE=authenticated`
- `KOVIAN_SECURITY_CORS_ALLOWED_ORIGINS=https://<your-kovian-frontend-domain>`
- `KOVIAN_DATABASE_URL`, `KOVIAN_DATABASE_USERNAME`, and `KOVIAN_DATABASE_PASSWORD` for the API's PostgreSQL database.

Confirm the exact issuer and audience against the Supabase project's JWT configuration before deploying. Do not use a service-role key in the browser. The public `/api/auth/me` endpoint returns only a minimal identity snapshot from a JWT already validated by Spring Security; it does not grant workspace access.

Supabase Auth users and Kovian's application users/memberships are separate records. Provision the account-to-tenant mapping through a controlled administrative workflow before expecting business endpoints to work. Do not automatically grant tenant access based only on an email address or a caller-supplied tenant slug.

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
