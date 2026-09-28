# KOVIAN Portfolio — 16 Product Tracks

This portfolio counts the 16 product tracks registered alongside the central KOVIAN control plane. The control plane itself is not counted as one of the 16 product tracks.

## Product inventory

| Product ID | Product | Current registry status | Delivery boundary |
| --- | --- | --- | --- |
| `kovian-gestao` | KOVIAN Gestão | active | Administrative app; AppDeploy owns runtime persistence and authentication. |
| `kovian-fitness` | KOVIAN Fitness | active | Fitness domain and its authoritative records remain in the Fitness service/repository. |
| `kovian-finance` | KOVIAN Finance | active | Financial domain and ledger facts remain in the Finance service/repository. |
| `kovi-ai` | KOVI AI | active | Intelligence, orchestration and governed tools; no unrestricted domain database access. |
| `kovian-crm` | KOVIAN CRM | planned | CRM foundation; Business/CRM records must have an explicit domain owner. |
| `kovian-agenda` | KOVIAN Agenda | planned | Scheduling foundation; define availability, recurrence, timezone and conflict rules. |
| `kovian-marketing` | KOVIAN Marketing | planned | Campaign and audience workflows; consent and suppression are mandatory. |
| `kovian-academy` | KOVIAN Academy | planned | Learning content and progress; define learner identity and access rules. |
| `kovian-store` | KOVIAN Store | planned | Commerce storefront; orders and payments require authoritative service contracts. |
| `kovian-people` | KOVIAN People | planned | People operations; protect employee and candidate data by role and purpose. |
| `kovian-business` | KOVIAN Business | planned | CRM, pipeline, tasks and team operations; owns its business-domain facts. |
| `kovian-analytics` | KOVIAN Analytics | planned | Governed read models/events; must not become a source of operational truth. |
| `kovian-marketplace` | KOVIAN Marketplace | planned | Partner and commerce surface; integrations use explicit contracts. |
| `kovi-codex` | KOVI Codex | planned | Development workspace; execution must remain bounded and auditable. |
| `kovian-social-media` | KOVIAN Social Media | planned | Social planning/publishing; external side effects require scoped credentials and confirmation. |
| `kovian-os` | KOVIAN OS | planned | Cross-product shell; navigation does not grant access to underlying domain data. |

## Status semantics

- **active** means the registry identifies the product as an active product track. It does not, by itself, certify production readiness.
- **planned** means the product is registered and has not passed its production gate.
- A directory, README, frontend scaffold or local-browser prototype is not proof of a production backend, authentication, cross-device persistence, integration or operational support.
- Production readiness requires evidence for build/tests, authorization and tenant isolation, data ownership, migration/backup/restore, observability, rollback and end-to-end homologation.

## Portfolio-wide invariants

1. Preserve existing records and immutable IDs during migrations. Prefer additive, backward-compatible schema changes.
2. Never seed demo records into a production data store. Demo fixtures must be explicit and isolated.
3. Keep domain sources of truth in their owning services. Cross-product reads use authorized contracts or projections.
4. Never store secrets, personal production data or customer exports in Git.
5. Every import/export must validate format and scope, preserve stable IDs where applicable, and report rejected records.
6. Every destructive or externally visible operation must have authorization, clear confirmation and an auditable result.
7. Product registry JSON and YAML must agree on IDs, repository references and status; every declared in-repository product path must resolve to a README.
8. A failed, missing or stale CI result is not a passing release gate.

## Delivery sequence

1. Keep the portfolio registry internally consistent and automatically validated.
2. Stabilize shared contracts, identity, authorization, audit, backup/restore and release evidence.
3. Improve active products without duplicating their domain data.
4. Turn planned product scaffolds into bounded MVPs with explicit persistence and authentication decisions.
5. Promote a product to production only after its own test and operational evidence is recorded.

The registry is the inventory source; this document explains the meaning of its statuses and the release boundary.
