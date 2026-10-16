# Customer payment ledger (manual pilot mode)

Updated: 2026-10-16

## Supported workflow

This is operational money owed to a business by its own customer. It is separate from the KOVIAN SaaS subscription.

1. An OWNER/ADMIN configures the workspace provider as `MANUAL` through the authenticated payment-settings API.
2. A workspace staff member creates an amount-due record for an active customer through `POST /api/tenants/{tenantSlug}/customer-payments/charges`.
3. The customer can be listed and filtered through `GET /api/tenants/{tenantSlug}/customer-payments/charges`.
4. After independently confirming receipt outside KOVIAN, a staff member may record that manual payment through `POST /api/tenants/{tenantSlug}/customer-payments/charges/{chargeId}/manual-payment`.
5. Duplicate requests with the same idempotency key return the existing charge/event; attempts to reuse a key for different data are rejected.

The API stores the configured tenant currency and never trusts a currency supplied by the caller. Every query is scoped to the authenticated tenant membership. Charge settlement locks the charge row and only allows a pending/overdue MANUAL charge to move to PAID. An append-only database audit event records the transition and acting membership.

## Limits and safety

- “Manual payment recorded” is a staff assertion that funds were received outside the system. It is not provider verification, bank reconciliation, or proof of transfer.
- Do not enter card numbers, CVV, authentication codes, bank credentials, or other payment secrets in the free-text reference.
- No customer checkout/payment page, online card/Pix/boleto processing, recurring customer billing, refunds, chargebacks, tax invoice, or webhook reconciliation is implemented by this workflow.
- Manual charges are not yet linked to `finance_documents` or the general ledger. Do not create the same receivable in both screens without a reconciliation procedure.
- Online providers remain pending onboarding and cannot be settled through this endpoint.
- The current demo payments screen remains local demo state; it is not wired to these APIs.
- Before live use, run the Flyway migration against PostgreSQL and verify backup/restore, tenant-isolation tests, and the exact business payment procedure.

## API behavior

Charge amounts are integer minor units (for example, centavos), with a positive upper bound; descriptions and idempotency keys are validated. Listing supports an optional customer/status filter and bounded pagination. A successful manual receipt sets `paid_at` from the server clock and records the prior and resulting state in `customer_payment_events`.

Migration V12 adds a tenant-linked immutable event table and composite tenant/charge key. It does not rewrite old charges and does not create a payment provider integration.
