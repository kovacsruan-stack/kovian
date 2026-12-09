# KOVIAN 2.0 — Calendar synchronization implementation
Date: 2026-11-10

## Delivered
- Provider-neutral Java contracts for Google Calendar, iCloud CalDAV and Microsoft Graph.
- Registered provider adapters fail closed until tenant-owned credentials and protocol implementations exist.
- Tenant-scoped `/api/tenants/{tenantSlug}/calendar-sync/providers` status endpoint.
- V43 additive migration for connections, external event links and durable outbox, with tenant composite FKs, forced RLS, indexes and grants.
- Java and Node contract tests covering provider registration, missing authorization, invalid intervals, migration RLS and disabled-by-default behavior.

## Architecture and safety
- Google uses OAuth 2.0 and Calendar API; Outlook uses OAuth 2.0 and Microsoft Graph.
- iCloud uses CalDAV with an Apple app-specific password, never the primary Apple account password.
- Postgres stores only a credential reference. Tokens/passwords require an encrypted tenant-scoped vault (DPAPI for private Windows desktop).
- Synchronization defaults disabled and IMPORT_ONLY. External events should enter a conflict/approval workflow, not create Studio RK bookings automatically.
- Export only approved bookings/sessions. Never export assessment, health/nutrition, finance or private student details.
- Use cursors/delta tokens, ETags, idempotency keys, durable outbox, leases and retry/backoff.

## Not enabled
- No OAuth client IDs/secrets configured; no Apple app-specific password collected.
- No provider consent or permissions granted; no external calendar read/write.
- No sync worker started.
- V43 migration NOT applied; no database data changed.
- No installer build/install or deployment.

## Remaining gates
1. Integrate DPAPI vault and protected cloud vault if cloud is later authorized.
2. Implement Google OAuth PKCE and Calendar API syncToken paging.
3. Implement Microsoft OAuth PKCE, Graph delta queries and webhook lifecycle.
4. Implement iCloud CalDAV discovery and ETag reconciliation.
5. Add tenant owner UI for account linking, calendar choice and sync direction.
6. Add durable worker, backoff, dead-letter and conflict resolution.
7. Add provider simulator, RLS, credential-redaction, idempotency and integration tests.
8. Apply V43 only after verified backup and explicit operator authorization.


## Continuidade de implementação (10/11/2026)

- Slots exclusivos para credenciais Google, Outlook e iCloud adicionados ao cofre local já existente, reutilizando AES-256-GCM e proteção DPAPI CurrentUser no Windows. A API de status do cofre expõe somente metadados/fingerprint, nunca o segredo.
- Testes cobrem armazenamento, resolução, revogação e rejeição de slots não permitidos.
- Criado `CalendarOAuthStateService`: estado aleatório de uso único, PKCE S256, expiração de 10 minutos, vínculo a provider/tenant/subject, comparação em tempo constante e limite de estados pendentes.
- Ainda não há fluxo de autorização externo ativo nem adaptadores de rede Google/Graph/CalDAV concluídos. Sem client IDs, redirect URIs e credenciais do usuário, não é possível vincular contas.
- Não executar V43 automaticamente.
