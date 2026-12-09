# ADR-004: Governed Build and Release Lifecycle

## Status
Accepted

## Decision

Commercial builds follow:

PLAN -> APPROVE -> BUILD -> VERIFY -> REVIEW -> PREVIEW -> STAGE -> RELEASE -> DEPLOY -> OBSERVE -> DELIVER.

Build environments are separated from production. Production mutation is never an implicit consequence of code generation.

## Consequences

The platform needs durable evidence for each gate, rollback metadata, deployment identity, CI status, approval identity and project-scoped audit events.
