# KOVIAN local development

The canonical integration environment is the developer workstation. Render is not required for local integration testing.

## Repository layout

Keep the four repositories as siblings:
- kovian/
- kovi-ai/
- kovian-finance/
- kovian-fitness/

The local compose file mounts all four repositories into the KOVI AI container under /workspace.

## Validation

From kovian/dev:

    cp .env.example .env
    make validate
    make test-local

test-local validates the KOVIAN Compose definition and runs the native test suites for KOVIAN Finance, KOVIAN Fitness and KOVI AI.

## Local stack

    make up
    make status
    make logs

Services:
- KOVI AI: http://localhost:3000
- Finance: http://localhost:8080
- Fitness: http://localhost:8081
- Gateway: http://localhost:8090
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3001
- Mailpit: http://localhost:8025

## KOVI DEV

KOVI DEV is configured to recognize all four existing repositories. Production GitHub access remains repository allowlisted.

Local verification is disabled by default: KOVI_DEV_ALLOW_LOCAL_EXECUTION=false

For a local development-only test, enable it in dev/.env after the repositories are mounted. Verification commands run only inside /workspace/<repository> and use an allowlist with offline/network-safe constraints.

The verifier does not install dependencies, does not allow arbitrary Git network/mutation commands, and does not permit production local execution.

## Self-modification policy

KOVI can inspect and modify ordinary repository source through the governed GitHub toolchain. Critical paths such as workflow files, security primitives and environment configuration remain protected from direct automated commits and require the human approval workflow.

This means KOVI can evolve the ecosystem without receiving unrestricted control over its own security boundary.

## Recommended order
1. Run native tests on all repositories.
2. Start PostgreSQL and Redis.
3. Start Finance, Fitness and KOVI AI.
4. Start gateway/observability.
5. Exercise KOVI domain federation.
6. Enable local KOVI DEV verification only after the native suites pass.
7. Use GitHub branches/PRs for generated changes.
8. Treat production deployment as a separate controlled step.

## Smoke test

After make up, run bash smoke-local.sh from dev/ to validate the local HTTP surfaces:
- KOVI AI /health
- Finance /actuator/health
- Fitness /actuator/health
- KOVIAN gateway /health

These checks validate reachability only; they do not replace the full repository test suites.
