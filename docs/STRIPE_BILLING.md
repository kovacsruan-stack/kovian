# Stripe Billing — KOVIAN

## Status and safety

The repository now contains an initial server-side Stripe Billing foundation. It is **not yet approved for live sales**. KOVIAN_STRIPE_LIVE_BILLING_ENABLED defaults to false, and checkout requests using an sk_live_ secret are rejected until a deliberate release change. Use Stripe test-mode credentials and a test webhook secret for validation.

The Stripe account catalog currently has three products and 24 recurring prices. Lookup keys are stable identifiers, resolved by the backend instead of accepting a client-supplied Price ID:

- kovian_starter_{brl|eur|usd|cad}_{month|year}
- kovian_professional_{brl|eur|usd|cad}_{month|year}
- kovian_business_{brl|eur|usd|cad}_{month|year}

## API surface

All tenant-scoped routes require a validated OIDC bearer token and an active membership in the selected workspace. Checkout and the Customer Portal require OWNER or ADMIN.

- POST /api/tenants/{tenantSlug}/billing/checkout — body: { "plan": "STARTER|PRO|BUSINESS", "currency": "BRL|EUR|USD|CAD", "interval": "month|year", "email": "optional" }. Returns a hosted Checkout URL.
- GET /api/tenants/{tenantSlug}/billing — returns the subscription status for the authenticated workspace.
- POST /api/tenants/{tenantSlug}/billing/portal — creates a Stripe Customer Portal session.
- POST /api/tenants/{tenantSlug}/billing/webhook — webhook endpoint; Stripe signature is verified with a five-minute timestamp tolerance. Configure a stable placeholder tenant slug in the webhook URL because this endpoint does not resolve a workspace from the path.

The webhook consumes Checkout completion, subscription lifecycle, and invoice paid/failed events. Event IDs are stored for replay deduplication. The browser redirect is never treated as proof of payment.

## Required environment variables

- STRIPE_SECRET_KEY: sk_test_... during validation.
- STRIPE_WEBHOOK_SECRET: endpoint secret from Stripe Workbench/webhooks for the exact configured URL.
- KOVIAN_STRIPE_LIVE_BILLING_ENABLED=false: keep disabled until billing acceptance and tax/legal review are complete.
- KOVIAN_BILLING_SUCCESS_URL, KOVIAN_BILLING_CANCEL_URL, KOVIAN_BILLING_PORTAL_RETURN_URL: absolute HTTPS URLs.
- KOVIAN_OIDC_ISSUER_URI and KOVIAN_API_AUDIENCE: real provider configuration; the API remains fail-closed when OIDC is not configured.

## Before production

1. Run mvn verify and the frontend npm run check against the branch, then inspect all GitHub Actions jobs.
2. Add integration tests for valid/invalid webhook signatures, replay/idempotency, out-of-order events, subscription status changes, cross-tenant authorization, and database migrations.
3. Confirm that entitlements in the application are enforced from server-side subscription state, including grace periods, past-due handling, cancellation, and refunds. The current API reports billing state but does not yet gate every application feature by plan.
4. Configure Stripe Tax only after confirming tax registrations, tax behavior (inclusive/exclusive), invoice wording, and country-specific obligations. Product prices currently use Stripe's unspecified tax behavior.
5. Test checkout, renewal, failure, cancellation, and Customer Portal in Stripe test mode. Do not switch the live-billing guard on until explicit release approval.

## Known implementation limits

This is a first integration layer, not a completed payment subsystem. Webhook processing now uses subscription metadata to associate subscription lifecycle events with a tenant when those events arrive before checkout.session.completed, with provider-ID fallback for older subscriptions. Transactional event claiming is implemented, but stale-event ordering/reconciliation, checkout-creation idempotency, and entitlement enforcement still need integration tests and follow-up work. The frontend plan buttons still do not initiate the authenticated checkout flow. Do not describe subscriptions as production-ready until these items are tested and closed.
