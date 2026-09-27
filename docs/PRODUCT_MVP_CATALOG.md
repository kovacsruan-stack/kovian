# KOVIAN Product MVP Catalog

Status: baseline for discovery and implementation planning  
Scope: 16 product experiences. The central `kovian` repository is the ecosystem control plane, not an additional product.

This catalog defines a first usable release boundary. It is not a claim that the features are already implemented. Each product must have its own acceptance checklist, owner, repository/path, test evidence and release decision before a completion percentage is reported.

## Shared requirements for every product

- Authenticate users and authorize every protected operation server-side.
- Enforce organization/workspace boundaries on reads, writes, exports, background jobs and AI/tool calls.
- Provide loading, empty, success, validation-error, server-error and retry states.
- Keep secrets out of source control; use environment-managed credentials.
- Emit structured logs with correlation IDs; never log passwords, tokens, payment data or unnecessary personal data.
- Provide accessible labels, keyboard operation and responsive layouts for critical journeys.
- Version APIs/events; define timeouts, retries, idempotency and compatibility behavior.
- Include automated tests for domain rules, authorization and failure paths.
- Document local setup, environment variables, migrations, backup/restore (where applicable), and rollback.
- Require explicit review and authorization before production deployment.

## 1. KOVIAN Gestão

**Boundary:** existing administrative application. Preserve current production, real records, authentication configuration and deployment. Do not make production changes as part of reconstruction.

**MVP acceptance**
- Authorized administrator can sign in and sign out.
- Manage student/client records with validated forms and safe error handling.
- Manage modalities/classes and scheduling without duplicate or conflicting bookings.
- Record and consult payment status without exposing records across unauthorized users.
- View operational summaries and reports with correct filters.
- Export only data the current administrator is authorized to access.
- Verify backup/restore and recovery procedures without touching production data.
- Run local build and QA using synthetic data only.

**Release gate:** read-only production audit first; any production change requires separate explicit authorization.

## 2. KOVIAN Fitness

**Boundary:** fitness domain data and workflows.

**MVP acceptance**
- Trainer can manage clients and client status.
- Create, edit, assign and view training plans.
- Record completed sessions, exercises, sets/repetitions/load and session feedback.
- Track attendance and progress over time.
- Enforce trainer/client/workspace authorization in every route.
- Handle duplicate submissions and retries safely for session logging.
- Provide a usable responsive client and trainer journey.
- Test training-plan validation, ownership, tenant isolation and progress calculations.

## 3. KOVIAN Finance

**Boundary:** accounts, transactions, balances, budgets and financial planning.

**MVP acceptance**
- Create and manage accounts with explicit currency.
- Create, edit, categorize, confirm and reverse/correct transactions according to documented rules.
- Calculate balances from a defined opening balance and eligible transactions; avoid mixing currencies.
- Filter and summarize cash flow by date range, account and category.
- Validate amounts, dates, currency and ownership on the server.
- Enforce user/workspace isolation for all financial data.
- Make imports/retries idempotent where applicable.
- Test balance invariants, transfers, rounding, date boundaries, currency separation and unauthorized access.
- Clearly distinguish estimates/forecasts from recorded transactions.

## 4. KOVI AI

**Boundary:** model/provider routing, governed tools, orchestration, evaluations and usage controls. Domain products remain authoritative for domain facts.

**MVP acceptance**
- Route requests through configured providers with timeouts and safe error handling.
- Enforce authentication, per-user/workspace authorization, rate and cost limits.
- Expose tools through an explicit allowlist with input/output schemas.
- Require confirmation for sensitive or irreversible mutations.
- Keep secrets and provider credentials server-side.
- Apply context minimization and redact sensitive values from logs.
- Record usage/cost metadata without storing unnecessary prompt content.
- Test prompt/tool injection boundaries, unauthorized tool calls, provider failures, cost limits and malformed outputs.

## 5. KOVIAN CRM

**Boundary:** contacts, companies, relationship history and sales pipeline.

**MVP acceptance**
- Create, update, search and archive contacts/companies.
- Track ownership, lifecycle stage, notes and interaction history.
- Manage pipeline stages and opportunities with validated transitions.
- Prevent duplicate records through documented matching rules.
- Enforce role and workspace access; protect exports.
- Provide an auditable change history for important fields.

## 6. KOVIAN Agenda

**Boundary:** availability, bookings, calendars and reminders.

**MVP acceptance**
- Define working hours, service duration, buffers and exceptions.
- Show availability in the configured time zone.
- Create, reschedule and cancel bookings.
- Prevent overlapping bookings under concurrent requests.
- Handle daylight-saving/time-zone conversions explicitly.
- Support reminders with retry and duplicate-delivery protection.
- Test concurrent booking, cancellation, time-zone and boundary cases.

## 7. KOVIAN Marketing

**Boundary:** campaign planning, assets, audience definitions and performance measurement.

**MVP acceptance**
- Create campaigns with objective, channel, owner, schedule and status.
- Maintain draft/review/approved/published lifecycle states.
- Track budget and campaign metrics with source and timestamp.
- Respect consent, suppression and audience eligibility.
- Separate planned, imported and measured results.
- Keep external provider tokens server-side and scope them minimally.

## 8. KOVIAN Academy

**Boundary:** learning content, enrollment, progress and assessments.

**MVP acceptance**
- Create courses, modules and lessons with publication states.
- Enroll authorized learners and track progress.
- Resume learning and record completion deterministically.
- Support basic quizzes with validated scoring.
- Restrict unpublished content and learner records by role.
- Make progress calculations and certificate eligibility auditable.

## 9. KOVIAN Store

**Boundary:** product catalog, inventory, cart and order lifecycle.

**MVP acceptance**
- Manage products, variants, prices and availability.
- Maintain a cart with server-validated prices.
- Create orders with stable identifiers and explicit states.
- Prevent overselling through atomic inventory reservation/adjustment.
- Treat payment provider results as untrusted until verified server-side.
- Make webhook processing idempotent.
- Never store raw card credentials.
- Test price tampering, inventory races, duplicate webhooks and order transitions.

## 10. KOVIAN People

**Boundary:** workforce profiles, organizational roles and lifecycle.

**MVP acceptance**
- Maintain employee/contractor profiles with data minimization.
- Model teams, roles and reporting relationships.
- Support onboarding/offboarding checklists.
- Restrict sensitive fields by role and purpose.
- Record changes to permissions and employment status.
- Define retention and deletion rules for personal data.

## 11. KOVIAN Business

**Boundary:** business workspace, operational overview and cross-product navigation.

**MVP acceptance**
- Create and configure a workspace with explicit membership.
- Provide a role-aware overview of authorized business functions.
- Link to product experiences without bypassing their authorization.
- Manage basic tasks, goals and operational status.
- Show data freshness and source for cross-product metrics.
- Avoid duplicating domain records owned by CRM, Finance, Fitness or other products.

## 12. KOVIAN Analytics / Insights

**Boundary:** governed metrics, reporting and insights derived from authorized sources.

**MVP acceptance**
- Register metric definitions, dimensions, owners and source systems.
- Track event/schema versions and data freshness.
- Apply workspace and row-level access rules to queries and exports.
- Distinguish observed facts from estimates and recommendations.
- Display filters, time zone, source and last-updated time.
- Test aggregation correctness, missing data, duplicate events and authorization.

## 13. KOVIAN Marketplace

**Boundary:** discovery, seller/listing lifecycle and marketplace transactions.

**MVP acceptance**
- Onboard sellers with status and required checks.
- Create, review, publish, pause and remove listings.
- Search and filter published listings.
- Define order, cancellation, refund and dispute states.
- Keep buyer/seller data isolated according to role.
- Verify payment events and make fulfillment updates idempotent.
- Record moderation and dispute decisions.

## 14. KOVI Codex

**Boundary:** developer assistance and controlled repository changes.

**MVP acceptance**
- Connect only to explicitly authorized repositories.
- Inspect repository state and branch before proposing changes.
- Make changes on a dedicated branch, never directly on `main`.
- Show diffs and affected files before approval.
- Run only allowlisted commands in an isolated workspace.
- Never expose secrets or silently publish/deploy.
- Require explicit approval for commits, PRs, merges and deployments.
- Record command results and distinguish attempted checks from passed checks.

## 15. KOVIAN Social Media

**Boundary:** social account connections, content calendar and performance analytics.

**MVP acceptance**
- Connect only through official provider APIs and least-privilege scopes.
- Store provider credentials securely and support revocation.
- Plan and track content with clear draft/approved/published states.
- Import metrics with provider, timestamp and attribution window.
- Handle rate limits, expired tokens and partial imports.
- Do not promise unsupported publishing or metrics.
- Make imported metrics distinguishable from manually entered values.

## 16. KOVIAN OS

**Boundary:** unified shell, navigation, search and workspace context; not a permission bypass.

**MVP acceptance**
- Provide consistent navigation and workspace selection.
- Display only products and actions available to the current user.
- Preserve product-level authorization and session expiry behavior.
- Support global search with permission-aware results.
- Handle unavailable products and service failures gracefully.
- Meet keyboard navigation, responsive layout and accessibility basics.

## Shared dependency order

1. **Identity and workspace contract:** authentication, membership, roles, tenant context and audit.
2. **API/event conventions:** versioning, errors, correlation IDs, idempotency and compatibility.
3. **Observability and local development:** health, logs, test fixtures, migrations and repeatable commands.
4. **Domain products:** Fitness, Finance, Gestão and other domain-owned workflows.
5. **Cross-product capabilities:** Business, Analytics, Agenda, CRM, Marketing and AI integrations.
6. **Experience layer:** KOVIAN OS and Marketplace/Store journeys where dependencies are ready.

This is a dependency order, not a serial-development rule. Teams can work in parallel when interfaces are agreed and mocked contracts are available.

## Progress reporting template

For each product, maintain:
- MVP criteria accepted: `n / total`
- Implementation: `n / total × 100%`
- Automated checks passed: `n / applicable checks`
- Manual critical journeys verified: `n / total`
- Open blockers: list
- Release state: `planned | in progress | in review | ready for approval | released`

Do not mark a product released without explicit release authorization and evidence.
