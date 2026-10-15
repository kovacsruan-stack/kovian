# Kovian API foundation

This is the API foundation for the unified Kovian SaaS. The FitHub source checkout is preserved under `integrations/FitHub` and is being used with the user's confirmed authorization as a migration reference. Its domain behavior is being adapted into the canonical Kovian modules, not mounted as a second application.

## Stack

- Java 21
- Spring Boot 3.4.x
- Spring Web, Spring Data JPA, Bean Validation, Flyway and PostgreSQL

## Current scope

- `GET /api/health` for service health.
- `GET /api/me/workspaces` lists active workspaces and roles for the validated OIDC identity; user IDs, issuer and subject are never accepted from the client.
- PostgreSQL/Flyway schema for tenants, external identity bindings, customers, services, bookings, membership contracts, group sessions, enrollments and tenant-scoped white-label branding.
- `GET|POST /api/tenants/{tenantSlug}/bookings` lists and creates tenant-scoped appointments. Listing supports customer/service search, status and ISO-8601 `from`/`to` filters, plus bounded `limit`/`offset` pagination (maximum 200 rows per request). Creation validates the customer/service, rejects overlapping active appointments for the same customer and supports an optional idempotency key; it does not create payment or ledger entries.
- `PATCH /api/tenants/{tenantSlug}/bookings/{bookingId}/status` applies explicit booking transitions (`PENDING → CONFIRMED → COMPLETED|NO_SHOW`), serializes concurrent changes, treats repeat requests for the current state as idempotent, rejects terminal-state reversals and writes a transactional audit event. Cancellation remains a dedicated endpoint.

- `POST /api/tenants/{tenantSlug}/bookings/{bookingId}/cancel` cancels pending/confirmed appointments and preserves their history.
- `GET /api/tenants/{tenantSlug}/audit-events?limit=50` returns the newest tenant-scoped audit events to `OWNER`/`ADMIN` roles only; limit is 1–100. Booking, customer, service, branding, membership-contract and group-session enrollment/check-in mutations write audit events transactionally; waitlist promotion is audited when the status change succeeds.
- Flyway V5 adds tenant-scoped audit storage with actor membership, action, resource, minimal JSON metadata and timestamp. Never place tokens, secrets or unnecessary personal data in audit metadata.
- `GET|POST|PATCH /api/tenants/{tenantSlug}/customers` provides tenant-scoped CRM listing, lead creation and customer updates (including archival by status). Customer listing supports `q` across name/email/phone, a validated `status` filter and bounded `limit`/`offset` pagination (maximum 200 rows per request).
- `GET|POST|PATCH /api/tenants/{tenantSlug}/services` provides tenant-scoped service catalog listing, creation and updates. Listing supports `q` across service name/description and bounded `limit`/`offset` pagination (maximum 200 rows per request), while preserving role-based visibility of inactive services.
- `GET /api/tenants/{tenantSlug}/team` returns a tenant-scoped directory of active/invited members to `OWNER`/`ADMIN` only. Provisioning, invitation dispatch and role/status changes intentionally remain unavailable until a trusted identity-provisioning workflow is implemented.
- `GET /api/tenants/{tenantSlug}/branding` reads branding for the authenticated tenant and falls back to platform defaults.
- `PUT /api/tenants/{tenantSlug}/branding` updates business name, short name and accent color for `OWNER`/`ADMIN` only. Custom domains and module entitlements require separate verified workflows.
- `GET|POST /api/tenants/{tenantSlug}/memberships` for tenant-scoped contracts.
- `GET|POST /api/tenants/{tenantSlug}/sessions` for group sessions in the canonical Agenda. Listing supports title/service search (`q`), status, ISO-8601 start-time range (`from`/`to`) and bounded pagination (`limit` 1–200, `offset` ≥ 0).
- `GET /api/tenants/{tenantSlug}/sessions/{sessionId}/enrollments` returns the tenant-scoped active roster, customer names, booking/waitlist status and check-in timestamps, excluding cancelled enrollments.
- `POST /api/tenants/{tenantSlug}/sessions/{sessionId}/enrollments` for enrollment or waitlist allocation.
- `DELETE /api/tenants/{tenantSlug}/sessions/{sessionId}/enrollments/{enrollmentId}` cancels a booking/waitlist entry and promotes the oldest waitlisted customer when a booked seat is released.
- `POST /api/tenants/{tenantSlug}/sessions/{sessionId}/enrollments/{enrollmentId}/check-in` for attendance.
- Role-based write controls and tenant ownership checks. Capacity allocation locks the session row to avoid oversubscription.
- Membership contracts never create payment rows or ledger mutations; the unified enterprise Finance domain remains the only source of truth for financial records.
- Docker Compose development environment.



This is a development foundation, not production-ready. Customer and service list/create/update endpoints and the workspace discovery endpoint are implemented but not yet connected to the web UI. When `KOVIAN_OIDC_ISSUER_URI` is absent, every route except health is denied. When configured, the API validates bearer JWTs against that issuer; tenant resolution also requires an active database membership matching the validated issuer and subject. A caller-supplied tenant slug selects a workspace but never grants access. User-to-identity-provider mappings must be provisioned through a controlled administrative workflow before business endpoints can be used. CORS is restricted to explicit origins configured by `KOVIAN_WEB_ALLOWED_ORIGINS` (defaults to local Vite origins); credentials are disabled. The current schema is an initial migration baseline and needs migration review before deployment against existing data.

## Error response contract

Expected API errors use a stable JSON structure with `status`, `code`, `message`, `requestId` and `fieldErrors`. Validation errors include sorted field-level messages. Database constraint failures return a generic conflict response; server errors do not expose exception reasons or SQL details. The web API client preserves safe error codes, request IDs and field errors in `KovianApiError`; callers should show field errors to the user and include the request ID in support diagnostics, never display stack traces.

## Web API client foundation

The web app includes `src/lib/api.ts`, a typed client for workspace discovery, customer/service operations, tenant branding, sessions, enrollment, cancellation and check-in. It requires an access token supplied by a future OIDC integration and never reads tokens from browser storage or falls back to demo records on API errors. Missing credentials are reported as configuration/authentication errors rather than network failures. The UI is not yet wired to this client. Copy `.env.example` to `.env.local` and set `VITE_KOVIAN_API_BASE_URL` to the API URL; this configures only the destination, not authentication.

`KOVIAN_WEB_ALLOWED_ORIGINS` is a comma-separated allowlist for browser origins, for example `https://app.example.com`. Configure exact production origins; do not use `*`.

## Run with Docker

From this directory:

```bash
docker compose up --build
```

Then check `http://localhost:8080/api/health`. PostgreSQL is exposed on port 5433 to avoid colliding with a local database. The default password is for local development only; override `KOVIAN_DATABASE_PASSWORD` for your own environment. Do not use the sample password outside a disposable local setup.

## Run tests locally

Requirements: Java 21. The checked-in Maven wrapper downloads the pinned Maven distribution.

```powershell
.\mvnw.cmd -B clean test
.\mvnw.cmd -B package
```

The PostgreSQL integration tests cover tenant membership isolation, active workspace discovery, tenant-scoped customer/service create/update, tenant branding persistence/isolation, concurrent enrollment capacity and waitlist promotion. They require a **disposable test database**; without the three environment variables below, those integration tests are skipped while unit tests still run.

Example using a temporary PostgreSQL 16 container (do not point this at production or a database with valuable data):

```powershell
docker run --rm --name kovian-it-pg -e POSTGRES_DB=kovian_it -e POSTGRES_USER=kovian_it -e POSTGRES_PASSWORD=integration-only -p 127.0.0.1:5434:5432 -d postgres:16-alpine
$env:KOVIAN_TEST_DATABASE_URL = "jdbc:postgresql://127.0.0.1:5434/kovian_it"
$env:KOVIAN_TEST_DATABASE_USERNAME = "kovian_it"
$env:KOVIAN_TEST_DATABASE_PASSWORD = "integration-only"
.\mvnw.cmd -B clean test
```

After the test run, remove the environment variables and stop the disposable container:

```powershell
Remove-Item Env:KOVIAN_TEST_DATABASE_URL, Env:KOVIAN_TEST_DATABASE_USERNAME, Env:KOVIAN_TEST_DATABASE_PASSWORD -ErrorAction SilentlyContinue
docker rm -f kovian-it-pg
```


## Request correlation and credential safety

Every HTTP response includes `X-Request-Id`. A caller-supplied value is accepted only when it is a canonical UUID; malformed values are replaced with a server-generated UUID. The web client can surface this identifier for support without exposing response bodies, access tokens or personal data. Do not log authorization headers or request bodies.

Database username and password have no application-level defaults. Configure `KOVIAN_DATABASE_USERNAME` and `KOVIAN_DATABASE_PASSWORD` explicitly for local runs and deployments. Docker Compose still provides a development-only fallback password for an isolated local environment; override it and never reuse it in shared or production environments.


Service catalog listing is role-aware: owners, admins and managers can see inactive services so they can reactivate them; other roles only receive active services. Deactivation preserves records referenced by historical bookings and contracts.


## Contratos de membership

O cliente web tipado também expõe listagem, criação e atualização de status dos contratos em `/api/tenants/{tenantSlug}/memberships`. O contrato registra termos comerciais e datas; não dispara cobrança nem grava diretamente no ledger financeiro. Status `CANCELLED` e `EXPIRED` são terminais no servidor, e a API responde conflito quando uma tentativa de alteração viola essa regra.

### Health and readiness probes

- `GET /api/health` is a lightweight public liveness response and does not expose dependency details.
- Spring Boot Actuator exposes `/actuator/health`, `/actuator/health/liveness`, and `/actuator/health/readiness` for deployment probes. The database health contributor participates in readiness when the configured datasource is unavailable.
- Health endpoints are intentionally limited to status by default; do not enable detailed health components on a public deployment without an explicit access policy.



## OIDC token validation

Configure both `KOVIAN_OIDC_ISSUER_URI` and `KOVIAN_OIDC_AUDIENCE` before enabling protected API routes. The issuer validates token signature, issuer, expiry and standard timestamps; the audience validator additionally requires the configured API resource identifier (for example `kovian-api`) in the token `aud` claim. If either value is absent, protected routes remain denied. Configure the identity provider to issue an access token for this API audience; do not use an ID token as an API bearer token.


## Full-stack containers

The Compose stack builds the API and static web application. The web UI is published at `http://localhost:4173`, API at `http://localhost:8080`, and PostgreSQL at `localhost:5433`. Browser OIDC settings are supplied through `VITE_KOVIAN_*` build arguments, so changing them requires rebuilding the web image. Use a real OIDC issuer, register the exact redirect URI, and configure the same issuer plus API audience on the server. Blank identity-provider settings intentionally leave production sign-in unconfigured; they do not enable demo authentication. The web container uses unprivileged Nginx, a health endpoint, explicit security headers, and conservative cache policy.
