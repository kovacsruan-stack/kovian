# KOVI Runtime Architecture

KOVI AI is the intelligence and orchestration layer of KOVIAN.

## Runtime layers
- Agents: specialized operating modes.
- Tools: governed capabilities exposed to agents.
- Memory/Knowledge: scoped context and retrieval.
- Events: versioned domain and runtime signals.
- Jobs: asynchronous work.
- Approval: human authorization for risky actions.
- Integrations: external execution boundary.
- n8n: replaceable workflow executor for external integrations.

## n8n boundary
KOVI AI calls the KOVI Integration Runtime. The runtime validates workspace/user scope, operation policy, approval and idempotency before invoking an n8n webhook.

n8n must not become the source of truth for Fitness, Finance or other domain state.

## Risk policy
LOW reads can execute automatically when authorized.
MEDIUM actions may require policy-specific confirmation.
HIGH and CRITICAL external writes require explicit approval.

## Required controls
- workspace isolation
- least-privilege scopes
- idempotency keys
- correlation/request IDs
- audit trail
- bounded timeouts
- no direct domain database access
