# KOVIAN Fitness backend

Python + FastAPI backend for Studio operations. Fitness owns student profiles, plans, appointments, attendance, training plans, and assessments. Scheduling is a core domain, not just a calendar interface.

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

- Timezone-aware booking interval validation.
- Conflict detection for trainer and room overlaps; cancelled bookings do not block slots.
- Capacity rule helper and validated appointment/attendance request schemas.
- Initial SQLAlchemy models for students, training plans, appointments, and attendance.
- Async SQLAlchemy session factory, PostgreSQL dependencies, and initial tests.

## Required before production

The current rules are domain primitives, not yet a complete reservation service. Add database migrations, authenticated endpoints, transaction-safe capacity enforcement, recurring schedules, plan entitlements, waitlists, rescheduling/cancellation history, attendance workflows, notifications, and end-to-end tests. Enforce conflicts in a transaction to prevent concurrent double-booking.

## Database migrations

The Alembic environment is configured, but an initial migration has not yet been generated or applied. After configuring `DATABASE_URL`, generate and review the first migration, then apply it:

```bash
alembic revision --autogenerate -m "initial schema"
alembic upgrade head
```

Review generated SQL carefully before applying it to any database containing real data.
