# Public booking API — KOVIAN

This API powers the public `/book/{tenantSlug}` web route. Public booking is **disabled by default per tenant** and becomes discoverable only after an authorized owner/admin/manager enables it. It uses the same tenant services, opening hours, exceptions, IANA timezone and resource availability as the authenticated scheduling system.

## Enable and configure

Authenticated endpoint:

`PUT /api/tenants/{tenantSlug}/public-booking/settings`

```json
{
  "enabled": true,
  "maxDaysAhead": 90,
  "minimumNoticeMinutes": 60,
  "holdMinutes": 5
}
```

Ranges: `maxDaysAhead` 1–366, `minimumNoticeMinutes` 0–10080, and `holdMinutes` 2–15. Settings updates are tenant-scoped and audited. The migration runs through Flyway V13.

## Public flow

1. `GET /api/public/booking/{tenantSlug}/services` — active services only.
2. `GET /api/public/booking/{tenantSlug}/slots?date=YYYY-MM-DD&serviceId={uuid}` — server-generated available slots in tenant-local time.
3. `POST /api/public/booking/{tenantSlug}/holds` — atomically reserves the requested slot temporarily.
4. `POST /api/public/booking/{tenantSlug}/holds/{holdId}/confirm` — confirms the hold and creates a tenant-scoped customer/booking.

Example hold request:

```json
{
  "serviceId": "SERVICE_UUID",
  "resourceId": null,
  "startsAt": "2026-10-22T10:00:00-03:00",
  "customerName": "Cliente Exemplo",
  "customerEmail": "cliente@example.com",
  "customerPhone": "+5531999999999",
  "idempotencyKey": "client-generated-unique-key"
}
```

The response returns `holdId`, a cryptographically random `confirmationToken`, `expiresAt`, and status. Send the token in the confirmation request body; it is stored only as a SHA-256 hash server-side and must not be logged or persisted in browser storage. Repeating confirmation with the same valid token returns the same booking ID.

## Guardrails and known release gates

- A database-backed per-tenant/client-address hash rate limiter currently allows up to 60 public read requests or 10 write requests per 10-minute window. Excess requests receive HTTP 429.
- Slot holds expire automatically for availability/conflict calculations. New hold requests also mark expired rows as `EXPIRED`; periodic cleanup/retention is still required at scale.
- Active holds are checked by public availability, authenticated availability, booking creation and resource assignment, preventing a public hold from being silently overwritten by internal scheduling.
- Invalid/disabled public tenant slugs return a generic 404. Conflicting slots return 409; expired holds return 410.
- **Production proxy gate:** throttling currently hashes `HttpServletRequest.getRemoteAddr()` and deliberately does not trust arbitrary `X-Forwarded-For`. Configure a trusted ingress strategy that preserves the real client address before exposing public booking; otherwise users behind a shared reverse proxy can share a throttle bucket.
- Email/SMS notifications, browser E2E tests, ingress abuse/load testing and production observability are not implemented yet. Public hold cancellation requires the same bearer token as confirmation; cancellation is idempotent for an already cancelled hold, while confirmed or expired holds cannot be cancelled through this endpoint. This feature is a backend + SPA increment, not a production deployment certification.

## Cancel a temporary hold

POST /api/public/booking/{tenantSlug}/holds/{holdId}/cancel cancels an active hold. Send the same confirmation token in the JSON body. The operation is idempotent for an already cancelled hold; confirmed or expired holds cannot be cancelled through this endpoint. The token is checked in constant-time and never stored in raw form.

## Expiration maintenance

The API runs a scheduled cleanup every 60 seconds by default (initial delay 30 seconds). Expired `HELD` rows are transitioned to `EXPIRED`, and public rate-limit metadata older than one day is removed. The interval can be tuned with `kovian.public-booking.cleanup-interval-ms` and `kovian.public-booking.cleanup-initial-delay-ms`. Hold rows are intentionally retained as operational history; slot queries and conflict checks already treat elapsed holds as inactive even before the cleanup job runs. This process does not replace monitoring, database retention policy, or a production load test.