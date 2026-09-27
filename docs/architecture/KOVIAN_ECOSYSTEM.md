# KOVIAN Ecosystem Architecture

## Purpose

KOVIAN is a family of products with one visual identity and clear boundaries between product responsibilities. GitHub is the source of truth for code, contracts, decisions, and release readiness.

## Products and ownership

| Product | Owns | Must not become |
|---|---|---|
| KOVIAN Gestão | Students, modalities, enrollments, classes, lessons, attendance, charges and receipts | A second training-plan or accounting ledger |
| KOVIAN Fitness | Training plans, exercise prescriptions, training history and performance | The source of truth for student billing |
| KOVIAN Finance | Accounts, transactions, cash flow, reconciliation and financial reporting | A duplicate student/class database |
| KOVI AI | Assistant experiences, analysis and automations over explicitly authorized context | A bypass around product authentication or data permissions |

The ownership above is the target contract. Existing endpoints and data models must be audited before connecting production data.

## Shared foundation

- Official logo: `products/design-system/kovian-logo.svg`.
- Canonical CSS tokens: `products/design-system/tokens.css`.
- Visual rules: `docs/design-system/KOVIAN_DESIGN_SYSTEM.md`.
- Product-local token files are compatibility copies and must match the canonical file byte-for-byte.
- Product-local logo files are compatibility copies and must match the canonical artwork byte-for-byte.
- Shared visual language: typography stack, spacing, radius, border, surface, focus, control size, and responsive behavior.
- KOVI AI may use the documented violet accent, while retaining the shared shell, controls, logo, and accessibility behavior.

## Integration principles

1. Integrate incrementally through documented API contracts, not direct database sharing.
2. Each product remains responsible for its own authentication, authorization, validation, and audit trail.
3. A link between apps is navigation only; it does not imply a shared login or grant access.
4. Production URLs must be explicit environment configuration. Never send production users to localhost or development ports.
5. Do not send personal or financial data to KOVI AI unless the user has authorized it and the receiving API enforces access control.
6. Use stable identifiers for cross-product references; display names are not identifiers.
7. Make integrations optional and degrade gracefully when a sibling product is unavailable.
8. Avoid duplicate sources of truth. Prefer references and purpose-built APIs over copying records.

## Development and release flow

1. Make changes on a feature branch in the affected repository.
2. Update the relevant product code and the central contract/design documentation in the same workstream.
3. Run the repository's existing typecheck, lint, unit tests, and build where available.
4. Review diffs for secrets, real personal data, migrations, and unrelated changes.
5. Open or update a draft pull request.
6. Do not merge into `main`, deploy, migrate production data, or enable external notifications without explicit approval.

## Free-first tool policy

- GitHub branches, commits, pull requests, Issues, and code review are the source of truth.
- Prefer existing React/Vite/CSS tooling and system fonts.
- Reuse dependencies already installed in each product.
- No paid service, paid design system, hosted font, or CI workflow is a prerequisite.
- Do not add GitHub Actions; use local npm scripts and available free tooling for validation.

## Integration sequence

### Phase 1 — Foundation
- [x] Canonical logo and token files exist in the central repository.
- [x] Product-local copies exist for the four current frontends.
- [x] Cross-product navigation is environment-configurable.
- [ ] Add automated or documented parity checks for token/logo copies.
- [ ] Verify the visual system with screenshots at mobile, tablet, and desktop widths.

### Phase 2 — Product contracts
- [ ] Review each product's current API, identity, and permission model.
- [ ] Define versioned request/response contracts and error behavior.
- [ ] Agree on stable cross-product identifiers and ownership.
- [ ] Add contract tests with synthetic data.

### Phase 3 — Controlled integrations
- [ ] Gestão to Finance: charge/receipt references, not a second ledger.
- [ ] Gestão to Fitness: student reference and training-plan handoff.
- [ ] KOVI AI: authorized, scoped read/action APIs with explicit user confirmation for consequential actions.
- [ ] Add retry, timeout, idempotency, and audit behavior where relevant.

### Phase 4 — Release readiness
- [ ] Build and test each app independently.
- [ ] Run cross-product navigation and contract tests.
- [ ] Verify mobile responsiveness, keyboard focus, contrast, empty/error/loading states.
- [ ] Confirm no production data migration or deployment occurs without approval.
