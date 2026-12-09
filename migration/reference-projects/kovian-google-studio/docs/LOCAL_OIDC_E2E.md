# Local OIDC and authenticated E2E preparation

This setup is for local development only. It uses a disposable PostgreSQL database and Keycloak as an OIDC provider; it does not require a hosted identity provider or external account.

## Start the local identity provider

From the repository root in PowerShell:

```powershell
docker compose -p kovian-oidc-e2e -f docker-compose.oidc-e2e.yml config --quiet
docker compose -p kovian-oidc-e2e -f docker-compose.oidc-e2e.yml up -d --wait
docker compose -p kovian-oidc-e2e -f docker-compose.oidc-e2e.yml ps
docker compose -p kovian-oidc-e2e -f docker-compose.oidc-e2e.yml logs --tail 100 keycloak
```

Keycloak is exposed only on `127.0.0.1:8081`; its realm is `kovian-e2e`. PostgreSQL uses a container-local `tmpfs`, so its data is intentionally ephemeral and must not be used for persistent development data. The test-only realm import creates two local identities (`e2e-owner` and `e2e-member`) with credentials defined in `infra/oidc-e2e/kc-import.json`. These are disposable test credentials, not production identities; never reuse them outside this isolated environment.

## Local browser configuration

The realm registers the OIDC client kovian-web-e2e for the single local origin http://localhost:5174 and redirect /auth/callback.

- Web origin: http://localhost:5174 (the only registered local web origin; port 5173 is deliberately not allowed).
- Redirect: `/auth/callback`
- Flow: authorization code; implicit flow and direct access grants are disabled
- API audience mapper: `kovian-api`

The web app expects `VITE_KOVIAN_OIDC_AUTHORITY`, `VITE_KOVIAN_OIDC_CLIENT_ID`, and `VITE_KOVIAN_API_BASE_URL`. For this realm, the authority is `http://127.0.0.1:8081/realms/kovian-e2e` and client ID is `kovian-web-e2e`. Run Vite on port `5174` to match the registered redirect URI. Vite's development proxy forwards same-origin `/api` requests to `http://127.0.0.1:8080`, so browser E2E does not depend on cross-origin preflight configuration. The API must be started with `KOVIAN_OIDC_ISSUER_URI=http://127.0.0.1:8081/realms/kovian-e2e` and `KOVIAN_OIDC_AUDIENCE=kovian-api` (these are the variables wired in `application.yml`). Configure its datasource against the disposable database at `jdbc:postgresql://127.0.0.1:5432/kovian_e2e` using the local-only credentials from Compose. Wait for Flyway to complete before seeding memberships.

## Seed isolated E2E memberships

Only after the API has completed its migrations on this disposable database, apply the explicit test fixture:

```powershell
cmd /c "docker exec -i kovian-oidc-e2e-postgres-1 psql -v ON_ERROR_STOP=1 -U kovian_e2e -d kovian_e2e < infra\\oidc-e2e\\seed-memberships.sql"
```

The fixture binds the two fixed Keycloak subject IDs to separate tenants: e2e-owner belongs to e2e-alpha; e2e-member belongs to e2e-beta. The fixture remains only the starting cross-tenant security setup; the E2E now also tests the real self-service provisioning endpoint.

## Run the authenticated browser E2E

After Keycloak is fully started and the fixture above has been applied, open separate PowerShell terminals.

Terminal 1, from the repository root:

```powershell
$env:KOVIAN_DATABASE_URL = 'jdbc:postgresql://127.0.0.1:5432/kovian_e2e'
$env:KOVIAN_DATABASE_USERNAME = 'kovian_e2e'
$env:KOVIAN_DATABASE_PASSWORD = 'kovian_e2e_ephemeral'
$env:KOVIAN_OIDC_ISSUER_URI = 'http://127.0.0.1:8081/realms/kovian-e2e'
$env:KOVIAN_OIDC_AUDIENCE = 'kovian-api'
$env:KOVIAN_WEB_ALLOWED_ORIGINS = 'http://localhost:5174'
.\apps\api\mvnw.cmd -f apps\api\pom.xml spring-boot:run
```

Terminal 2, from `apps/web`:

```powershell
$env:VITE_KOVIAN_OIDC_AUTHORITY = 'http://127.0.0.1:8081/realms/kovian-e2e'
$env:VITE_KOVIAN_OIDC_CLIENT_ID = 'kovian-web-e2e'
$env:VITE_KOVIAN_API_BASE_URL = 'http://localhost:5174'
npm run dev -- --host 0.0.0.0 --port 5174
```

Terminal 3, from the repository root:

```powershell
node tests/oidc-authenticated-browser-e2e.mjs
```

The browser test signs in as e2e-owner, verifies the authorized e2e-alpha workspace is listed, and asserts an API request to e2e-beta is denied with HTTP 403. It then creates a workspace through the authenticated self-service endpoint, repeats the same idempotency key to verify the same workspace is returned, and verifies changed input with that key returns HTTP 409. It exits non-zero if a browser runtime error occurs.

## Current validation boundary

`tests/oidc-e2e-config.test.mjs` validates the local Compose topology, imported realm, redirect allowlist, OIDC flow flags, API audience mapping and test identity naming. `tests/authenticated-web-contract.test.mjs` validates the browser integration contracts. These are configuration/source-contract tests, not proof of an end-to-end browser login.

**Implemented:** tenant invitation API and UI bind a verified OIDC issuer/subject to the tenant selected by the stored invitation, not by a client-supplied tenant ID. The fixture below remains a test-only shortcut for the two isolated E2E users.

**Live validation coverage:** browser callback, workspace load with a real access token, cross-tenant denial, authenticated workspace provisioning, idempotent replay, and idempotency conflict. This disposable run still does not exercise Mercado Pago sandbox checkout or production identity-provider self-registration.

## Stop and remove the disposable stack

```powershell
docker compose -p kovian-oidc-e2e -f docker-compose.oidc-e2e.yml down
```

No production deployment, persistent database, commit or push is performed by this runbook.


## Latest live execution — 2026-10-14

- Executed against the local disposable Keycloak/PostgreSQL stack: OIDC login passed, the assigned workspace was listed, cross-tenant access returned 403, self-service provisioning succeeded through both the API and the real UI form, the newly created workspace became selected, same-key replay returned the original workspace, and changed input with the same key returned 409.
- The run exposed duplicate authorization-code redemption under React StrictMode (invalid_grant: Code not valid). AuthGate now shares a single in-flight OIDC callback promise; a repeat browser run passed without a token-endpoint error.
- The API and web development processes used the local E2E configuration. The database and identity provider are disposable test infrastructure, not production setup.


## One-command isolated browser E2E

On Windows with Docker Desktop, Node/npm and the Maven wrapper available, run from the repository root:

```powershell
.\scripts\run-oidc-e2e.ps1
```

The runner checks that required local ports are free, validates the dedicated Compose configuration, starts only the `kovian-oidc-e2e` disposable PostgreSQL/Keycloak stack, waits for OIDC discovery and API database readiness, applies the E2E-only membership fixture, launches Vite on the registered redirect origin, and runs the authenticated browser test. It captures API/web logs under the Windows temporary directory and removes its own API/web process trees and dedicated Compose stack in a `finally` block. It refuses to proceed when ports are already occupied instead of terminating unknown services.

Use `-StartupTimeoutSeconds 240` to allow slower machines more startup time. The optional `-KeepComposeStack` switch leaves the disposable PostgreSQL/Keycloak Compose stack running for diagnosis; the API and Vite processes are still stopped. Do not use the test stack for persistent data.


## LAN-only local administrator session (development only)

For the local PC/iPhone test network, the development realm additionally registers `http://192.168.1.5:5174` as a web origin and callback, and Keycloak port 8081 is bound to the host interfaces. This is intentionally limited to the private LAN and must not be port-forwarded or exposed to the public internet. The local E2E owner identity and ephemeral PostgreSQL database are disposable test fixtures, not a durable administrator account or storage. Recreating the stack resets data. Use only on a trusted private Wi-Fi network; if the PC IP changes, update the registered origin and issuer consistently before starting the services. Windows Firewall is not changed automatically.


## iPhone/LAN troubleshooting — secure-origin boundary (2026-10-15)

The browser may render the web app at `http://192.168.1.5:5174` while the authenticated application still refuses to initialize. A message that the OIDC redirects must stay on the current app origin means the running Vite process was built with OIDC redirect/logout values for a different origin (currently the validated desktop E2E origin is `http://localhost:5174`). The redirect URI and post-logout URI must be exactly the origin the browser is using, and must also be registered in the Keycloak client.

Changing only the redirect URI is not sufficient for phone login. The current browser E2E realm issuer is `http://127.0.0.1:8081/realms/kovian-e2e`; `127.0.0.1` and `localhost` on the phone refer to the phone itself. Further, browser cryptographic APIs used by OIDC require a secure context; arbitrary private-LAN HTTP origins are not secure contexts. Do not disable browser security, do not use a public client secret, and do not broaden redirect URIs to wildcards.

For authenticated phone testing, provide trusted HTTPS for both the web origin and the OIDC issuer, with a certificate whose SAN covers the chosen LAN DNS name/IP and which is trusted by the iPhone. Configure the same HTTPS issuer consistently in Keycloak discovery, API issuer validation, Vite's OIDC authority, CORS, redirect URI, post-logout URI, and the Keycloak client's exact redirect/origin allowlists. Ensure the issuer is reachable from both phone and PC. Do not simply rewrite `localhost` to the LAN IP: the issuer identity and certificate validation must remain consistent. Keep the disposable E2E identity and tmpfs database isolated; they are not a persistent administrator account. No firewall changes are required for this documentation, and do not port-forward these development services.

Current verified state: localhost authenticated E2E passed on the PC; the iPhone LAN HTTP URL reached the app and showed the origin mismatch setup screen. LAN HTTPS trust and phone OIDC login have not yet been validated. Do not mark mobile login complete until a real iPhone login and API request are verified.


LAN HTTPS and durable-admin gates remain open: configure a trusted local CA/certificate whose SAN matches the exact LAN host; use one identical HTTPS issuer in Keycloak discovery, API issuer validation, and Vite OIDC authority; register exact HTTPS callback/logout URIs and frontend origin (no wildcards); ensure the API trusts the Keycloak certificate; and install/trust the local CA on the iPhone before Safari OIDC testing. Vite supports optional TLS through KOVIAN_DEV_TLS_PFX and KOVIAN_DEV_TLS_PFX_PASSWORD, with certificate files kept outside Git. The seeded e2e-owner/e2e-member identities and tmpfs database are test-only, not durable admin accounts or storage. A persistent admin requires a separate non-E2E realm/client, durable PostgreSQL, protected one-time bootstrap secret, restricted role assignment, backups and restart/restore validation. Do not disable browser security or expose development services publicly. These are documented requirements, not completed configuration; real iPhone login and durable-admin persistence must pass before marking complete.


## Certificate setup state — 2026-10-15

A local development root certificate and a server PFX have been generated on the Windows host outside the repository, under `D:\Kovian-LocalTLS`. The server certificate SAN includes `192.168.1.5`, `kovian.local`, `localhost`, and `127.0.0.1`. The PFX password is stored in a separate local file protected to the current Windows user. Do not copy the PFX, password file, or private key into Git, tickets, chat, or shared folders. The exported root certificate is `D:\Kovian-LocalTLS\kovian-local-root-ca.cer` and the PFX is `D:\Kovian-LocalTLS\kovian-lan.pfx`. These file paths are machine-specific and must not be assumed on another host.

This certificate generation is only a prerequisite: the Keycloak and Vite listeners have not yet been reconfigured to use HTTPS, the API issuer has not been migrated, and no iPhone login has been validated. The local root CA must be installed and explicitly trusted on the iPhone before browser OIDC can work. The root certificate being trusted by the Windows user account does not make it trusted by iOS. Continue to keep the E2E realm/database disposable and separate from any persistent admin identity.


## Persistent API database compose hardening — 2026-10-15

The general `apps/api/docker-compose.yml` PostgreSQL service now requires `KOVIAN_DATABASE_PASSWORD` to be supplied through a local ignored `.env` file instead of silently falling back to a known development password. Its host-published database port is bound to `127.0.0.1:5433`, not all network interfaces. `apps/api/env.example` now makes clear that the value should be a unique random secret of at least 32 characters. Do not copy the example value as a real password. This is configuration hardening only: no durable stack was started, no real administrator was provisioned, and backup/restore has not yet been tested. Review the API service's environment and ensure it uses the same required database secret before using this compose file for persistent deployment.
