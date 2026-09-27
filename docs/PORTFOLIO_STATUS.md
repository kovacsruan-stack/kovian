# Portfolio Status and Execution Board

Last reviewed: 2026-09-27  
Source of truth: GitHub branches, pull requests, and repository contents.  
Scope: 16 product experiences. The central `kovian` repository is the control plane and is tracked separately.

## Status semantics

- **Active / existing:** a product or codebase is present in a known repository. This does not mean production-ready.
- **Reconstruction in progress:** an existing working branch contains reconstruction work; it is not approved for release.
- **Planned:** the product is registered, but a dedicated repository/runtime has not been verified.
- **Verified:** only use this label when the relevant check was actually run and its evidence is recorded.
- **Unknown:** no current evidence. Do not infer completion from documentation or a successful GitHub write.

## Repository inventory snapshot (2026-09-27)

The connected GitHub repository listing returned these six repositories for `kovacsruan-stack`:

- `kovian` — control plane and `products/kovian-gestao`
- `kovian-fitness`
- `kovian-finance`
- `kovi-ai`
- `tiktok-shop-app`
- `portifolio`

This snapshot confirms the three reconstruction repositories and the central repository are present. It does **not** establish that the two additional repositories belong to the KOVIAN product portfolio. No dedicated repositories for the other planned product IDs appeared in this listing; their registry URLs remain planned references, not verified repositories. Recheck repository visibility and ownership before scaffolding or creating repositories.

## Portfolio register

| Product | Registry | Repository / location | Current delivery status | Immediate next action |
|---|---|---|---|---|
| KOVIAN Gestão | Active | `kovian` / `products/kovian-gestao` | Existing product; production must remain untouched | Read-only audit, local-safe tests, preserve production/data |
| KOVIAN Fitness | Active | `kovian-fitness` | Reconstruction branch exists; tests not verified in this review | Inspect branch diff, run local tests, address failures |
| KOVIAN Finance | Active | `kovian-finance` | Reconstruction branch exists; tests not verified in this review | Inspect branch diff, run local tests, test financial invariants |
| KOVI AI | Active | `kovi-ai` | Reconstruction branch exists; tests not verified in this review | Inspect branch diff, run local tests, test authorization boundaries |
| KOVIAN CRM | Planned | Dedicated repository not verified | Product definition / planning | Define MVP, domain ownership, and API contracts |
| KOVIAN Agenda | Planned | Dedicated repository not verified | Product definition / planning | Define scheduling model, time zones, conflicts and permissions |
| KOVIAN Marketing | Planned | Dedicated repository not verified | Product definition / planning | Define campaign, consent and measurement boundaries |
| KOVIAN Academy | Planned | Dedicated repository not verified | Product definition / planning | Define courses, enrollment, progress and access |
| KOVIAN Store | Planned | Dedicated repository not verified | Product definition / planning | Define catalog, inventory, checkout and payment boundaries |
| KOVIAN People | Planned | Dedicated repository not verified | Product definition / planning | Define people records, roles and sensitive-data controls |
| KOVIAN Business | Planned | Dedicated repository not verified | Product definition / planning | Define workspace operations and relationship to CRM |
| KOVIAN Analytics / Insights | Planned | Dedicated repository not verified | Product definition / planning | Define event sources, metrics, provenance and access filters |
| KOVIAN Marketplace | Planned | Dedicated repository not verified | Product definition / planning | Define seller, listing, order and dispute boundaries |
| KOVI Codex | Planned | Dedicated repository not verified | Product definition / planning | Define paired local agent, branch-only changes and approval flow |
| KOVIAN Social Media | Planned | Dedicated repository not verified | Product definition / planning | Define imports, official API scopes and metric provenance |
| KOVIAN OS | Planned | Dedicated repository not verified | Product definition / planning | Define shell/navigation without bypassing product authorization |

## Known active reconstruction pull requests

| Repository | Pull request | Branch | State |
|---|---|---|---|
| `kovian` | [#16](https://github.com/kovacsruan-stack/kovian/pull/16) | `feat/kovi-codex-social-media-2026-09-27` | Open draft |
| `kovian-fitness` | [#29](https://github.com/kovacsruan-stack/kovian-fitness/pull/29) | `rebuild/foundation-2026` | Previously recorded open draft; recheck live state before acting |
| `kovian-finance` | [#26](https://github.com/kovacsruan-stack/kovian-finance/pull/26) | `rebuild/foundation-2026` | Previously recorded open draft; recheck live state before acting |
| `kovi-ai` | [#32](https://github.com/kovacsruan-stack/kovi-ai/pull/32) | `rebuild/foundation-2026` | Previously recorded open draft; recheck live state before acting |

The entries above are tracking pointers, not release approvals. Re-fetch current PR state before merge or branch operations.

## Shared delivery gates

A product is not complete until its applicable gates have evidence:

1. **Scope:** MVP requirements, non-goals, owner and acceptance criteria.
2. **Architecture:** domain ownership, data model, API/event contracts and dependency map.
3. **Security:** authentication, authorization, tenant isolation, secret handling and threat review.
4. **Implementation:** usable critical paths, validation, error states, accessibility and mobile behavior.
5. **Verification:** builds, unit/integration tests, migration checks and documented manual QA.
6. **Operations:** logs/metrics, backup/restore where stateful, runbook and rollback plan.
7. **Release:** reviewed PR, explicit approval and authorized deployment.

## Working agreement

- Work in feature branches; never commit directly to `main`.
- Keep branch-specific work; synchronize with `main` without overwriting reconstruction progress.
- GitHub is the source of truth.
- Do not use GitHub Actions as a required workflow.
- Do not deploy or publish without explicit authorization.
- Do not change production data or services; KOVIAN Gestão is specifically protected.
- Reuse open-source code only after reviewing license, maintenance, compatibility and security.
- Record exact commands and outcomes for tests. A test that was not run is **not verified**.
- Report percentages only when tied to an explicit checklist and actual evidence. Keep implementation, verification and release readiness separate.

## Percentage calculation

For each product, calculate implementation progress only after defining its MVP acceptance checklist:

`implementation % = accepted implementation criteria / total implementation criteria × 100`

Track verification separately:

`verification % = passed applicable checks / total applicable checks × 100`

Track release readiness as a gate-based state (blocked / in review / ready for approval / released), not as a guessed percentage. Do not average these metrics into a misleading single number.
