# Team RK — Security Rules

1. Backend authorization is authoritative.
2. ADMIN is global; TRAINER is isolated to owned/operational resources; CLIENT is self-scoped.
3. Every ID-based read/write endpoint must validate resource ownership or operational relationship.
4. Technical IDs are not a security boundary.
5. Temporary credentials must be one-time/short-lived and must not be persisted in plaintext.
6. Sensitive operations require audit records.
7. Logs must not contain passwords, tokens or secrets.
8. Authentication endpoints require rate limiting and generic failure responses where appropriate.
9. CORS and production origins must be explicit.
10. Production schema changes require a reviewed migration strategy.
