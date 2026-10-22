# Supabase Auth with the Kovian API

This integration uses Supabase Auth for sign-in and the existing Spring Boot API as the resource server.

## Current integration boundary

This change adds the API-side identity endpoint and documents resource-server configuration; it does **not** yet replace the current browser login. The existing frontend uses `oidc-client-ts` and expects an OIDC authorization-code flow. Do not treat Supabase Auth as wired end-to-end until the frontend login/session lifecycle is migrated and verified against this project's Supabase configuration.

No production variables, Supabase Auth settings, tenant memberships, or live deployments are changed by this code change. Keep the API fail-closed until all of the required follow-up steps below are complete.

## API environment

Set these on the API host (Railway or another backend host), not in the browser:

- `KOVIAN_OIDC_ISSUER_URI=https://<project-ref>.supabase.co/auth/v1`
- `KOVIAN_API_AUDIENCE=authenticated`
- `KOVIAN_CORS_ALLOWED_ORIGINS=https://<frontend-domain>`
- `KOVIAN_DATABASE_URL`
- `KOVIAN_DATABASE_USERNAME`
- `KOVIAN_DATABASE_PASSWORD`

Verify the issuer URL and JWT audience against the Supabase project's Authentication/JWT settings before enabling production traffic. Spring Security validates the issuer, token timestamps, signature, and audience.

## Identity endpoint

After obtaining a Supabase access token, call:

```http
GET /api/auth/me
Authorization: Bearer <supabase-access-token>
```

The response is a minimal verified identity snapshot. It is not a workspace authorization grant. Tokens without a non-empty `sub` are rejected with `401 Unauthorized`; `tokenRole` is the provider's token claim, not a Kovian workspace role.

## Required follow-up before real customer use

1. Configure Supabase Auth providers, site URL, and allowed redirect URLs.
2. Configure the API environment and deploy the API.
3. Configure frontend environment values for the Supabase project URL and publishable key, plus the HTTPS API URL.
4. Test login, logout, refresh, and password recovery.
5. Provision and verify the user's Kovian user/tenant membership using the controlled admin workflow.
6. Run PostgreSQL integration and browser end-to-end tests.

Never put the Supabase service-role key, database password, or other backend secrets in frontend variables. Never grant tenant access solely from an email claim or a tenant slug supplied by the browser. If membership provisioning is absent, the API must deny tenant-scoped access.
