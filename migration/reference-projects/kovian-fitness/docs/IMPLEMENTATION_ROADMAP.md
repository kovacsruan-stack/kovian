# Team RK — Implementation Roadmap

## Objective
Consolidate the product around Calendar, Students, Plans, Training, Nutrition, Finance, Communication, AI and Administration while keeping domain rules in the backend.

## Blocks
1. Calendar: classes, recurrence, capacity, sessions, attendance, cancellations, replacements and waitlist.
2. Students: approval lifecycle, minor/responsible, market, group and Student 360.
3. Plans: pricing, frequency, market, modality, contract and replacement policies.
4. Enrollment: Plan → Contract → Membership → Class Enrollment.
5. Finance: charges/payments linked to membership and contract.
6. Security: ADMIN/TRAINER/CLIENT authorization and trainer isolation.
7. Communication: onboarding, password setup/reset and operational notifications.
8. Performance: pagination, N+1 review, indexes and transactional boundaries.
9. Audit: immutable operational audit trail for sensitive changes.
10. Production: PostgreSQL integrity, migrations reconciliation, health, observability and Render.
11. Tests: authorization, enrollment, recurrence, attendance, finance and critical HTTP flows.
12. UX: hide technical identifiers, provide clear labels, states and actionable dashboard cards.

## Safety rule for production database
Flyway must remain disabled until the live database schema/history has been inspected and reconciled with the versioned migrations. No destructive migration is authorized as part of this roadmap.
