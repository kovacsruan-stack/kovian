# KOVI governed tool runs and approvals

## Scope

Migration V14 introduces a tenant-scoped operation ledger. Migration V16 adds database-level checks for independent approval, nonblank idempotency keys and SHA-256 request fingerprints. The first registered mutation is `customer.create`; it creates a CRM customer only after a second active workspace member with `OWNER` or `ADMIN` role approves it. This is a controlled API capability, not yet a general-purpose agent runtime or external integration executor.

## Endpoints

- `GET /api/tenants/{tenantSlug}/kovi/tools`: returns the allow-listed tools visible to an active workspace member.
- `POST /api/tenants/{tenantSlug}/kovi/tools/customer.create/runs`: submits a request for approval. JSON body contains `idempotencyKey` and `arguments` (`fullName`, optional `email`, `phone`, `notes`). Roles allowed to request: `OWNER`, `ADMIN`, `MANAGER`, `STAFF`.
- `GET /api/tenants/{tenantSlug}/kovi/tool-runs`: returns up to 100 recent runs. Owners/admins can see the workspace queue; other roles see only runs they requested.
- `POST /api/tenants/{tenantSlug}/kovi/tool-runs/{runId}/approve`: owners/admins approve and execute the operation in one transaction.
- `POST /api/tenants/{tenantSlug}/kovi/tool-runs/{runId}/reject`: owners/admins reject a pending operation.

## Invariants

- The authenticated issuer/subject and active membership are resolved by `TenantAccessService`; a slug alone never authorizes access.
- `customer.create` is never executed on submission. It remains `PENDING_APPROVAL` until a different membership approves it.
- The requester cannot approve or reject their own run. An approval transaction inserts the customer, writes audit events, and marks the run `SUCCEEDED` atomically.
- Idempotency keys are unique per tenant, but replay disclosure is restricted to the original requester membership. A different member receives `409 Conflict` even if they submit the same key and payload. For the original requester, a replay with the same normalized request returns the existing run; a different payload returns `409 Conflict`.
- Pending run reads use `FOR UPDATE`. Repeated approval of an already successful run returns its stored outcome without creating a second customer.
- Approval/rejection, request submission and customer creation write tenant audit events. Non-admin run listing does not expose other members' request payloads.
- Request creation is capped at 20 requests per requester per hour and 100 pending runs per workspace. The pending-queue check is server-side; operational alerting for sustained saturation remains a release task.
- The registry is allow-listed; callers cannot submit arbitrary SQL, URLs, tool names or integration targets. No payment, bank, webhook or n8n action is executed.

## Review UX and verification

The authenticated queue expands pending arguments for review. Approval and rejection each require a separate review selection and a second explicit confirmation; approving clearly states that it will create a CRM customer and write audit events. The browser state only renders queue data for the currently selected tenant. The PostgreSQL integration suite verifies that requesters only see their own runs, owners can see the tenant queue, another tenant sees no runs, and attempting to approve a foreign run returns 404.

## Data handling and release gates

Arguments are persisted in the tenant-scoped operation ledger to support review and replay detection. This includes customer contact data when provided. Production rollout must define retention/deletion, backup access, encryption-at-rest guarantees and operational access policy for this table. Do not place credentials, payment data or secrets in arguments. Before expanding the registry, add per-tool JSON schemas, risk policy, explicit approval UX, rate limits, retention policy and PostgreSQL concurrency tests for duplicate keys and concurrent approvals. Browser E2E and deployment gates remain required.
