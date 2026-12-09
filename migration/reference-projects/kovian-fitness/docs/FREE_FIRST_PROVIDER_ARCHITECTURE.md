# KOVIAN Fitness - Free-First Provider Strategy

## Provider boundaries

The fitness domain owns business rules and data. External providers are infrastructure adapters and are never authorization authorities.

### AI

KOVI AI is the preferred gateway when enabled. Direct OpenAI remains available as an adapter for controlled fallback and future upgrades.

### Email

`EmailProviderRouter` selects the configured provider. SMTP is the default and requires no architectural dependency on Resend. Resend is available as an optional low-cost provider through environment configuration.

### Analytics

Fitness analytics events remain durable in the domain database. PostHog should be treated as an optional telemetry sink, never as the source of truth.

### Storage

The existing storage service remains the domain boundary for S3-compatible providers such as Cloudflare R2. Credentials and presigned URL rules stay server-side.

## Upgrade rule

Changing a provider must not require changing controllers, authorization rules, tenant isolation or core domain services.

## Current environment variables

- `EMAIL_PROVIDER=SMTP|RESEND`
- `RESEND_API_KEY`
- `RESEND_FROM`

The default remains SMTP so local development and existing deployments are not forced to configure an external provider.
