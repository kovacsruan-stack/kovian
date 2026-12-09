# KOVIAN local-first development

## Purpose

Railway, Supabase and Redis are production/shared infrastructure. They are not the default debugging environment.

The normal development loop is:

1. Work in the three Git repositories.
2. Run the local ecosystem with Docker Compose.
3. Run repository tests, type checks, lint and builds.
4. Run the KOVIAN local validation and Chromium QA.
5. Inspect failures and fix them locally.
6. Only after the local checks are green, perform a controlled remote deployment.
7. Use the remote environment for final integration verification, not discovery of basic build/configuration errors.

## Local topology

- KOVI AI: `127.0.0.1:3003`
- Fitness API: `127.0.0.1:8081`
- Finance API: `127.0.0.1:8082`
- Fitness local PostgreSQL: `127.0.0.1:55434`
- Finance local PostgreSQL: `127.0.0.1:55435`
- Fitness local Redis: `127.0.0.1:56381`
- Finance local Redis: `127.0.0.1:56382`

The local databases and Redis instances are isolated from Supabase and Upstash.

## Commands

From `kovi-ai`:

    npm ci
    npm run preflight:local
    npm run kovian:up
    npm run kovian:validate
    npm run kovian:qa
    npm run kovian:down

If the Fitness repository is not next to `kovi-ai`, set `KOVIAN_FITNESS_ROOT`. The Finance repository can be overridden with `KOVIAN_FINANCE_ROOT`.

## Remote deployment rule

Do not use Railway or Supabase to discover compile, migration, configuration or frontend errors that can be reproduced locally.

A remote deployment should have a specific verification objective and should be reversible.

Never run production migrations as a debugging technique. Already-applied migrations are immutable history; new schema changes must be additive and validated locally first.

## Cost protection

When the ecosystem is not actively being tested remotely:

- keep Railway application services in sleep mode when appropriate;
- do not repeatedly redeploy after unrelated code changes;
- do not run exploratory migrations against shared Supabase;
- do not run repeated Redis connectivity tests;
- prefer local PostgreSQL/Redis containers;
- keep secrets and production connection strings out of local compose files.

## Definition of ready for a remote test

A change is ready for remote verification only when:

- source control has no accidental environment files;
- local builds pass;
- unit/integration tests pass;
- frontend lint/tests/build pass;
- local ecosystem health checks pass;
- local Chromium QA passes for the affected application;
- the change has a specific remote acceptance criterion.
