# Kovian Web

## Local demo

With OIDC environment variables unset, `npm run dev` opens the explicitly labeled local demo. Demo data is stored in this browser only and is not sent to the API.

## Authenticated workspace mode

1. Copy `.env.example` to `.env.local` and configure the real OIDC issuer, public SPA client ID, API base URL, and redirect URIs.
2. Register a **public browser client** at the identity provider. Enable Authorization Code flow with PKCE (S256), require exact redirect URI matching, and do not issue or embed a client secret.
3. Register `http://localhost:5173/auth/callback` (or your chosen configured URI) as a redirect URI and `http://localhost:5173` as a post-logout redirect URI. Production must use HTTPS.
4. Configure the API issuer (`KOVIAN_OIDC_ISSUER_URI`) to the same issuer, set `KOVIAN_OIDC_AUDIENCE` to the API resource identifier (for example `kovian-api`), and allow the exact web origin in `KOVIAN_WEB_ALLOWED_ORIGINS`. The access token must contain that value in its `aud` claim.
5. Ensure the identity has an active membership in at least one tenant. The web app never creates memberships or accepts a client-supplied user identity.
6. Run `npm ci && npm run build`.

The authenticated workspace uses `oidc-client-ts` Authorization Code + PKCE and keeps its OIDC user in `sessionStorage`. The app calls `/api/me/workspaces`, then reads real tenant-scoped customers, services, bookings and branding using the access token. If configuration is partially present but invalid, it fails closed instead of showing demo data. If live API modules fail, they remain empty and display a warning; no demo fallback is used.

The live dashboard reads and manages customers, services, bookings, sessions/enrollments, membership contracts, branding, and (for owners/admins) the read-only team directory and audit trail. Customer, service, booking and session lists use tenant-scoped server-side search; session listing also supports status/date filters and bounded pagination through the typed API client. Finance ledger/payment execution, team invitations/permission changes, and KOVI AI tool actions are not exposed because their trusted integration and approval boundaries remain pending. Contract records do not execute charges. No browser client secret, fake token, or automatic tenant provisioning is supported.


## Containerized web deployment

The web image builds the Vite app in a Node stage and serves it through unprivileged Nginx on container port 8080. It exposes `/healthz`, applies response security headers, disables caching for the HTML entry point, and uses immutable caching for fingerprinted assets. The Compose stack publishes the UI at `http://localhost:4173`.

Vite public configuration is compiled into the bundle at image-build time. Set `VITE_KOVIAN_API_BASE_URL`, `VITE_KOVIAN_OIDC_AUTHORITY`, `VITE_KOVIAN_OIDC_CLIENT_ID`, `VITE_KOVIAN_OIDC_REDIRECT_URI`, and `VITE_KOVIAN_OIDC_POST_LOGOUT_REDIRECT_URI` before building. Register the exact redirect URI with a real identity provider, and configure the API with the matching issuer and API audience. Never place private credentials in the browser build. Missing OIDC settings intentionally leave sign-in unconfigured; they do not enable demo authentication.
