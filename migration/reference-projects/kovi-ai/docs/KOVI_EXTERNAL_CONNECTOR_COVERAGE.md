# KOVI External Connector Coverage

KOVI uses provider-neutral integration boundaries. Installed connectors expand the operator surface without coupling the intelligence core to a vendor.

## Tier 1 — development
GitHub, Remote Desktop Commander, Docker, Supabase.

## Tier 2 — delivery
Vercel, Render, Railway, Netlify, AppDeploy.

## Tier 3 — product operations
Resend, PostHog, Amplitude, HubSpot, Slack, Outlook/Mailopoly, Stripe where the domain explicitly requires payment execution.

## Tier 4 — research and automation
Firecrawl, Exa, Parallel Search, n8n, browser automation.

## Tier 5 — design and platform operations
Figma, Canva, Adobe, AWS, SentinelX, Malwarebytes, PrivacyHawk, Notion, Linear.

## Governance
Every provider follows:
DISCOVER -> CONNECT -> CONFIGURE -> TEST -> APPROVE -> ENABLE -> USE -> ROTATE -> DISABLE -> REVOKE.

Project grants must restrict scope, capabilities and operations. Production writes require approval according to integration risk.
## Current state
GitHub, Supabase and local workstation access are operationally connected. Other providers remain optional until a concrete project, credential or hosted resource is verified.

## No vendor leakage
KOVI orchestration sees normalized capabilities. Provider credentials and implementation details remain inside adapters.

## Validation
Connector health is evidence-based. A plugin being installed in ChatGPT does not mean a production account, service, project or credential exists.
