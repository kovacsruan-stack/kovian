# KOVIAN Integration Hub

The Integration Hub is the vendor-neutral gateway between KOVI and external services.

## Goals
1. Give KOVI one stable interface for external services.
2. Keep provider credentials outside repositories and model context.
3. Make providers replaceable without changing domain logic.
4. Centralize permissions, confirmation, rate limits, retries, idempotency and audit.
5. Support direct APIs, MCP tools and n8n workflows through the same authorization layer.

## Runtime flow
KOVI Agent -> Execution Policy -> Integration Hub -> Provider Adapter -> API/MCP/Webhook -> normalized result -> Audit/Memory

## Provider adapter contract
Each adapter exposes provider identity, API version, capability catalog, required permission/scope, request schema, response normalization, health check, timeout/retry policy, idempotency behavior, webhook verification and audit metadata.

Adapters MUST NOT expose raw vendor credentials to agents.

## Capability classes
- development: GitHub
- data: Supabase
- deployment: Vercel
- infrastructure: Cloudflare
- intelligence: OpenRouter
- communication: Resend
- observability: Sentry
- analytics: PostHog
- billing: Stripe
- automation: n8n
- design: Figma and Canva

## Deployment model
The first implementation may run inside KOVI AI as an application service. The contract is independent so the hub can later become a dedicated KOVIAN platform service.

## Health
Health checks are non-mutating and return provider status, latency, configured capabilities and last successful check. Missing credentials are NOT_CONFIGURED, never fake healthy.

## Failure isolation
Typed errors: NOT_CONFIGURED, UNAUTHORIZED, FORBIDDEN, RATE_LIMITED, TIMEOUT, UNAVAILABLE, VALIDATION_ERROR, PROVIDER_ERROR.

## Governance
KOVI execution policy remains authoritative. A provider adapter cannot grant itself permissions. Factory workflows cannot deploy or charge a customer without the normal approval and audit path.
