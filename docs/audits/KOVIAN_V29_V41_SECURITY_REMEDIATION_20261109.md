# KOVIAN 2.0 — V29–V41 Security Remediation

Date: 2026-11-09
Branch: `feat/kovian-private-windows-desktop`
Baseline HEAD: `8bc9f4b8abc4bc363f5ab748555a6cf3448dd009`
Scope authorized: Supabase migrations V29–V41, execution condition `after_audit`.

## Execution boundary

- This document records source-level remediation only.
- No Supabase DDL, migration history update, production deployment, local Flyway execution, or real WhatsApp dispatch was performed.
- The remote Supabase project was previously verified at migration V28. The local desktop database was previously verified at V38.
- V42 is explicitly outside the authorized migration range.

## Remediations applied

### V34 — database bootstrap and RLS

- Pinned both privileged bootstrap functions to `search_path = pg_catalog, public`.
- Revoked `PUBLIC` execution on the membership and workspace bootstrap functions.
- Granted execution only to the trusted `kovian_app` role; conditional revocation handles Supabase roles when present without making local PostgreSQL require them.
- Removed the global active-tenant read policy. Tenant discovery is performed through the restricted backend bootstrap functions.
- Removed permissive `kovian.tenant_id IS NULL` branches from tenant/user/customer portal/platform-admin policies.
- Preserved the authenticated-user bootstrap predicate for the matching issuer/subject pair in the users `WITH CHECK` policy.

### V35 — guardians and minors

- Added composite `(tenant_id, student_id)` and `(tenant_id, guardian_id)` foreign keys to customers, preventing cross-tenant guardian/student relationships.

### V39 — WhatsApp Evolution

- Added `tenant_id` to webhook telemetry, with tenant FK, `ENABLE/FORCE ROW LEVEL SECURITY`, and a tenant-isolation policy.
- Restricted webhook tenant resolution to a narrowly scoped `SECURITY DEFINER` function with a fixed search path and execution granted only to `kovian_app`.
- Resolver returns a tenant only when the instance name maps to exactly one tenant; ambiguous names fail closed.
- Webhook service resolves the instance from the route/header when supplied, otherwise from the Evolution payload `instance` field; it rejects route/payload mismatch, resolves tenant before persistence, and sets transaction-local `kovian.tenant_id` before tenant-scoped writes.
- Invalid/unmapped webhook requests are no longer acknowledged as successfully received.
- Added tenant-consistent composite foreign keys across WhatsApp instances, conversations, customers, messages and outbox records.
- Outbound Evolution dispatch remains disabled by default; no real messages were sent.

## Automated verification

- Added regression assertions for V34 bootstrap-function grants and fail-closed policies.
- Added regression assertions for V39 webhook tenant isolation, privileged resolver grants and transaction-local tenant context.
- Added Java tests for missing instance headers and payload/header instance mismatch.
- Node contract suite: 321 passed, 0 failed, 0 skipped after V30 composite-membership regression coverage.
- Java WhatsApp regression suite: 8 passed, 0 failed.
- Full Maven suite: 296 tests, 0 failures, 0 errors, 4 skipped (Surefire XML summary from the latest complete run).
- Frontend production build passed; Vite reports one 569.54 kB chunk above the 500 kB advisory threshold.
- `git diff --check` passed. Automated `gitleaks` scan was unavailable because the executable is not installed. Rust/Tauri tests could not be run because `cargo` and `rustc` are not installed on the connected Windows host.

## PostgreSQL 17 isolated execution (2026-11-09)

- Pulled PostgreSQL 17.11 and created a disposable, isolated container with a new empty database.
- Executed every migration V1 through V41 in numeric order with `ON_ERROR_STOP=1`; all 41 migrations completed.
- Verified all 86 public application tables have RLS enabled and FORCE RLS enabled.
- Verified `anon`, `authenticated`, `kovian_app`, `kovian_runtime`, and `kovian_release_manager` are non-superuser roles without BYPASSRLS.
- Re-audited V30 membership foreign keys after remediation; no unscoped membership references remain in the two affected tables.
- Disposable container was removed. No local persistent database or Supabase project was used or modified.

## Remaining release gates

1. Execute a PostgreSQL 17-compatible migration dry run against an isolated clone of the target schema, not the live database.
2. Source-level composite tenant references now cover V29 trainer membership links, V30 nutrition approval and sync authorship, V31 MCP connection/approval relationships, V35 guardians, V39 WhatsApp relationships, and V41 assessment/check-in/reviewer links. The complete V1–V41 chain was executed successfully on an isolated PostgreSQL 17.11 instance; catalog checks found no unscoped membership FKs in V30 and 86 public tables with both RLS and FORCE RLS enabled. This is a clean-schema compatibility test, not a production-data migration rehearsal.
3. Compare V29–V41 resulting schema with the current KOVIAN API entity/SQL usage and inspect all foreign-key targets, RLS policies, role grants, and indexes.
4. Resolve the remaining webhook trust-model decision: global Evolution credentials are still shared configuration; production should use a per-instance credential or signed provider request where supported.
5. Take and verify a restorable Supabase backup/snapshot and document recovery steps.
6. Run Supabase Security and Performance Advisors after applying to a staging project.
7. Only then apply V29–V41 sequentially to the authorized target. Do not apply V42.
8. Keep first-access Studio RK and local install blocked until local migration compatibility is explicitly controlled; Flyway auto-run must not apply unreviewed versions.
9. Review the complete Git diff, secret scan, generated binaries and untracked files before staging or pushing.

## Data preservation

No existing remote or local database records were modified by this remediation. SQL files were edited in the repository only. The changes are designed for the not-yet-applied V29–V41 chain; do not alter migration history or use baseline/repair to conceal differences.

## Complemento de continuidade — validação V1–V41 e consolidação Velora (09/11/2026)

- O gate `scripts/run-postgres-integration.ps1` foi corrigido para excluir explicitamente V42 da cópia temporária de integração e validar somente o escopo autorizado V1–V41. O teste de contrato `tests/postgres-integration-scope.test.mjs` protege essa exclusão.
- Integração executada com PostgreSQL 16.15 descartável: Flyway aplicou 41 migrações; 339 testes Maven, 0 falhas, 0 erros e 1 skip; verificações de roles restritas, membership de release manager, FORCE RLS e ausência de políticas públicas de escrita do Update Center passaram. JAR local e bancos persistentes não foram tocados.
- Endurecimento dos tokens públicos de avaliação: emissão aceita apenas ANAMNESIS/CHECKIN e TTL de 5 minutos a 30 dias; consumo é uma atualização condicional única que exige token não utilizado, não expirado e tipo correto. O controller reivindica o token antes de gravar e mantém o consumo na mesma transação dos writes.
- Testes Java do token ampliados para política de tipos, TTL e consumo condicional; contrato Node de evolução atualizado. Teste isolado do escopo V1–V41 aprovado.
- Criada a especificação `docs/integrations/VELORA_KOVIAN_CONSOLIDATION.md`, preservando a decisão: KOVIAN como fonte canônica e inteligência; WhatsApp como canal; MFIT como execução externa. Mapeia reutilização do Student 360°, agenda/presença, avaliações, check-ins, nutrição, financeiro, MFIT e WhatsApp sem duplicar cadastros ou fontes de verdade.
- Pendências ainda abertas: rate limiting distribuído para formulários públicos; concorrência otimista nas transições de recomendação IA; PDF seguro e homologado; transporte MFIT oficial; autenticação Evolution por instância/assinatura; regras completas de pacotes/faltas/Pix; homologação operacional Studio RK.
- `npm audit --omit=dev`: 0 vulnerabilidades. Build frontend passou (1.624 módulos; bundle principal 602,08 kB / 160,78 kB gzip; aviso de chunk acima de 500 kB permanece). `node scripts/validate-platform-contracts.mjs` e `git diff --check` passaram.
- A suíte Node completa foi reexecutada após as alterações: 328 testes aprovados, 0 falhas e 0 skips. Os contratos focados de evolução IA e escopo PostgreSQL também passaram (6/6).
- V42 não foi aplicada. Nenhuma alteração no Supabase, banco local persistente, instalação, primeiro acesso, envio real de WhatsApp, escrita MFIT, commit, push ou deploy foi executada.
