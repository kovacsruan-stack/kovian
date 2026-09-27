# KOVIAN Social Media — Architecture

## Components

- **Frontend:** overview, channel connections, campaigns, content, reports, import center and settings.
- **Backend API:** tenant authorization, OAuth callbacks, import validation, metric normalization and report queries.
- **Connector adapters:** one adapter per provider; read-only scopes first.
- **Data model:** workspace, connected account, campaign, ad group, ad/creative, daily metric, organic post, import batch, insight and annotation.
- **Insight service:** summarizes observed changes and cites metric rows/date windows used.

## Data pipeline

1. User connects an account or uploads a CSV.
2. Validate file type, schema, currency, timezone, date range and duplicates.
3. Normalize provider-specific names into canonical metrics while retaining raw source fields.
4. Record provenance, import batch and sync timestamp.
5. Compute metrics with guarded denominators and explicit attribution metadata.
6. Present charts and AI explanations with source references.
7. Allow export and deletion.

## Data quality rules

- Idempotent imports using provider IDs and date dimensions.
- No silently inferred currency or attribution window.
- Missing values remain missing, not zero.
- Late-arriving data can be refreshed.
- Aggregates must not double-count campaign and ad-level totals.
- Cross-platform totals are only shown when currency and metric definitions are compatible.

## AI insight contract

Each insight contains: observation, comparison period, supporting metrics, plausible explanations labeled as hypotheses, confidence/limitations, and a suggested experiment. Do not claim causation from correlation. Never invent audience demographics, conversions or spend.

## Security

- Provider secrets are server-only.
- OAuth state/CSRF protection and strict redirect allowlists.
- Tenant-scoped queries and object-level authorization.
- Rate limits, import size limits, schema validation and audit events.
- Disconnect revokes tokens where provider supports it; delete stored tokens and user data according to retention policy.
