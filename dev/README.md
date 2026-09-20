# KOVIAN Local Development

Central local environment for PostgreSQL, Redis, KOVIAN Finance and KOVIAN Fitness.

Expected workspace:
workspace/
├── kovian/
├── kovian-finance/
└── kovian-fitness/

First run:
cd kovian/dev
cp .env.example .env
make up
make status

Commands: up, infra, apps, down, restart, status, logs, build, test, backup, clean.

Services: PostgreSQL localhost:5432, Redis localhost:6379, Finance localhost:8080, Fitness localhost:8081.

KOVI AI, Business, Gateway and Observability will be added as their repositories/runtime contracts become available.