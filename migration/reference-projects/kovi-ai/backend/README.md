# Kovi-AI backend

Python + FastAPI foundation for conversations, agent orchestration, tool permissions, and automation execution. Kovi-AI is not the source of truth for Fitness or Finance domain records.

## Local development

```bash
python -m venv .venv
# Activate the environment, then:
pip install -r requirements.txt
cp .env.example .env
uvicorn app.main:app --reload
```

- Health: `GET /health`
- API info: `GET /api/v1`
- OpenAPI: `/docs`
- Tests: `pytest`

## Implemented foundation

- Password hashing and signed access-token primitives; no login endpoint is exposed yet.

- FastAPI service and explicit environment-based CORS origins.
- Validated conversation and tool-approval request schemas.
- Tool policy primitive with default-deny authorization and approval gates for sensitive/destructive actions.
- Initial SQLAlchemy models for conversations, messages, and tool executions.
- Async SQLAlchemy session factory and PostgreSQL dependencies.
- Initial policy and schema tests.

## Before production

Authentication and per-user authorization, migrations, provider adapters, persistent conversation endpoints, rate limits, secrets management, audit events, retention controls, and end-to-end tests remain required. Tool execution must be sandboxed and must not run merely because a model requested it. Never commit secrets.

## Database migrations

The Alembic environment is configured, but an initial migration has not yet been generated or applied. After configuring `DATABASE_URL`, generate and review the first migration, then apply it:

```bash
alembic revision --autogenerate -m "initial schema"
alembic upgrade head
```

Review generated SQL carefully before applying it to any database containing real data.
