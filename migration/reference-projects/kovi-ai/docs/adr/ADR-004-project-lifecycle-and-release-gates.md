# ADR-004: Project Lifecycle and Release Gates

## Status
Accepted

## Decision
Commercial projects are first-class KOVI resources with an explicit lifecycle:

DISCOVERY -> SPECIFICATION -> PLANNING -> APPROVAL -> BUILDING -> VERIFYING -> PREVIEW -> STAGING -> RELEASED -> PRODUCTION -> MAINTENANCE.

Build, verification, release and production deployment are separate capabilities.

## Rules
- A project must exist before durable development work is attached to it.
- Production deployment is never implied by a successful build.
- Releases are immutable version records once deployed.
- Rollback is represented as a governed release operation, not an ad-hoc Git reset.
- Every lifecycle transition produces project evidence/audit events.
- Concurrent transitions must fail closed rather than overwrite a newer state.

## Consequence
KOVI can coordinate long-running commercial delivery without collapsing planning, coding and production operations into a single privileged action.
