# KOVIAN Social Media

KOVIAN Social Media is the analytics and campaign workspace for social channels and paid advertising. It should serve both Ruan's personal-trainer business and future KOVIAN product marketing, with separate workspaces and data boundaries.

## MVP goals

- Connect accounts only through official provider authorization.
- Unified dashboard for organic content and paid campaigns.
- Track spend, reach, impressions, clicks, CTR, CPC, CPM, leads, cost per lead, conversions and ROAS when source data supports them.
- Compare date ranges, campaigns, channels, creatives and audiences.
- Content calendar and post-performance analysis.
- Campaign annotations for budget, creative, audience and offer changes.
- AI-generated summaries, anomaly explanations and test ideas grounded in imported metrics.
- CSV import/export for a free-first path when direct API access is unavailable.
- Portuguese (Brazil) interface, mobile-first.

## Integrations

Prioritize Meta Ads/Instagram, then Google Ads and TikTok Ads based on access and API eligibility. Use official APIs and user-authorized permissions only. API availability, review requirements and account eligibility may limit data access.

Do not scrape private dashboards, bypass platform restrictions, collect passwords, or promise access to metrics that a provider does not expose.

## Metrics and definitions

Every metric must show its source, attribution window, currency, timezone and reporting period where available. Do not compare metrics with incompatible attribution settings without warning. Distinguish platform-reported conversions from independently verified sales.

- CTR = clicks / impressions.
- CPC = spend / clicks.
- CPM = spend / impressions × 1,000.
- CPL = spend / leads.
- ROAS = attributed conversion value / ad spend.

Handle zero denominators, missing data, currency conversion and partial reporting explicitly.

## Security and privacy

- OAuth/token exchange only on backend; encrypt tokens at rest where supported.
- Request minimum scopes and offer disconnect/delete.
- Separate client/business workspaces and enforce tenant-level access.
- Do not store ad account credentials.
- Keep raw imports and derived reports scoped to the connected workspace.
- AI insights must be traceable to the data and avoid inventing causal explanations.
- Never change budgets, pause campaigns, publish posts or modify ads automatically in MVP.

## Delivery phases

1. CSV-based analytics prototype with sample data clearly labeled.
2. Meta/Instagram read-only integration, subject to API access and review.
3. Google Ads and TikTok Ads connectors.
4. AI insight summaries, anomaly detection and experiment log.
5. Optional campaign actions only after a separate approval workflow.

## Free-first approach

Start with CSV import and user-provided exports, then add official API connectors. Hosting, API access and AI usage may have quotas or costs; show limits and never assume all provider APIs are free.

## Acceptance criteria

- Dashboard never mixes workspaces.
- Every chart/table identifies period, currency and source.
- Metrics can be traced to raw data.
- Empty, partial and stale data are clearly labeled.
- No campaign mutation occurs in MVP.
- User can disconnect providers and delete imported data.
