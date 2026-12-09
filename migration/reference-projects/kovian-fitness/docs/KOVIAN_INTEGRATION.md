# KOVIAN Integration

KOVIAN Fitness remains the source of truth for fitness-domain facts.

## Identity
Fitness consumes the canonical ecosystem subject identifier while retaining ownership of fitness-domain profile and authorization state.

## Analytics
Fitness may emit governed events using schema kovian.event.v1. Events are minimized, tenant-scoped and subject-scoped. Analytics never becomes the source of truth for fitness facts.

## KOVI AI
KOVI AI receives only the capabilities exposed by the signed domain contract. Mutations remain Fitness-owned and auditable.

## Deletion
Subject deletion must propagate to derived analytics records. Retention cleanup only removes records already marked deleted and older than the retention window.
