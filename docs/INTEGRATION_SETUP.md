# KOVIAN Integration Setup

Start with free tiers where available. Upgrade only when real usage requires it.

## Providers
Required first: GitHub, Supabase, Vercel, Cloudflare, OpenRouter.
Then: Resend, Sentry, PostHog, Stripe, n8n, Figma, Canva.

## Secret names
KOVIAN_GITHUB_TOKEN
SUPABASE_ACCESS_TOKEN
VERCEL_TOKEN
CLOUDFLARE_API_TOKEN
OPENROUTER_API_KEY
RESEND_API_KEY
SENTRY_AUTH_TOKEN
POSTHOG_API_KEY
STRIPE_SECRET_KEY
N8N_API_KEY
FIGMA_ACCESS_TOKEN
CANVA_ACCESS_TOKEN

## Rules
Secrets are stored only in deployment secret managers or environment configuration.
Use independent credentials for development, staging and production.
Never reuse production secrets in local development.

A provider is active only after credentials are present, health check succeeds, capability catalog is loaded, required scopes are verified and an audit event is emitted.

Minimum production controls: secret rotation, webhook signature validation, replay protection, idempotency, rate limits, bounded timeouts, structured audit, alerts and an emergency provider disable switch.
