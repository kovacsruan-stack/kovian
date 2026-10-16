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
- Tenant ownership represented explicitly in the schema
- Docker Compose development environment

## Security status

This is a development foundation, not production-ready. Customer/service/booking write endpoints are intentionally not exposed yet. When `KOVIAN_OIDC_ISSUER_URI` is absent, every route except health is denied. When configured, the API validates bearer JWTs against that issuer; tenant resolution also requires an active database membership matching the validated issuer and subject. A caller-supplied tenant ID/slug never grants access. User-to-identity-provider mappings must be provisioned through a controlled administrative workflow before business endpoints are enabled. The current schema is an initial migration baseline and needs migration review before deployment against existing data.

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
