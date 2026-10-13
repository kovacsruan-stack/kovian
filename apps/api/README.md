# Kovian API foundation

This is an independently implemented API foundation for the unified Kovian SaaS. It is not a copy of FitHub. FitHub is being used as a feature/architecture reference while its repository currently has no declared license; source copying is on hold pending authorization.

## Stack

- Java 21
- Spring Boot 3.4.x
- Spring Web, Spring Data JPA, Bean Validation, Flyway and PostgreSQL
- H2 for fast repository tests

## Current scope

- Service health endpoint at `GET /api/health`
- PostgreSQL/Flyway wiring
- Initial schema for tenants, users, tenant memberships, customers, services and bookings
- Tenant ownership represented explicitly in the schema

## Security status

This is a development foundation, not production-ready. Customer/service/booking write endpoints are intentionally not exposed until authenticated identity, verified tenant membership and authorization are implemented. A caller-supplied tenant ID must never grant access. The current schema is an initial migration baseline and needs migration review before deployment against existing data.

## Run

Requirements: Java 21 and Docker with Compose.

```bash
docker compose -f ../../docker-compose.yml up -d postgres
./mvnw spring-boot:run
```

The repository root may not yet provide a matching Compose service; check the root development docs before running. To build/test the API from this directory:

```bash
mvn test
mvn package
```
