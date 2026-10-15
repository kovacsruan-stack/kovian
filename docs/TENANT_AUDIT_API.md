# Tenant audit API

`GET /api/tenants/{tenantSlug}/audit-events` is a read-only, tenant-scoped endpoint for workspace owners and administrators. The requested slug selects the workspace but is not authorization: the API resolves an active membership from the validated JWT and always scopes the SQL query to the resolved tenant ID. Other membership roles receive HTTP 403.

## Query parameters

| Parameter | Default | Bounds / behavior |
|---|---:|---|
| `limit` | `50` | Integer from 1 to 100 |
| `offset` | `0` | Integer from 0 to 10,000 |
| `action` | omitted | Exact action match, 1 to 100 characters when supplied |
| `q` | omitted | Case-insensitive search in action, resource type, resource ID and metadata; maximum 160 characters |
| `from` | omitted | Inclusive ISO-8601 offset date-time |
| `to` | omitted | Exclusive ISO-8601 offset date-time; must be later than `from` if both are supplied |

Events are ordered by `occurred_at DESC, id DESC` for stable page ordering. All user-supplied filter values are bound SQL parameters. Search wildcard characters `%` and `_` are escaped so they are treated literally. The endpoint returns a bounded page rather than silently exporting the entire audit history.

## Examples

- Recent events: `GET /api/tenants/acme/audit-events?limit=100`
- One action: `GET /api/tenants/acme/audit-events?action=BOOKING_CREATED`
- Search: `GET /api/tenants/acme/audit-events?q=customer-uuid&limit=50`
- Time window: `GET /api/tenants/acme/audit-events?from=2026-10-01T00:00:00Z&to=2026-11-01T00:00:00Z`
- Next page: `GET /api/tenants/acme/audit-events?limit=50&offset=50`

The current web console requests up to 100 most recent events and filters that loaded page locally. Its CSV export is explicitly limited to the currently loaded and filtered rows. Full-history export can be added separately with streaming, retention and operational limits rather than an unbounded browser response.
