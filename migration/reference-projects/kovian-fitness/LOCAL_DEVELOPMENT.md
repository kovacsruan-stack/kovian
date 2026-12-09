# KOVIAN Fitness local development

This repository has a standalone local Docker stack. Local validation is auxiliary to the hosted online QA gate.

## Services

| Service | URL |
| --- | --- |
| Fitness API | http://localhost:8081 |
| Health | http://localhost:8081/actuator/health |
| Swagger | http://localhost:8081/swagger-ui.html |
| PostgreSQL | localhost:55433 |
| Redis | localhost:56380 |
| MailDev UI | http://localhost:1081 |
| MailDev SMTP | http://localhost:1026 |
| Frontend | http://localhost:5175 |

## Start backend infrastructure

```powershell
cd docker
docker compose -f docker-compose-local.yml up -d --build
```

## Start frontend

```powershell
cd frontend
npm ci
npm run dev -- --host 0.0.0.0 --port 5175
```

The Vite proxy sends `/api` requests to the hosted Fitness API by default. To use the local backend instead, set `VITE_API_PROXY_TARGET=http://localhost:8081` in `frontend/.env.local`. Keep the frontend bound to `0.0.0.0` when testing from a phone on the same Wi-Fi; `127.0.0.1` only exposes it to the PC itself.

## Isolated KOVIAN frontend ports

- KOVI AI: 5176
- KOVIAN Fitness: 5175
- KOVIAN Finance: 5174

These ports prevent frontend collisions when the three products are run together.

## Online-first QA

Hosted deployments, public healthchecks, HTTP/API behavior and runtime logs are the primary validation evidence. Use local development only as an auxiliary diagnostic environment. Browser/Opera QA should be used selectively and in batched sessions because browser usage is a limited resource.

For the current cross-chat state and deployment blockers, read `docs/KOVIAN_ECOSYSTEM_HANDOFF.md`.
