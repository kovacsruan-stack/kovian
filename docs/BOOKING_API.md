# Booking API contract

The booking endpoints are tenant-scoped and require a valid bearer token plus an active membership in the requested workspace. All database reads and writes must remain constrained by the resolved tenant ID; the slug is only a lookup key, never an authorization substitute.

## Endpoints

- `GET /api/tenants/{tenantSlug}/bookings`: list bookings. Optional query parameters: `from`, `to` (ISO-8601 instants), `status`, `customerId`, `limit` (1–100, default 100), and `offset` (0–10000).
- `POST /api/tenants/{tenantSlug}/bookings`: create a booking using `customerId`, `serviceId`, future `startsAt`, a client-generated `idempotencyKey`, and optional `notes`. The service duration determines `endsAt`. Customer and service must be active in the same tenant.
- `PATCH /api/tenants/{tenantSlug}/bookings/{bookingId}/status`: transition to `CONFIRMED`, `COMPLETED`, `CANCELLED`, or `NO_SHOW`, subject to the lifecycle rules enforced by the API.
- `GET /api/tenants/{tenantSlug}/bookings/monthly-summary?from=...&to=...`: aggregate counts per customer for a positive date range of at most exactly 32×24 hours. Send instants representing the desired month in the tenant's configured timezone; the API currently does not infer a tenant timezone.

## Current behavior and boundaries

- Only OWNER, ADMIN, MANAGER, and STAFF can create or change booking status. VIEWER can read.
- A per-tenant database row lock serializes booking creation while the overlap check runs. This favors correctness over maximum concurrent throughput; consider a dedicated resource/calendar model and database-level exclusion constraint before high-volume scheduling.
- The current conflict check is workspace-wide, not per professional/resource. It prevents overlapping active bookings even when separate staff members could serve customers simultaneously. Do not present it as resource-aware scheduling.
- Repeated create requests with the same tenant-scoped idempotency key return the original booking only when the core request fields match; reusing the key for a different payload returns HTTP 409.
- Status transitions are intentionally one-way: PENDING → CONFIRMED/CANCELLED and CONFIRMED → COMPLETED/CANCELLED/NO_SHOW. There is no reactivation endpoint.
- This API does not yet implement recurring appointments, staff/resource assignment, cancellation windows, plan entitlements, contracts, invoice/payment linkage, customer self-service, or booking notifications. Make-up credits are available through the separate ledger and initial operator UI described below.
- API/UI end-to-end behavior, Java compilation, database integration and concurrency tests must pass in CI before this contract is treated as production-ready. Do not enable real billing or deploy based on source-contract tests alone.


## Stripe checkout idempotency

- `POST /api/tenants/{tenantSlug}/billing/checkout` now requires a caller-generated `idempotencyKey` (16–255 characters from letters, digits, underscore or hyphen in the typed web helper).
- The API forwards this key as Stripe's `Idempotency-Key` header when creating the Checkout Session, allowing retries of the same request to reuse the provider result rather than create duplicate sessions.
- Use a fresh key for a distinct checkout attempt and reuse the same key only when retrying that same attempt. This does not replace webhook reconciliation or database-level subscription state validation.
- Live billing remains disabled by default and must not be enabled before integration tests and production review.


## Make-up credit ledger (initial staff workflow)

The API now stores replacement-session credits as an append-only, tenant-scoped service-entitlement ledger. These entries are not currency and do not affect tenant finance, invoices, cash balances or KOVIAN subscription billing.

- \`GET /api/tenants/{tenantSlug}/customers/{customerId}/makeup-credits?limit=100&offset=0\`: returns the derived balance and paginated event history. Any active tenant member may read it.
- \`POST /api/tenants/{tenantSlug}/customers/{customerId}/makeup-credits/grants\`: OWNER, ADMIN, MANAGER or STAFF grants 1–1000 credits with a required reason and an idempotency key (16–160 allowed characters).
- \`POST /api/tenants/{tenantSlug}/customers/{customerId}/makeup-credits/redemptions\`: OWNER, ADMIN, MANAGER or STAFF reserves one credit against a CONFIRMED appointment belonging to that same customer. A booking can consume at most one credit.
- `POST /api/tenants/{tenantSlug}/customers/{customerId}/makeup-credits/restores`: OWNER, ADMIN, MANAGER or STAFF restores one prior redemption after the matching appointment is CANCELLED; a reason and idempotency key are required. Only one restoration is allowed per booking.

Grants, redemptions and restorations serialize on the tenant-scoped customer row. The server derives balance from signed ledger entries, rejects insufficient balance, stores the actor membership, and rejects an idempotency key reused with a different payload. A unique partial index prevents a booking from consuming multiple credits. A staff member may append one RESTORE event, with a reason, only after the reserved appointment becomes CANCELLED; the database rejects restorations without a matching redemption or duplicate restorations. Booking consumption is limited to a future confirmed appointment.

The cancellation policy is intentionally not inferred: cancelling a booking does not automatically grant or restore a credit. Staff must decide whether cancellation qualifies and provide a reason for each manual grant or restore. The RESTORE action is manual and does not decide whether the cancellation qualifies under business policy. Credit expiry, policy automation, and contract/package entitlements remain future work. The workspace has an authenticated operator UI for balance/history, grants, reservation against future confirmed bookings, and manual restoration after cancellation. A separate customer portal now supports OIDC identity linking, appointment and credit-history reads, and staff revocation; self-service cancellation/rescheduling, automated invitation email delivery, and full production validation remain outstanding. Verify the Flyway migration and API tests in GitHub Actions before treating the endpoint as production-ready.


## Request precision and retry contract

- Booking idempotency keys must contain 16–160 ASCII letters, digits, underscores, or hyphens. The API rejects malformed keys at request validation rather than accepting arbitrary client strings.
- Booking start timestamps are normalized to PostgreSQL's microsecond precision before conflict checks and persistence. This makes a retry with the same timestamp/key stable even if the client serialized additional nanosecond precision.
- The API returns the original booking only when the normalized start, customer, service, and cleaned notes match the original request. Reusing a key for different request data returns HTTP 409.

## Customer portal identity and throttling

- `POST /api/tenants/{tenantSlug}/customers/{customerId}/portal-invitations` creates a 72-hour one-time invitation for an active customer with an email address. Staff roles OWNER, ADMIN, MANAGER and STAFF can issue it. The current flow returns a one-time token so the operator can copy and send the link through an authorized channel; automated email delivery is not configured.
- `POST /api/portal/link` requires an authenticated OIDC identity with a verified email claim matching both the invitation snapshot and the current customer email. Tokens are stored as SHA-256 digests, expire, can be consumed once, and are revoked when a portal identity is revoked.
- `GET /api/portal/{tenantSlug}/me`, `/bookings` and `/makeup-credits` derive the customer identity from the issuer + subject link; clients cannot choose an arbitrary customer ID.
- Durable PostgreSQL fixed-window limits currently allow up to 20 invitations per staff identity/workspace per hour, 3 invitations per customer per hour, and 10 link attempts per OIDC subject per 15 minutes. Buckets store hashed keys. Requests over the limit return HTTP 429.
- Flyway V9 enforces one outstanding invitation per customer; V10 indexes recent customer booking history; V11 stores rate-limit counters. Run the complete Node/JUnit suites, TypeScript and Java builds, Flyway against disposable PostgreSQL, concurrency tests and browser E2E before production rollout.
