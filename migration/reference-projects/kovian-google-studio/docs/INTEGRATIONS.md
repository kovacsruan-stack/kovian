# KOVIAN integrations

This document is the canonical integration map for the KOVIAN ecosystem. External integrations are optional and fail closed until their credentials and environment are explicitly configured.

## Core integrations

| Integration | Role | Products | Activation |
|---|---|---|---|
| GitHub | source control, PRs, issues, automation | all | repository allowlist + token |
| Vercel | hosting, deployments, CDN, firewall, observability | all frontends | project/environment configuration |
| Supabase | Auth, PostgreSQL, Storage, Realtime, pgvector | KOVI + future domains | project URL + keys |
| PostHog | product analytics, feature flags, experiments | all | public project key + host |
| Resend | transactional email | Fitness, Finance, KOVI | API key + verified sender |
| Stripe | billing, checkout, subscriptions | Fitness, Finance | secret key + webhook signing secret |
| Slack | operational alerts | ecosystem | webhook/OAuth |
| Notion | documentation and knowledge | ecosystem | integration token |
| Figma | design system and product design | ecosystem | Figma workspace integration |
| Canva | marketing and communication assets | Fitness + ecosystem | Canva workspace integration |
| Browser QA | real browser smoke/e2e verification | all frontends | local/preview URL |
| OpenAI Platform | optional model/API capability | KOVI | API key |
| Vercel AI SDK/Gateway | AI routing, streaming, tools, failover | KOVI | provider configuration |
| Vercel Queues | durable async processing | KOVI + future domains | Vercel project configuration |
| Vercel Sandbox | isolated execution | KOVI DEV | explicit development enablement |
| Vercel Firewall | WAF, rate limiting, bot/security controls | all public APIs | Vercel project configuration |
| OpenTelemetry | traces/metrics/logs | all backends | OTLP endpoint/exporter |

## Rules

1. Credentials never live in Git.
2. Integrations are disabled by default unless required by an existing production flow.
3. Domain products remain sources of truth; KOVI remains the generative intelligence/orchestration layer.
4. External side effects require explicit authorization and, where applicable, confirmation.
5. Provisioning paid infrastructure requires a separate human-approved deployment step.
6. Each integration must have a health/readiness check before production activation.

## Activation model

`declared -> configured -> reachable -> verified -> enabled`

The control plane should report the current state per environment rather than treating the presence of an environment variable as proof that an integration works.
