# KOVIAN Fitness API

## Local startup

1. Copy `.env.example` to `.env` and set a random `JWT_SECRET` of at least 32 characters.
2. Configure `DATABASE_URL` for PostgreSQL.
3. From `backend/`, install `requirements.txt`, run `alembic upgrade head`, then start with `uvicorn app.main:app --reload`.
4. Open `/docs` for the interactive OpenAPI reference.

## Routes

- `GET /health` — liveness check.
- `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me` — account access.
- `GET /api/v1/students` — list/search/filter the authenticated trainer's students.
- `POST /api/v1/students` — create a student.
- `GET /api/v1/students/{id}`, `PATCH /api/v1/students/{id}` — read/update a student.
- `GET /api/v1/training-plans`, `POST /api/v1/training-plans` — list/create plans.
- `PATCH /api/v1/training-plans/{id}/deactivate` — deactivate a plan.
- `GET /api/v1/group-sessions`, `POST /api/v1/group-sessions` — list/create group sessions.
- `POST /api/v1/group-sessions/{id}/enroll` — enroll an owned, active student.
- `DELETE /api/v1/group-sessions/{id}/enrollments/{student_id}` — cancel enrollment.

Protected routes require `Authorization: Bearer <token>`. Student and session records are scoped to the authenticated account. Enrollment capacity checks are application-level; high-concurrency production use should add database locking/constraints.

## Migration safety

The initial migration creates missing tables. If a legacy table exists without required ownership columns, migration stops instead of guessing record ownership. Review and assign legacy data before retrying. Automatic destructive downgrades are disabled.

## Pre-release validation

Run these checks from `backend/` against a disposable PostgreSQL database before deploying:

1. `pytest -q` — run the backend test suite.
2. `alembic upgrade head` — verify migrations on an empty database and on a reviewed copy of any legacy schema.
3. Start the API and verify `GET /health`, registration, login, `GET /api/v1/auth/me`, and authorization failures without a token.
4. Set explicit production `CORS_ORIGINS` and a unique, high-entropy `JWT_SECRET`; never reuse development secrets.
5. Load-test simultaneous enrollment attempts against a session near capacity. Application-level capacity checks alone do not guarantee concurrency-safe capacity enforcement.

Do not treat a successful migration or liveness response as proof of production readiness. Browser flows, tenant isolation, concurrency, privacy, backup/restore and end-to-end validation remain release gates.
