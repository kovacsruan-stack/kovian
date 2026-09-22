# KOVIAN Free-First Provider Architecture

## Objective

KOVIAN starts with free or low-cost tiers and local-capable providers while keeping provider-specific concerns behind adapters.

## Canonical boundaries

- KOVIAN Core owns cross-product contracts, identity, governance and compatibility.
- KOVI AI owns model routing, tool execution, memory, RAG and AI observability.
- KOVIAN Fitness owns fitness facts and professional workflows.
- KOVIAN Finance owns financial facts and financial workflows.

## Provider strategy

- AI: free-capable provider order first; paid OpenAI is an explicit future upgrade.
- Email: SMTP remains the default; Resend is an optional provider selected by configuration.
- Analytics: domain events remain durable locally; PostHog can be added as an external analytics sink without becoming the source of truth.
- Storage: Supabase/S3-compatible storage remains behind domain services.
- Deployment: Vercel/Railway/Supabase free tiers are preferred until usage requires an upgrade.

## Rules

1. Domain logic must not depend directly on a vendor SDK.
2. Providers are selected through configuration or an application port.
3. Secrets stay server-side and never enter client payloads.
4. Provider failure must not silently bypass authorization or tenant isolation.
5. Paid providers are additive upgrades, not architectural rewrites.
6. Every external mutation must remain auditable and idempotent where applicable.

## Upgrade path

The first paid upgrade should be driven by measured usage, reliability or compliance requirements rather than by architecture assumptions.
