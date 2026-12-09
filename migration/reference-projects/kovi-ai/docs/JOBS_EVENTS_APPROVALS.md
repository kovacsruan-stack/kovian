# KOVI execution governance

## Jobs

Long-running work uses `KoviJobService` and persists job state in `kovi.jobs`. Jobs are scoped to workspace and user, carry correlation/request IDs and recover queued work after restart.

## Events

`KoviEventBus` provides versioned in-process events with workspace, actor and correlation metadata. Domain systems remain responsible for durable domain events; this bus is orchestration infrastructure, not a replacement for domain outbox systems.

## Approvals

High-risk external operations require explicit approval. Approval state is scoped to workspace and user and expires. Execution must present the matching approval identifier.

## Observability

Integration executions are written to the existing KOVI audit log with operation, execution ID and success/failure metadata. Provider credentials are never written to audit payloads.