# KOVIAN Platform

The platform is split into domain products and shared infrastructure.

## Shared layers

Core: identity, organization, permissions, configuration, audit and notifications.
Events: versioned event envelopes, outbox, consumers and idempotency.
Automation: trigger/condition/action workflows.
Gateway: single local entry point.
Observability: metrics and health.
Developer platform: Docker Compose, CLI, seed, backup, restore and tests.

## Local topology

Client -> Gateway -> Finance/Fitness
                    |
                    +-> PostgreSQL
                    +-> Redis
                    +-> Prometheus/Grafana

Domain services remain sources of truth. Shared infrastructure must not bypass domain authorization or mutate domain databases directly.
