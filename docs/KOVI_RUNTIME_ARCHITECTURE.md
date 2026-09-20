# KOVI runtime architecture

KOVI AI is the intelligence and orchestration layer of KOVIAN.

The runtime now separates:

- Agents: specialized operating profiles.
- Tools: typed capabilities with permissions.
- Memory and knowledge: governed context.
- Jobs: durable background execution.
- Events: versioned orchestration signals.
- Approvals: explicit control for high-risk actions.
- Integrations: external connectivity.
- n8n: replaceable external workflow executor.
- Audit/observability: execution trace and governance.

Boundary:

```
KOVIAN Core -> governance/contracts
KOVI AI -> reasoning/agents/tools/orchestration
Domains -> source of truth and domain invariants
n8n -> external workflow execution
```

n8n must never become the database or domain mutation authority for Finance/Fitness.
