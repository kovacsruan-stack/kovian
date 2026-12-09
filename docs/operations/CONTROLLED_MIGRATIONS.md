# Controlled PostgreSQL migrations — KOVIAN Desktop

## Safety invariant

The private Windows desktop profile must not mutate the persistent PostgreSQL schema during normal application startup. application-desktop.yml keeps Flyway disabled and pins the supported target to V41. Hibernate remains in validation mode; an incompatible database therefore fails startup instead of silently changing stored data.

## Approved migration boundary

- Maximum approved schema in this release: V41.
- V42 is explicitly outside the approved scope and must not be applied.
- Migrations are immutable after application. Corrections require a new forward migration.
- No downgrade or automatic SQL rollback is supported. Recovery means restoring a verified PostgreSQL backup.

## Preflight policy

scripts/migration-manager.mjs provides:
1. Versioned migration inventory with SHA-256.
2. Sequential-version completeness checks.
3. Downgrade rejection and V41 ceiling.
4. Rejection of destructive SQL under the current Expand-and-Contract policy.
5. Explicit approval token validation (APPLY_SCHEMA_V41).
6. Fresh backup requirement (maximum 24 hours), matching database schema, byte count and SHA-256.
7. Mandatory verifiedRestore=true and matching isolated restore version in the backup manifest.

The authorization method returns an immutable plan and deliberately does not execute SQL. A dedicated executor must be implemented and separately tested before this workflow can mutate any persistent database.

## Operator workflow

1. Stop the desktop application and confirm no active writes.
2. Confirm the actual database host, port, database, current Flyway version and migration checksums using read-only queries.
3. Create a new custom-format pg_dump backup using the existing backup script.
4. Run scripts/verify-kovian-postgres-backup.ps1 against the dump and manifest. A successful pg_restore into an isolated disposable database is mandatory.
5. Review the exact pending migration SQL and the generated authorization plan.
6. Obtain explicit operator approval for the exact target version.
7. Execute only through a separately reviewed migration executor. Do not set Flyway enabled on normal desktop startup.
8. Verify Flyway history, checksums, RLS/FORCE RLS, grants, tenant isolation and application smoke tests.
9. Retain the pre-migration backup and evidence until post-migration acceptance.

## Current limitations / blockers

- The authorization gate is implemented; a production migration executor is not yet implemented.
- The local database must not be migrated by this change.
- Historical backup manifests currently available in the repository are older than 24 hours and cannot authorize a new migration.
- The actual current database schema must be queried again immediately before any migration. Earlier V38 observations are historical and are not proof of current state.
- No migration, database write, restore, application installation or deployment was performed by this change.
## Executable operator workflow

Normal Desktop startup keeps Flyway disabled in application-desktop.yml. A separate desktop-migrate profile is available only for an explicit one-shot migration process.

The controlled runner is scripts/migrate-kovian-desktop.ps1. It is PowerShell-only at runtime and uses the bundled Java 21 runtime; Node.js is not required on the installed workstation:

- Fresh empty database: requires mode INITIALIZE_EMPTY, token INITIALIZE_EMPTY_DATABASE_V41, and read-only proof that there is no Flyway history and zero public tables.
- Existing database: requires mode UPGRADE_EXISTING, token APPLY_SCHEMA_V41, a matching backup and manifest, and a successful isolated restore verification.
- Both modes stop if KOVIAN/Java is active, reject schema above V41, reject failed Flyway history, generate and persist an authorization plan, run the dedicated profile, and verify the final schema. Migration SQL and all required scripts are bundled with the private installer.
- -PlanOnly generates and saves the authorization plan without applying migrations. Without -PlanOnly, PowerShell ShouldProcess asks for a final confirmation.
- The runner does not automatically restore the database. If Flyway fails, stop and inspect its history; restore only from the verified backup using the disaster-recovery procedure.

Before planning an upgrade, create a fresh backup and verify it in an isolated disposable PostgreSQL container:

    .\scripts\backup-kovian-postgres.ps1 -ContainerName kovian-local-persistent-postgres-1 -Database kovian -Username kovian -OutputDirectory "D:\KOVIAN\backups"

The script prints the exact dump and manifest paths. Pass those exact paths to the migration runner. For encrypted backup output, set KOVIAN_BACKUP_ENCRYPTION_KEY in the PowerShell process environment; do not put the key in command history or in this chat. The verifier stamps the manifest only after the isolated restore succeeds.
Example for the existing V38 database (first plan only):

    .\scripts\migrate-kovian-desktop.ps1 -Mode UPGRADE_EXISTING -ApprovalToken APPLY_SCHEMA_V41 -ContainerName kovian-local-persistent-postgres-1 -Database kovian -BackupPath "D:\backups\kovian.dump.aes256gcm" -ManifestPath "D:\backups\kovian.manifest.json" -PlanOnly

Only after reviewing the plan and backup proof, rerun without -PlanOnly.

For a genuinely empty first-install database, use -Mode INITIALIZE_EMPTY with INITIALIZE_EMPTY_DATABASE_V41; do not use this mode for a database that contains any application table or data.

The installer QA verifier uses the dedicated migration profile only against its own disposable PostgreSQL container. It does not run migrations against the Studio RK persistent database.
