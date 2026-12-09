# KOVIAN local homologation

The ecosystem can be validated locally without Render.

## Prerequisites

- Git
- Docker Desktop with Compose
- Node.js 22+
- npm
- Java 21
- Maven
- Ruby
- Python 3

## Workspace layout

The default runner expects:

```text
workspace/
├── kovian/
├── kovi-ai/
├── kovian-fitness/
└── kovian-finance/
```

Override paths with `KOVIAN_WORKSPACE_DIR`, `KOVI_AI_DIR`, `KOVIAN_FITNESS_DIR`, and `KOVIAN_FINANCE_DIR`.

## Run the full local gate

From the KOVIAN repository:

```bash
bash scripts/test_ecosystem.sh
```

The runner starts isolated PostgreSQL and Redis containers, validates the control plane, runs Finance and Fitness verification, then runs KOVI AI typecheck, lint, tests and build.

Infrastructure is removed automatically when the run finishes. Use `--keep-infra` when debugging.

## Individual gates

Control plane:

```bash
ruby scripts/validate_registry.rb
ruby scripts/validate_platform_foundations.rb
ruby scripts/release_readiness.rb
python3 -m unittest discover -s tests -p "test_*.py"
```

KOVI AI:

```bash
npm install --no-audit --no-fund
npm run typecheck
npm run lint
npm test
npm run build
```

Finance:

```bash
DATABASE_URL=jdbc:postgresql://localhost:55432/kovian_finance \
DATABASE_USERNAME=kovian DATABASE_PASSWORD=kovian \
REDIS_URL=redis://localhost:56379 \
mvn -B -ntp clean verify
```

Fitness:

```bash
DB_URL=jdbc:postgresql://localhost:55432/fithub_db \
DB_USERNAME=kovian DB_PASSWORD=kovian \
REDIS_URL=redis://localhost:56379 \
./mvnw -B -ntp clean verify -Dspring.profiles.active=test
```

## Live federation

Build/test gates do not require live AI credentials. Live KOVI federation requires configured Supabase credentials plus running Fitness and Finance services, and the corresponding signed/internal credentials.

Do not commit local credentials. Use environment variables or an untracked local environment file.

## What this gate proves

- repository and governance scripts execute;
- registry and contract structure is valid;
- Finance builds/tests against isolated PostgreSQL and Redis;
- Fitness builds/tests against isolated PostgreSQL and Redis;
- KOVI AI typechecks, lints, tests and builds;
- the environment is independent of Render.

It does not certify production readiness, external provider availability, deployment health, or live cross-service authentication until those paths are explicitly exercised.
