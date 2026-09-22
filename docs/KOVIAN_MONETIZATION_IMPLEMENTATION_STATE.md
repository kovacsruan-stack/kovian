# KOVIAN Monetization Implementation State

## Version
- Memory schema: 1
- Monetization registry: 1
- Implementation checkpoint: 2026-09-21
- Status: active foundation

## Canonical
The canonical commercial strategy is stored in registry/system-memory.yaml and registry/monetization.yaml.
The catalog contains 40 revenue streams and four implementation phases.
The memory is repository-owned, version-controlled and governed by explicit supersession, migration and approval rules.

## Implemented in KOVI AI
- commercial entitlements
- metered usage events
- revenue events
- attributable cost tracking
- tenant-scoped RLS
- role-aware commercial writes
- idempotent external revenue references
- usage and revenue summaries
- governed agent tools for the commercial primitives

Files:
- src/application/commercial/commercial-service.ts
- src/domain/tools/commercial-tools.ts
- supabase/migrations/20260921150000_kovi_commercial_primitives.sql

KOVI AI does not become the accounting ledger. KOVIAN Finance remains the financial source of truth.

## Revenue status semantics
A stream marked foundation has a reusable runtime primitive or existing platform path that can begin supporting it.
A stream marked planned is canonically registered but still requires domain-specific offer, entitlement, billing, UI, integration and/or settlement implementation.
This distinction is intentional and must be preserved.

## Verification checkpoint
KOVI AI: TypeScript typecheck 0 errors; Vitest 60/60 tests passing.
KOVIAN system memory and monetization registry: YAML parse OK; 40 unique streams OK; all phase references OK.
KOVIAN Fitness: main Maven package with tests skipped is passing; full test compilation still has existing legacy contract drift in tests.
KOVIAN Finance: main Maven package with tests skipped is passing; the full test suite had previously passed before this checkpoint.

## Evolution rule
Register a new commercial stream in registry/monetization.yaml before encoding it in application code.
Assign an owner and lifecycle, then implement the domain runtime.
Never silently delete a stream. Deprecate, version and migrate it.
Do not move accounting ownership into KOVI AI merely to simplify implementation.
