# KOVIAN Ecosystem — implementation roadmap

## Goal
Build the 16-product ecosystem in incremental, reviewable slices. Canonical domain repositories remain the source of truth for Fitness, Finance and KOVI AI. The central repository coordinates shared contracts, product registry, architecture, release readiness and product foundations.

## Product portfolio
1. KOVIAN Gestão — operational management, teams, customers, documents and reports.
2. KOVIAN Fitness — clients, training plans, assessments, attendance, progress and billing.
3. KOVIAN Finance — accounts, transactions, budgets, cash flow, recurring entries and reports.
4. KOVI AI — model routing, assistant, retrieval, tools, automations and usage controls.
5. KOVIAN CRM — leads, accounts, pipeline, follow-ups and conversion.
6. KOVIAN Agenda — availability, appointments, recurring events, reminders and waitlists.
7. KOVIAN Marketing — campaigns, audiences, landing pages, attribution and metrics.
8. KOVIAN Academy — courses, lessons, learning paths, assessments and certificates.
9. KOVIAN Store — catalog, inventory, cart, orders and coupons.
10. KOVIAN People — employee directory, onboarding, leave, documents and development.
11. KOVIAN Business — executive indicators, goals, OKRs, initiatives and scenarios.
12. KOVIAN Analytics — governed metrics, dashboards, funnels, cohorts and exports.
13. KOVIAN Marketplace — multi-vendor listings, discovery, orders, commissions and reviews.
14. KOVI Codex — repository-aware planning, code changes, reviews and debugging.
15. KOVIAN Social Media — content calendar, drafts, approvals, publishing integrations and metrics.
16. KOVIAN OS — shared identity, organizations, permissions, navigation, notifications and subscriptions.

## Delivery waves
### Wave 0 — Safety and foundations
- Keep production and main branch untouched by feature work.
- Maintain one canonical repository per domain; avoid copying product implementations into the control plane.
- Define shared identity, tenant boundaries, audit events, API conventions, error format and observability.
- Establish license, security and dependency review for all reused open-source code.

### Wave 1 — Product slices
- Start with CRM, Agenda, Business and Analytics as thin vertical slices.
- For each slice: define user journey, domain model, API contract, authorization rules, persistence, empty/loading/error states, unit/integration tests and local browser QA.
- Keep demo data clearly marked and isolated from production data.

### Wave 2 — Operational products
- Extend Store, Marketplace, People, Academy, Marketing and Social Media.
- Implement payment or publishing integrations only behind server-side controls and explicit configuration.

### Wave 3 — Intelligence and developer tooling
- Integrate KOVI AI and KOVI Codex through scoped tools, explicit approvals for consequential actions, audit trails, budget limits and safe fallbacks.

### Wave 4 — Integration and release
- Validate cross-product contracts, tenant isolation, data ownership, migrations, backup/restore and rollback.
- Release by product behind feature flags; never promote a demo scaffold as a production feature.

## Definition of done
- A named user journey works end-to-end.
- Data is persisted and validated server-side.
- Authentication and authorization are enforced server-side, including tenant scoping.
- Sensitive actions are auditable; secrets are not committed.
- Automated checks and applicable local browser QA pass.
- README documents setup, configuration, limitations and recovery.
- PR is reviewed; no merge or deployment without approval.

## Technology guidance
Use TypeScript/React for the web UI and typed API contracts. Use Python selectively for AI orchestration, retrieval/data processing and background jobs where it adds value. Do not introduce a second runtime without a concrete service boundary, deployment plan, observability and security model. Prefer free/open-source components after license, maintenance, security and compatibility checks.

## Status
This document is a plan, not evidence that the listed product capabilities have been implemented. Track actual completion in PRs and release records.
