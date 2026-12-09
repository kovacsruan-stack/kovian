# KOVI Commercial Builder Status

## Control plane now persisted

The project-builder control plane includes:

- commercial project lifecycle and requirements;
- specifications, architecture and implementation plans;
- project-scoped integration grants;
- execution runs and isolated workspace records;
- sandbox policies and sessions;
- release gates and deployment records;
- project evidence and cost ledger;
- specialist-agent assignments and orchestration runs;
- pricing quotes and estimate-vs-actual outcomes;
- delivery-package assembly.

## Remaining implementation gap

The most important remaining gap is the **runtime adapter** that turns a persisted sandbox session into a real isolated execution environment. That adapter must be implemented with process isolation, resource limits, network policy, artifact capture and rollback-aware release promotion.

The same rule applies to provider adapters: persistence of an integration grant is not equivalent to a live provider connection.

## Target product

KOVI AI is the commercial project builder. KOVI DEV is its governed engineering engine. The platform should be able to take a client briefing through architecture, implementation, verification, deployment and delivery while retaining evidence, cost, approvals and rollback paths.
