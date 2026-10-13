# FitHub adoption and gradual Kovian migration

## Decision

Use [QuiK000/FitHub](https://github.com/QuiK000/FitHub) as a **functional reference** for the fitness-studio domain and its Spring Boot/React/PostgreSQL stack. Do not copy its source into this repository until a license granting that right or explicit permission from its owner is available. GitHub currently reports no license for the repository, and its root has no `LICENSE` file. Public visibility is not a software license.

Kovian is still the product and repository of record. FitHub is not to become a separate product fork. The target remains one white-label, multi-tenant SaaS with KOVI AI embedded as its intelligence layer.

## What we can adopt now

- Domain requirements and workflows independently reimplemented in Kovian.
- A modular Spring Boot API and PostgreSQL/Flyway foundation.
- Customer records, service catalog, appointment scheduling and later attendance/membership workflows.
- Operational patterns only after reviewing security, dependencies, schema, tests and compatibility.

## What must not enter the core product

Workout prescriptions, exercise libraries, workout plans, nutrition plans, body measurements and athlete progress tracking are out of scope for core Kovian. They may be considered as a separately enabled fitness-specific extension only after product review. Fitness business operations (classes, instructors, capacity, memberships, attendance and recurring billing) remain valid vertical capabilities.

## Migration order

1. **Foundation (current batch):** API module, health endpoint, database migration baseline, tenant/organization and membership schema, core customer/service/booking data model.
2. **Identity and isolation:** authentication, verified tenant membership, role/permission policy, tenant isolation tests. Never trust a client-supplied tenant ID as proof of access.
3. **CRM and services:** migrate/reimplement the useful customer and service workflows from the existing Kovian web demo and audited repositories.
4. **Scheduling:** booking lifecycle, duration-aware conflict detection, capacity, cancellations, recurring appointments, idempotency and audit.
5. **Finance:** adapt Kovian Finance as the financial source of truth. Preserve decimal precision, ledger/reversal semantics, idempotency, owner/tenant scoping and reconciliation; never double-count card-statement payments.
6. **Fitness business module:** sessions/classes, memberships, attendance and recurring billing, with workouts excluded from the core.
7. **KOVI AI and white-label:** authorized tool adapters, audit/confirmation for side effects, brand/theme/domain/module entitlements and tenant-specific reporting.
8. **Cutover:** contract tests, tenant-isolation/security tests, migration rehearsal, browser QA, rollback plan and observed CI before replacing existing deployments.

## Source repositories to audit incrementally

- `kovian`: product shell, contracts, control plane and current demo UI.
- `kovi-ai`: embedded AI runtime; domain access must use authorized tools and explicit contracts.
- `kovian-finance`: authoritative finance invariants and workflows.
- `kovian-fitness`: retain business operations; exclude prescription/training-plan flows from core.
- `kovian-templates` and `kovian-bridge`: evaluate only when module contracts are stable.

## Validation rules

Every migrated slice must include implementation, tests and docs in the same change. Never claim the migration is complete because a schema or scaffold exists. No production data should be imported into demo/local storage, and no tenant data may be exposed across memberships. Third-party code, dependencies, assets and license notices require review before adoption.
