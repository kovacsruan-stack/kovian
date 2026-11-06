# Kovian API foundation

This is an independently implemented API foundation for the unified Kovian SaaS. It is not a copy of FitHub. FitHub is being used as a feature/architecture reference while its repository currently has no declared license; source copying is on hold pending authorization.

## Stack

- Java 21
- Spring Boot 3.5.16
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
