# KOVIAN Production Database Preflight — 2026-09-23

## Current topology

- KOVI AI: Supabase project Kovi (`nfpwtotwgtbltdelcdnb`, PostgreSQL 17) remains isolated and KOVI-owned.
- KOVIAN Fitness + KOVIAN Finance: Supabase project Fitness e Finance (`lfpydxnxlwkwhdjucgoo`, PostgreSQL 17) is provisioned and healthy.
- The shared Fitness/Finance database is isolated at schema level:
  - `fitness` → Fitness application tables and Flyway history.
  - `finance` → Finance application tables and Flyway history.
- The Kovi project/database is not used by Fitness or Finance.

## Verified repository state

### Fitness
- 193 Flyway SQL migrations.
- Highest migration version: V188.
- Migrations use unqualified table names, so Flyway/Hibernate schema selection can isolate the domain without rewriting every migration.
- Production config accepts `SPRING_DATASOURCE_URL`, then `DATABASE_URL`, then legacy host variables.
- Production persistence now defaults to the `fitness` schema through `DB_SCHEMA`, with Flyway schema creation enabled.
- Railway deployment previously failed because no usable production database URL was available; the runtime resolved the legacy fallback to an unresolved `${DB_HOST}` host.

### Finance
- 18 Flyway SQL migrations, V1 through V18.
- Production config accepts `SPRING_DATASOURCE_URL` first, then `DATABASE_URL`, with matching standard username/password variables.
- Production persistence now defaults to the `finance` schema through `DB_SCHEMA`, with Flyway schema creation enabled.
- Railway deployment previously failed because `DATABASE_URL` contained unresolved placeholders (`${PGHOST}`, `${PGPORT}`, `${PGDATABASE}`).

## Supabase database preparation

The Fitness e Finance Supabase project now contains the two domain schemas:

- `fitness`
- `finance`

No Fitness or Finance application migrations have been executed yet. Only the empty domain schemas were created, so the application Flyway histories remain the authoritative mechanism for creating the tables.

## Required Railway production variables

### Fitness
Set:
- `SPRING_DATASOURCE_URL` = real PostgreSQL JDBC URL for the Fitness e Finance project
- `SPRING_DATASOURCE_USERNAME` = database user
- `SPRING_DATASOURCE_PASSWORD` = database password
- `DB_SCHEMA=fitness`
- `REDIS_URL` = real Redis URL
- `SPRING_PROFILES_ACTIVE=prod`

### Finance
Set:
- `SPRING_DATASOURCE_URL` = real PostgreSQL JDBC URL for the Fitness e Finance project
- `SPRING_DATASOURCE_USERNAME` = database user
- `SPRING_DATASOURCE_PASSWORD` = database password
- `DB_SCHEMA=finance`
- `REDIS_URL` = real Redis URL
- `SPRING_PROFILES_ACTIVE=prod`

A valid `DATABASE_URL` is also supported, but explicit `SPRING_DATASOURCE_*` variables remain the preferred production contract.

### KOVI
Keep:
- `KOVIAN_FINANCE_BASE_URL` = Finance HTTPS URL
- `KOVIAN_FITNESS_BASE_URL` = Fitness HTTPS URL
- `KOVIAN_FINANCE_INTERNAL_API_KEY` >= 32 characters
- `KOVI_INTERNAL_API_KEY` >= 32 characters
- `KOVI_DOMAIN_FEDERATION_SECRET` >= 32 characters
- explicit HTTPS `KOVI_CORS_ALLOWED_ORIGINS`
- at least one configured AI provider

## Database decision

The ecosystem now uses **two Supabase projects**, not three:

1. **Kovi** — exclusive KOVI AI database.
2. **Fitness e Finance** — shared PostgreSQL database with strict schema boundaries between Fitness and Finance.

This avoids mixing KOVI's existing schemas with either domain while avoiding the cost and operational overhead of another database project.

## Cutover sequence

1. Configure Railway Fitness and Finance with the new Supabase PostgreSQL connection.
2. Keep `DB_SCHEMA=fitness` for Fitness and `DB_SCHEMA=finance` for Finance.
3. Let each service run its own Flyway history against its own schema.
4. Verify `/actuator/health` and readiness.
5. Verify authentication and tenant isolation.
6. Verify KOVI → Fitness federation.
7. Verify KOVI → Finance federation.
8. Run idempotency/concurrency/recovery checks.
9. Run frontend browser smoke tests.
10. Only then treat the three services as online-test ready.

## Current blockers

1. Fitness still needs valid Railway database credentials pointing to the new Supabase project.
2. Finance still needs valid Railway database credentials; unresolved `${PGHOST}`/`${PGPORT}`/`${PGDATABASE}` placeholders must not remain.
3. KOVI `KOVIAN_FINANCE_INTERNAL_API_KEY` remains below the 32-character contract until rotated.
4. Redis endpoints for Fitness/Finance still need real production values.
5. Fitness V10 contains demo seed data and must be explicitly reviewed before production migration execution; `app.seed.default-management-data=false` does not prevent a Flyway seed migration from running.

## Safety boundary

Do not accept Railway staged environment patches blindly and do not trigger expensive external deployments during this database preparation. Configuration changes should be committed first, then runtime validation should be performed against the resulting deployment.
