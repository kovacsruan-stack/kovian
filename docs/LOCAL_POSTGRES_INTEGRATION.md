# Local PostgreSQL Integration Verification

Run from the repository root on Windows with Docker Desktop, Java 21 and the Maven wrapper available:

```powershell
.\scripts\run-postgres-integration.ps1
```

The runner chooses an ephemeral loopback port, starts a uniquely named PostgreSQL 16 container with test-only credentials, waits for readiness, runs `mvnw clean verify` with the PostgreSQL integration suite required (CI mode), restores the process environment variables, and removes only the container it created.

Use `-StartupTimeoutSeconds 240` on slower machines. The runner does not bind to a fixed port, stop unrelated containers, or connect to the persistent KOVIAN/KOVI databases. If Docker cannot publish the selected port, the run fails without intentionally touching existing services.

A successful result is evidence for API unit tests, Flyway migrations and the configured PostgreSQL integration suite. It does not replace the separate OIDC browser E2E, Mercado Pago sandbox validation, load testing, backup-restore drills, or production release approval.
