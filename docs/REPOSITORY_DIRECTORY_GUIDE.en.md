# KOVIAN Repository Directory Guide

This guide complements `REPOSITORY_MAP.md` with functional descriptions of the main areas. Each listed functional directory has a local README with specific guidance.

| Directory | Responsibility |
|---|---|
| `.aistudio/` | Assisted-development artifacts; not canonical runtime source. |
| `.github/` | Ownership, Dependabot, and GitHub Actions. |
| `apps/` | Applications and deployment boundaries: API and web workspace. |
| `contracts/` | Shared contracts and schemas. |
| `deploy/` | Proxy and deployment configuration. |
| `docs/` | Architecture, operations, security, audits, and status. |
| `governance/` | Governance principles and decisions. |
| `integrations/` | External integration and migration catalog. |
| `migration/` | Reference snapshots and migration evidence. |
| `packages/` | Reusable libraries, including `kovian-domain`. |
| `products/` | Product manifests and lifecycle profiles. |
| `public/` | Static assets served by the frontend. |
| `registry/` | Declarative records consumed by the control plane. |
| `roadmap/` | Ecosystem capability planning and completion tracking. |
| `runtime/` | Python governance primitives. |
| `scripts/` | Validation, QA, database, backup, and operations tooling. |
| `src/` | Main React/TypeScript frontend implementation. |
| `tests/` | Contract, domain, security, and browser tests. |

## Functional subdirectories

| Path | Description |
|---|---|
| `.github/workflows/` | CI, platform validation, and secret-scanning workflows. |
| `apps/api/` | Java/Spring Boot API, migrations, and local environment. |
| `apps/web/` | Isolated Vite workspace; the main frontend currently remains under `src/`. |
| `contracts/events/` | Event contracts. |
| `contracts/schemas/` | Versioned JSON schemas. |
| `docs/architecture/` | Architecture and technical designs. |
| `docs/audits/` | Historical audit reports. |
| `docs/security/` | Technical security plans and policies. |
| `migration/reference-projects/` | Four sanitized reference snapshots, not four production-ready products. |
| `packages/kovian-domain/src/` | Shared domain implementation. |
| `packages/kovian-domain/test/` | Unit tests for the domain package. |
| `products/*/` | Product-specific manifests. |
| `registry/contracts/` | Contract definitions registered for the control plane. |
| `scripts/homologation/` | Auxiliary SQL for local/ephemeral environments. |
| `src/components/` | Reusable React components. |
| `src/lib/` | Frontend clients and utilities. |

Maintenance: add READMEs to new top-level directories; document formats, consumers, and risks in folders containing contracts/scripts/registries; avoid generic READMEs in generated framework internals; update this guide when structure changes. Documentation does not replace tests or executable contracts, and a green build does not prove production readiness.
