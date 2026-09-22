# KOVIAN Plugin / Connector Matrix

This matrix classifies connected ChatGPT connectors as operational tools or product integration candidates.

## Connected and directly useful
- Remote Desktop Commander: workstation execution, tests, builds, logs and local integration validation.
- GitHub: source control, repository inspection, governed branches, commits, PRs and checks.
- Supabase: KOVI persistence/control-plane database.

## Already represented in product architecture
- n8n: governed automation adapter with approval, idempotency and audit.
- Resend: Fitness transactional email adapter and provider routing.
- Docker: KOVI sandbox runtime; operator-controlled and disabled by default.

## Adapter candidates
- Hosting: Vercel, Render, Railway, Netlify, AppDeploy.
- Analytics: PostHog, Amplitude.
- Research/browser: Firecrawl, Exa, Parallel Search, Vercel Agent Browser.
- CRM/work management: HubSpot, Linear, Notion, Slack.
- Design/creative: Figma, Canva, Adobe/Adobe Express.
- Infrastructure/security: AWS, SentinelX, Malwarebytes, PrivacyHawk.

## Current connector observations
- Vercel: no connected teams observed.
- Railway: no connected projects observed.- AppDeploy: no connected apps observed.
- SentinelX: no connected hosts observed.
- Linear: no connected projects observed.
- Notion: no KOVIAN workspace search results observed.
- Render: workspace exists, but no service inventory was safely assumed.

## Architecture rule
Plugins are operator interfaces, not runtime dependencies. Product code uses provider-neutral adapters, integration grants, secret references, approval policy, idempotency and audit/evidence.

## Execution rule
Never execute GitHub Actions for KOVIAN validation. Use local execution, GitHub inspection and connected deployment providers only when a concrete project/service is available.

## Security
Credentials never enter prompts, source control, ordinary logs or model context. High-impact external writes require explicit project/workspace scope and governed approval.
