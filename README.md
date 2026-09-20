# KOVIAN

Technology ecosystem control plane.

**Tagline:** Technology forged for human performance.

KOVIAN is the central repository for the KOVIAN ecosystem. It does not replace product repositories or KOVI AI. It defines how the ecosystem is organized, versioned, integrated, governed and delivered.

## Ecosystem

- KOVI AI — intelligence, orchestration, agent runtime and development automation
- KOVIAN Fitness — fitness domain product and source of truth
- KOVIAN Finance — financial domain product and source of truth
- KOVIAN Business — business operations and CRM
- KOVIAN Analytics — cross-domain analytics and BI
- KOVIAN Marketplace — ecosystem commerce and partner surface

## Central role

This repository is the ecosystem control plane for product/repository registry, architecture and dependency maps, shared contracts, product capabilities and compatibility, environment topology, cross-product release coordination, Factory references, governance, and completion checkpoints.

KOVI AI remains the generative intelligence and orchestration layer. Domain products remain the sources of truth for their own domain facts.

## Canonical repositories

| Product | Repository | Role |
|---|---|---|
| KOVIAN | kovacsruan-stack/kovian | Ecosystem control plane |
| KOVI AI | kovacsruan-stack/kovi-ai | Intelligence/orchestration |
| KOVIAN Fitness | kovacsruan-stack/kovian-fitness | Fitness domain |
| KOVIAN Finance | kovacsruan-stack/kovian-finance | Finance domain |

## Integration Hub

The Integration Hub is the vendor-neutral control-plane for external providers. Provider credentials remain outside Git and model context. KOVI AI consumes normalized provider capabilities through API/MCP/n8n boundaries while execution policy, confirmation, audit, idempotency and health remain centralized.

Registered providers: GitHub, Supabase, Vercel, Cloudflare, OpenRouter, Resend, Sentry, PostHog, Stripe, n8n, Figma and Canva.

See `docs/KOVIAN_INTEGRATION_HUB.md`, `docs/INTEGRATION_SETUP.md` and `registry/services.yaml`.
