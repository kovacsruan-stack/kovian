# KOVIAN Shared Event Contracts

Domain products own their domain data. Cross-product communication uses versioned events.

## Rules
- Events are immutable facts.
- Every event has id, type, version, occurredAt and ownerId.
- Consumers must be idempotent.
- Sensitive data must not be embedded unnecessarily.
- AI receives application-level data, never unrestricted database access.

## Initial events
- MANAGEMENT_PAYMENT_PAID.v1 — pagamento confirmado no KOVIAN Gestão, com referência idempotente para lançamento financeiro. Schema: `management-payment-paid-v1.schema.json`.
- FITNESS_REVENUE_RECORDED.v1
- FITNESS_EXPENSE_RECORDED.v1
- FITNESS_REFUND_RECORDED.v1
- TRANSACTION_CREATED.v1
- TRANSACTION_CANCELLED.v1
- TRANSFER_POSTED.v1
- NOTIFICATION_CREATED.v1

## Compatibility
Breaking payload changes require a new major event version. Additive optional fields can remain within the same version when consumers are tolerant.

See KOVIAN Finance docs/PROJECT_STATUS.md for the release roadmap.