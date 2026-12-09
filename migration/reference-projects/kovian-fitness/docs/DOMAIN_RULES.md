# Team RK — Domain Rules

## Authorization
- ADMIN has global administrative access.
- TRAINER access to client operational data requires an operational relationship.
- CLIENT can access only their own client-facing resources.
- Resource ownership must be enforced by backend services, not only by UI visibility.

## Calendar
- A class has a capacity and schedule.
- Recurrence generates sessions only on configured weekdays and interval weeks.
- A generated session must not be duplicated for the same class and start time.
- Enrollment must validate class state and capacity.

## Student lifecycle
- Registration approval is distinct from active access.
- Minor students require responsible-party data where applicable.
- Market determines currency and plan availability.
- Group/modality classification must not replace the commercial plan relationship.

## Commercial flow
Plan → Contract → Membership → Class Enrollment → Sessions → Attendance.

## Replacements
- Replacement credits are created only according to the configured cancellation/absence policy.
- Credits have a validity period.
- Redeeming a credit must validate eligibility and capacity atomically.

## Finance
- Financial records must remain linked to the membership/contract that originated them.
- Payment state is authoritative in the backend.

## Production
- Do not expose passwords or secrets in logs.
- Do not enable automatic schema mutation in production until the existing database is reconciled with migrations.
