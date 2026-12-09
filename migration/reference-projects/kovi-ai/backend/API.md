# Kovi-AI API

## Local startup

1. Copy `.env.example` to `.env` and set a random `JWT_SECRET` of at least 32 characters.
2. Configure `DATABASE_URL` for PostgreSQL.
3. From `backend/`, install `requirements.txt`, run `alembic upgrade head`, then start with `uvicorn app.main:app --reload`.
4. Open `/docs` for the interactive OpenAPI reference.

## Routes

- `GET /health` — liveness check.
- `POST /api/v1/auth/register` — create an account; password must be at least 12 characters.
- `POST /api/v1/auth/login` — obtain a 30-minute bearer token.
- `GET /api/v1/auth/me` — current account.
- `GET /api/v1/conversations` / `POST /api/v1/conversations` — list/create conversations.
- `GET /api/v1/conversations/{id}/messages` / `POST /api/v1/conversations/{id}/messages` — read/add messages.
- `GET /api/v1/conversations/tools` / `POST /api/v1/conversations/tools` — list/request tool authorization.
- `POST /api/v1/conversations/tools/{id}/approval` — approve/reject a pending request.

Send `Authorization: Bearer <token>` to protected endpoints. Tool requests are recorded and approved/rejected; this API does not execute tools yet.

## Migration safety

The initial migration creates missing tables. If a legacy table exists without required ownership columns, migration stops instead of guessing record ownership. Review and assign legacy data before retrying. Automatic destructive downgrades are disabled.

## Pre-release validation

Run these checks from `backend/` against a disposable PostgreSQL database before deploying:

1. `pytest -q` — run the backend test suite.
2. `alembic upgrade head` — verify migrations on an empty database and on a reviewed copy of any legacy schema.
3. Start the API and verify `GET /health`, registration, login, `GET /api/v1/auth/me`, and authorization failures without a token.
4. Set explicit production `CORS_ORIGINS` and a unique, high-entropy `JWT_SECRET`; never reuse development secrets.
5. Confirm tool approval endpoints only record decisions. Tool execution is not implemented by this API yet.

Do not treat a successful migration or liveness response as proof of production readiness. Full provider, authorization, concurrency, backup/restore and end-to-end validation remain release gates.
