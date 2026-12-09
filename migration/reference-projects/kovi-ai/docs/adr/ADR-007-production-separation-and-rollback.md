# ADR-007: Production Separation and Rollback

## Status
Accepted

## Decision
KOVI separates development, preview, staging and production environments. Production operations require explicit release identity, approval and observable deployment state.

Rollback selects a known-good release; it does not permit arbitrary destructive mutation.

## Consequence
The Builder can automate routine engineering while keeping production change control, auditability and recovery explicit.
