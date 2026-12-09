# KOVIAN Fitness — Remaining Implementation Scope

## Active implementation before final validation

- Close remaining trainer approval/RBAC edge cases and lifecycle administration.
- Finish communication, notification and scheduling edge cases.
- Finish fitness finance lifecycle and KOVIAN Finance event contracts.
- Recover benchmark-level Movement Intelligence: camera consent, pose adapter, deterministic rep/ROM signals and governed technique feedback. See docs/MOVEMENT_INTELLIGENCE_SPEC.md.
- Finish file/document lifecycle, retention and deletion operations.
- Finish dashboard completeness across owner, trainer and student views.
- Finish final KOVIAN design-system cleanup and removal of legacy identity references.
- Keep Movement Intelligence optional: Workout Player must remain fully usable when camera/pose runtime is unavailable.
- Finish production storage lifecycle, backup and disaster-recovery automation.
- Finish privacy access/export/correction/deletion workflows.
- Finish operational dashboards, alerts and runbooks.
- Finish production deployment and rollback configuration.

## Explicitly deferred
Unit, integration, E2E, performance, penetration and release smoke testing are intentionally deferred until the implementation scope is closed.
