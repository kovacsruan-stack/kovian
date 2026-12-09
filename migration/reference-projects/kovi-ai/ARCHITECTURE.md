# KOVI AI Architecture

KOVI AI is the intelligence layer of the KOVIAN ecosystem. KOVIAN Fitness, KOVIAN Finance and KOVIAN Business remain domain owners; KOVI AI coordinates intelligence and approved actions.

## Runtime flow

Client
  -> KOVI AI HTTP API
  -> Authentication
  -> Workspace membership / RBAC
  -> Orchestrator
  -> Provider Router
  -> Typed Tool Registry
  -> Tool Executor
  -> Memory / RAG
  -> Usage / Cost / Audit
  -> Response

## Provider boundary

The core depends only on KoviModel. Provider-specific HTTP formats remain inside adapters.

Provider selection is configuration-driven:

- KOVI_FREE_ONLY=true excludes OpenAI from automatic selection.
- KOVI_PROVIDER_ORDER controls fallback priority.
- KOVI_LOCAL_BASE_URL enables a local OpenAI-compatible provider.
- Circuit breaking and telemetry remain provider-neutral.

The ecosystem can therefore start with free-capable cloud tiers or local inference and add paid providers later without changing domain logic.

## Security boundaries

1. The model is never trusted for authorization.
2. A model tool call is only an intent; ToolExecutor is the execution boundary.
3. Every tool input is validated before execution.
4. Workspace membership is verified before a request gets a KOVI context.
5. Tool executions are persisted for auditability.
6. Secrets are server-only.
7. The Supabase service-role key is never sent to clients.
8. Provider-specific payloads remain behind adapters.
9. Sensitive mutations require an explicit confirmation token.
10. Provider choice never changes authorization or workspace isolation.

## Current production-hardening surface

- Multi-provider fallback and circuit breaker
- Provider telemetry and cost tracking
- Rate limiting with token reservations
- Durable chat idempotency
- Memory and RAG lifecycle
- Audit logging
- Protected knowledge and observability endpoints

## Next macroblocks

- Idempotency for knowledge mutations
- Formal API platform: API keys, scopes, OpenAPI and webhooks
- Agent/task execution layer
- Automation engine
- Goals/planning layer
- Multimodal interfaces
- Developer SDKs


## Durable architecture memory

Canonical open-source reference registry: docs/KOVI_OPEN_SOURCE_REFERENCE_LEDGER.md

Critical architectural knowledge must be persisted in repository files and version history, never only in conversation context.
