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

## Platform services

- Gateway: http://localhost:8090
- Prometheus: http://localhost:9090
- Grafana: http://localhost:3001

Run `make platform` after `make apps` to start gateway and observability, or `make up` to start the full local platform.
