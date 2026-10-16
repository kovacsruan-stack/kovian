# KOVIAN payment architecture

Updated: 2026-10-16

## Two independent money flows

1. **KOVIAN SaaS subscription**: a company pays KOVIAN for the workspace plan. This remains in StripeBillingController, uses Stripe Billing/Checkout and the tenant_billing_accounts table. Its subscription state must be reconciled from signed Stripe webhooks.
2. **A tenant's customer payments**: a business charges its own students/customers for sessions, packages, invoices, or recurring plans. These records belong to the tenant and use tenant_payment_settings, customer_payment_charges, customer_recurring_subscriptions, and tenant_payment_webhook_events. They must never be mixed with KOVIAN's own SaaS revenue.

KOVIAN should not collect or commingle tenant customer funds in its own merchant account. Use a provider-owned merchant account or an approved marketplace/connected-account model with provider onboarding and the appropriate legal/compliance responsibilities.

## Provider strategy

| Provider | Intended role | Current implementation status |
| --- | --- | --- |
| Stripe Billing | KOVIAN SaaS plans (monthly/yearly) | Checkout/portal/webhook foundation exists; production setup and end-to-end validation still required |
| Stripe Connect | Tenant charges through connected merchant accounts | Candidate; Connect onboarding, account capabilities, charge model, refunds and Connect webhooks are not implemented |
| Mercado Pago | Brazil-first local payments and Pix where available | Candidate only; OAuth, access-token storage, checkout, recurring plans and webhook verification are not implemented |
| Asaas | Brazil-first billing, Pix/boleto and recurring charges where supported | Candidate only; API integration, credential vaulting and webhook verification are not implemented |
| Pagar.me | Alternative Brazilian provider | Candidate only; integration and provider/commercial review are not implemented |
| Manual | Staff-recorded offline charges and receipts | Implemented as an auditable tenant-scoped ledger; a staff record is not provider verification or bank reconciliation |

The settings API currently saves only the desired provider, country and currency. It always returns PENDING_ONBOARDING for a selected online provider and leaves all payment capabilities disabled. It does not claim the provider is connected, does not store access tokens, and does not permit a tenant to set itself as connected.

## Security and consistency requirements

- Provider secrets must stay in a managed secret store or encrypted server-side credential vault; never send them to the browser or write them to logs.
- Online provider connection must use the provider's approved OAuth/onboarding process. Never accept a client-supplied providerAccountId as proof of ownership.
- Only a signature-verified webhook can mark a charge paid, subscription active, refund completed, or provider capabilities enabled. A return/success URL is not authoritative.
- Persist provider event IDs with a unique constraint and process each event idempotently. Handle duplicate and out-of-order events.
- Enforce tenant membership and tenant-scoped customer foreign keys on every read/write. Verify provider account ownership before accepting a webhook event.
- Store money in integer minor units (for example, cents), not floating-point values. Persist currency with each charge.
- Keep student/customer recurring subscriptions separate from the tenant's KOVIAN subscription.
- Do not enable live charges until provider onboarding, refunds, disputes, failed renewals, cancellations, dunning, reconciliation, access control and tenant-isolation tests pass.

## Implementation sequence

1. Keep KOVIAN SaaS checkout isolated and finish webhook/entitlement hardening.
2. Connect the payment settings screen to the typed tenant-scoped settings API.
3. Implement one provider end-to-end first. Evaluate Stripe Connect against Mercado Pago and Asaas for the Brazil-first launch, including supported recurring payment methods and fees.
4. Build provider onboarding, webhook verification, a server-side credential vault, a normalized provider adapter, and a sandbox integration suite.
5. Add charge creation, checkout URL return, charge history, refunds, recurring plan creation/cancellation, invoice/dunning status and audit events.
6. Add a feature flag that blocks live transactions until an explicit release approval.

## API foundation added in this branch

- GET /api/tenants/{tenantSlug}/payment-settings: read the tenant's payment provider preference and capability state.
- PUT /api/tenants/{tenantSlug}/payment-settings: OWNER/ADMIN only; save provider, country and currency. This resets connection state to pending and capabilities to false.
- Flyway V4 introduces tenant-owned settings, charge/subscription ledger tables and provider-neutral webhook deduplication.

**Not yet implemented:** actual Stripe Connect/Mercado Pago/Asaas/Pagar.me onboarding or charge processing, verified provider webhooks for tenant customers, recurring billing lifecycle, refunds, customer payment UI, credential vault, and live provider acceptance tests. The schema/API foundation is not authorization to accept live payments.

## Demo UI boundary

The dashboard's Pagamentos screen is intentionally a local demonstration. It saves a selected provider preference in browser-local demo storage only and visibly states that the provider remains disconnected. It does not call the tenant settings API and must not be treated as the production settings UI. The authenticated API helpers and settings endpoint are separate foundations for the production workspace interface.


## Manual customer payment ledger (pilot mode)

The API now supports creating and listing tenant customer charges and recording offline receipt after staff independently confirms funds. Configure `MANUAL` in payment settings. See [CUSTOMER_PAYMENT_LEDGER.md](CUSTOMER_PAYMENT_LEDGER.md) for endpoints, permissions, audit behavior and limitations. The dashboard payments screen remains demo-only; manual mode does not enable online checkout or recurring customer charges.
