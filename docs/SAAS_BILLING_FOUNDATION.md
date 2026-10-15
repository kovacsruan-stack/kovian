# KOVIAN SaaS billing foundation

## Scope of migration V15

The platform billing domain is separate from the operational ledger each tenant uses to run its own business. V15 introduces a versioned plan catalog, tenant subscriptions, subscription invoices, and a provider event inbox. It seeds only a zero-price `FREE` plan; it does not invent paid pricing or activate a paid subscription.

## API currently implemented

- `GET /api/tenants/{tenantSlug}/saas-billing/plans` returns the latest active version of each plan for a verified tenant member.
- `GET /api/tenants/{tenantSlug}/saas-billing/subscription` returns the current subscription, if any.
- `DELETE /api/tenants/{tenantSlug}/saas-billing/subscription` cancels a free subscription locally or requests cancellation of a Mercado Pago subscription and updates local state after provider confirmation.
- `POST /api/tenants/{tenantSlug}/saas-billing/subscription` allows only `OWNER`/`ADMIN` to activate a zero-price plan. It locks the tenant row, uses an idempotency key, and audits the state change.
- `POST /api/tenants/{tenantSlug}/saas-billing/checkout` creates a Mercado Pago preapproval checkout for active paid BRL monthly/yearly plans. Only verified-email `OWNER`/`ADMIN` members can start checkout. Repeated requests are idempotent and can resume an existing pending checkout.

## Data model and invariants

- `saas_plans`: versioned plan definitions and JSON entitlement metadata.
- `saas_subscriptions`: one non-cancelled subscription per tenant, unique provider subscription IDs, and request idempotency metadata.
- `saas_invoices`: platform subscription invoices, separate from `finance_documents`; composite `(tenant_id, subscription_id)` foreign key prevents cross-tenant invoice linkage.
- `saas_payment_events`: unique provider event IDs and signature-verification state. Database checks prohibit VERIFIED/PROCESSED events unless `signature_verified=true`.
- Subscription changes are audited in the tenant audit stream. Team-seat limits and the advanced trial-balance report entitlement are enforced in the API. Unit limits, AI allowances, automation tiers, and other plan-specific capabilities remain unimplemented gates.

## Remaining production gaps

Mercado Pago checkout and a signed webhook endpoint are implemented in the API, including provider-side payment lookup, amount/currency matching, idempotent event storage, invoice records, and subscription activation only after an approved payment. Preapproval cancellation/pause notifications update subscription state. This is not yet production-certified: provider sandbox tests, refunds/chargebacks, retry/dunning policy, tax/legal invoices, remaining entitlement gates, reconciliation jobs, alerting, and operational recovery still need validation. Never set `signature_verified=true` from an untrusted client payload.

## Release gates

1. Approve final commercial plan names, pricing, billing intervals, tax/legal wording and entitlement limits.
2. Configure Mercado Pago test credentials and register the signed webhook endpoint.
3. Run provider sandbox tests for successful, declined, delayed, out-of-order, forged, replayed and cross-tenant events against PostgreSQL.
4. Enforce entitlements server-side without relying on frontend feature flags.
5. Add refund/chargeback handling, retry/dunning policy, reconciliation, alerts and operational recovery.
6. Verify invoice/receipt and Brazilian tax requirements with qualified accounting/legal guidance before production.


## Next implementation pass

- Keep live provider checkout unavailable unless server-side credentials, signed webhooks, provider sandbox checks, monitoring, and operational recovery are configured and verified.

## Mercado Pago configuration

Set these variables only in the API/server environment (never in Vite or any browser bundle):

- `KOVIAN_BILLING_MERCADOPAGO_ACCESS_TOKEN`: Mercado Pago access token. Use test credentials first.
- `KOVIAN_BILLING_MERCADOPAGO_WEBHOOK_SECRET`: signing secret configured for the webhook in Mercado Pago.
- `KOVIAN_BILLING_RETURN_URL`: absolute HTTPS URL in the KOVIAN app that Mercado Pago returns the user to (for example, the app root). HTTP is accepted only for localhost development.

Configure the provider notification URL as:

`https://YOUR_API_HOST/api/tenants/provider/saas-billing/webhook`

Subscribe to payment notifications and subscription preapproval notifications. The endpoint ignores the tenant slug for tenant selection; the signed notification and provider-fetched payment/subscription determine the actual tenant. Keep the signing secret private. The webhook checks the HMAC signature and timestamp, fetches payment data directly from Mercado Pago, verifies amount/currency against the subscription plan, and records a paid invoice idempotently.

## Draft plan catalog and launch gate

Migration V18 adds inactive draft plans (Essencial R$ 49,90/month, Pro R$ 99,90/month, Business R$ 199,90/month) as editable proposals only. They are deliberately inactive and cannot be purchased until the business approves the actual prices, entitlements, support scope and terms. These values are not a pricing recommendation or a promise of final pricing.

After commercial approval, activate only the chosen plan versions through a reviewed database change. Never activate every draft by default. Before live sales, run sandbox tests for successful, declined, delayed and duplicated payments; canceled/paused subscriptions; forged/stale signatures; wrong amount/currency; webhook retries; and cross-tenant attempts. Verify invoice/tax requirements and monitoring before production credentials are enabled.

## Current implementation boundaries

The API stores checkout state as a pending `PENDING` subscription because the current schema has no separate checkout-session entity. The hosted checkout URL is fetched back from Mercado Pago when an authorized administrator resumes checkout; the URL itself is not considered evidence of payment. Team seats and advanced-report access have server-side gates, but other plan limits and feature entitlements still require implementation and tests before paid plan limits can be advertised.


## Validation update — 2026-10-14

A fresh PostgreSQL 16 database applied Flyway migrations V1–V22 successfully. mvnw clean verify passed with 126 tests, including 33 database-backed integration tests. This validates the schema and the current API test suite, not the Mercado Pago sandbox or production payment operations. Paid plan records remain inactive; no production database was changed.
