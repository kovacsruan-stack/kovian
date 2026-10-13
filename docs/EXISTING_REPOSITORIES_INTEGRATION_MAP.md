# Existing Kovian repositories: staged integration map

This is a migration backlog, not a claim that these codebases have already been merged. The unified app is the target; domain ownership and tenant isolation remain explicit. The canonical menu and duplicate-feature rules are defined in [FEATURE_OWNERSHIP_AND_NAVIGATION.md](FEATURE_OWNERSHIP_AND_NAVIGATION.md).

| Source | Reuse first | Keep out of shared core | Gate before integration |
| --- | --- | --- | --- |
| `kovian` | Product shell, contracts, control-plane definitions, dashboard prototype | Duplicate demo-only data logic | Reconcile API/UI contracts and replace local storage with server calls |
| `kovi-ai` | Provider routing, tool contracts, audit, memory/RAG and evaluation harness | Direct database access or bypassing domain authorization | Tool authorization, tenant-scoped context, idempotency, cost/rate limits and human confirmation for impactful actions |
| `kovian-finance` | Ledger, transfers, reversals, recurring transactions, reconciliation, reporting | A second competing financial source of truth | Preserve monetary precision, owner/tenant isolation, idempotency, audit and transaction invariants |
| `kovian-fitness` | Clients, trainers/staff, sessions, class capacity, attendance, memberships, payments, notifications | Workout prescriptions, exercise plans, nutrition plans, body measurements/progress as core | Separate business operations from training-coach features; map entities, migrations and roles |
| `kovian-templates` | Configurable vertical templates and presets | Runtime code loaded without validation | Schema validation, safe defaults, versioning and entitlement tests |
| `kovian-bridge` | Explicit adapters between domain modules and external services | Hidden cross-service coupling or untyped direct DB access | Contract tests, retries, observability, idempotency and failure recovery |
| `kovian-mobile` | Mobile client only after API contracts stabilize | Duplicated business rules in the client | Auth refresh, offline/error behavior and tenant-switch security |
| `kovian-hub` / `kovian-os` | Installer/runtime/operations ideas only after audit | A second application shell or competing runtime authority | Inventory actual implementation and validate deployment/recovery responsibilities |

## Integration sequence

1. API and tenant/identity foundation.
2. CRM and service catalog, replacing local demo persistence.
3. Scheduling with duration-aware conflicts, status lifecycle and audit.
4. Finance domain adapter and invariants.
5. Fitness studio operations as a configurable vertical.
6. KOVI AI tools that call authorized domain services.
7. White-label branding, entitlements, billing, integrations and tenant-specific reporting.
8. Mobile, templates, installers and advanced operations once shared contracts are stable.

## Definition of done for each slice

- A named owner module and documented API/data contract.
- Migration/backfill strategy if existing data is involved.
- Unit, integration and authorization tests.
- Tenant isolation and cross-tenant negative tests.
- Observed build/test/CI success on the commit being delivered.
- No secrets, production customer data or unreviewed third-party code copied into the repository.
- UI calls the API rather than maintaining a competing local source of truth.
