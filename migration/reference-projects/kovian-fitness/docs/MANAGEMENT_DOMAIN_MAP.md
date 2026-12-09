# FitHub Management Domain Map

> **Fonte de continuidade:** `docs/PROJECT_EVOLUTION.md`. Toda evolução relevante do domínio de gestão deve ser registrada nesse documento.

## Existing FitHub capabilities reused

| Domain | Existing implementation | Decision |
|---|---|---|
| Authentication | `/api/v1/auth/*` | Keep |
| Students | `/api/v1/profile/client`, `/api/v1/profile/client/management` | Keep and extend |
| Student profile | `ClientProfile` | Single source of truth |
| Memberships | `/api/v1/memberships/*`, `Membership` | Keep as student enrollment/contract record |
| Payments | `/api/v1/payments/*`, `Payment` | Keep as financial transaction record |
| Training sessions | `/api/v1/sessions/*`, `TrainingSession` | Keep as concrete scheduled sessions |
| Attendance | `/api/v1/attendance/*`, `Attendance` | Keep |
| Waitlist | `/api/v1/sessions/{session-id}/waitlist` | Keep |
| Workouts | `/api/v1/workout-plans/*`, `WorkoutPlan`, `ClientWorkoutPlan` | Keep |
| Nutrition | `/api/v1/nutrition/*`, `MealPlan` | Keep |
| Assessments | `/api/v1/progress/*`, `BodyMeasurement` and progress entities | Keep |
| Analytics | `/api/v1/analytics/*` | Keep and feed management dashboard |
| Notifications | `/api/v1/notifications/*` | Keep |

## New management layer

### Commercial plans

`CommercialPlan` represents the commercial offer shown to a client before it becomes a `Membership`.

A membership remains the operational contract/enrollment record. This avoids replacing the existing membership lifecycle.

Endpoint surface:

- `GET /api/v1/management/plans`
- `POST /api/v1/management/plans`
- `PATCH /api/v1/management/plans/{id}/active`

### Recurring classes

`TrainingClass` represents a recurring class definition (weekday, start time, duration and capacity).

`TrainingSession` remains the concrete appointment/session generated or scheduled for a specific date/time.

Endpoint surface:

- `GET /api/v1/management/classes`
- `POST /api/v1/management/classes`
- `PATCH /api/v1/management/classes/{id}/active`
- `POST /api/v1/management/classes/{classId}/enrollments`
- `DELETE /api/v1/management/classes/{classId}/enrollments/{clientId}`
- `GET /api/v1/management/classes/{classId}/enrollments`

### Student 360

`GET /api/v1/students/{clientId}/360` aggregates the existing student graph without creating duplicate student, payment, workout, nutrition or assessment tables.

It exposes:

- personal profile
- active membership and membership history
- recent payments
- workout assignments
- recent nutrition plans
- latest body assessment
- total visits and last visit
- active recurring classes

## Frontend

- `/alunos` remains the student list.
- `/alunos/:clientId/360` is the management profile 360 view.
- Trainer registration remains intentionally hidden from public routes.
- Supported languages remain only `pt-BR` and `en`.

## Continuity rule

The management map defines the architectural relationships. The chronological implementation state belongs in `docs/PROJECT_EVOLUTION.md` and must be updated whenever a relevant change is committed.

## Product evolution

The FitHub domain is now organized around one Student 360 record:

`Student -> Commercial Plan -> Membership -> Class Enrollment -> Sessions -> Attendance -> Workout -> Nutrition -> Assessment -> Finance -> Notifications -> AI`

AI should consume these existing domains rather than create parallel student or plan records.
