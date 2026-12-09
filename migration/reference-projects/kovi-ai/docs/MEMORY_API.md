# KOVI AI Memory API

## `POST /v1/memory`

Creates a memory owned by the authenticated user in the requested workspace. Requires the `memory:write` scope for API-key callers.

Supported types: `short_term`, `long_term`, `preference`, `fact`, `task`.

The request may include `source`, `confidence`, `importance`, `expiresAt`, `metadata`, `embedding` and `consentRequired`.

When `consentRequired=true`, consent is **never** granted implicitly.

## `POST /v1/memory/<memoryId>/consent`

Grants consent for a consent-required memory owned by the authenticated user. Requires `memory:write`.

## `GET /v1/memory?workspaceId=<uuid>&limit=<n>`

Returns active, non-expired memory records visible to the authenticated user in the workspace. API-key callers need the `memory:read` scope.

Consent-required records are hidden until explicit consent is granted.

## `PATCH /v1/memory/<memoryId>`

Body includes `workspaceId`, the current `version`, and one or more editable fields (`key`, `content`, `importance`, `expiresAt`, `metadata`). Requires `memory:write`.

Updates use optimistic version matching so stale clients cannot silently overwrite newer memory corrections.

## `DELETE /v1/memory/<memoryId>`

Body: `{"workspaceId":"<uuid>"}`.

Soft-deletes one memory owned by the authenticated user. Requires `memory:write`.

## `DELETE /v1/memory`

Body: `{"workspaceId":"<uuid>"}`.

Soft-deletes all user-owned memory in that workspace through the governed database function. The operation is scoped to the authenticated user and workspace.

Memory records carry source, confidence, consent metadata and a monotonic version. Automatic extraction remains best-effort and must never bypass the memory governance boundary.


## Privacy governance

Every memory write passes a deterministic privacy boundary before persistence. Credential-like data, medical/health details, political preference, sexual information and financial-account identifiers are rejected. Short-term memories receive bounded retention automatically; low-importance durable/task memories may require explicit consent. Model-generated extraction cannot bypass this boundary.
