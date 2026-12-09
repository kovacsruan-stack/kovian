# ADR-002: KOVI as Commercial Project Builder

## Status
Accepted

## Decision

KOVI AI is the central commercial software-building platform of KOVIAN. KOVI DEV is its governed engineering engine.

## Consequences

KOVI must evolve from task-centric development automation toward a first-class Project lifecycle. The platform must support requirements, architecture, implementation, verification, deployment, delivery and maintenance.

GitHub is an implementation boundary, not the product model. A Project must remain the primary business and engineering abstraction.

Human approvals remain required for high-impact actions. KOVI may automate routine engineering work inside bounded environments but must retain auditability, isolation, rollback and explicit production gates.

Reusable blueprints and components are strategic capabilities because they allow commercial delivery to scale without sacrificing governance.
