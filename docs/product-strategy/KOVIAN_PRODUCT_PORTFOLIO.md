# KOVIAN Product Portfolio

Status: strategy and delivery plan. This document does not mean that the proposed products have been implemented or deployed.

## Goal

Expand KOVIAN from its four current products into a coherent, modular business platform. Keep the product family visually consistent, free-first to build, secure by default, and useful as standalone software where practical.

## Existing products

| Product | Primary responsibility | Keep as source of truth for |
|---|---|---|
| KOVIAN Gestão | Operations for studios, gyms, and service businesses | Students/clients, enrollments, classes, appointments, attendance, charges and receipts |
| KOVIAN Fitness | Training delivery and performance | Training plans, exercise prescriptions, training history and progress |
| KOVIAN Finance | Financial operations | Accounts, transactions, cash flow, reconciliation and financial reports |
| KOVI AI | Assistant, analysis and automation | AI experiences and user-authorized workflows; not a separate source of business records |

## Proposed products and modules

These are product candidates, not yet separate applications. Prefer adding a module to an existing product until real users, distinct permissions, and independent release needs justify a separate app.

### 1. KOVIAN CRM — Leads and relationships
**Status:** first implementation added as a module in KOVIAN Gestão; runtime validation and database provisioning remain pending.

**Problem:** Prospects and customer conversations are scattered across messages and spreadsheets.

**MVP**
- Lead/contact register with source, owner, status and consent/preferences.
- Pipeline stages, next action, due date and interaction history.
- Follow-up queue and simple conversion reports.
- Import/export with validation and duplicate detection.

**Implemented in code so far**
- Protected lead resource and a Gestão section with name, phone, email, source, interest, stage, next follow-up and notes.
- Basic server-side validation for name, email, phone, stage and follow-up date.
- Reuses existing search, edit and CSV export patterns.

**Still required:** verify the `leads` table in AppDeploy, run build/typecheck and functional tests, then add consent/retention/deletion behavior before real contact data is stored.

**Boundaries:** CRM owns prospecting activity. Once a person becomes a customer/student, link to Gestão using a stable ID rather than duplicating the operational record.

### 2. KOVIAN Agenda — Booking and resource scheduling
**Problem:** Businesses need a unified view of appointments, classes, staff and spaces.

**MVP**
- Availability, appointment types, staff/resources and booking states.
- Recurrence, exceptions, holidays, cancellation windows and waitlist.
- Capacity rules, attendance and rescheduling audit trail.
- Conflict prevention and idempotent occurrence generation.

**Placement:** Start inside Gestão. Split into a product only if multiple unrelated verticals need a common scheduling service.

### 3. KOVIAN Marketing — Content and campaign planning
**Problem:** Small businesses need to plan content and measure leads without expensive marketing suites.

**MVP**
- Content calendar, draft/copy library, campaign goals and channel.
- Approval status, UTM conventions and campaign-to-CRM source tracking.
- Manual performance entry or supported analytics connectors.

**Boundaries:** Do not promise automatic publishing until official APIs, permissions, and costs are verified. AI-generated content remains a draft until a human approves it.

### 4. KOVIAN Academy — Learning and onboarding
**Problem:** Studios and small companies need repeatable onboarding, internal training and customer education.

**MVP**
- Courses, modules, lessons, enrollment and completion progress.
- Basic quizzes and certificates only after completion rules are defined.
- Role-based access and progress reporting.

**Boundaries:** Start with lightweight learning content. Avoid building video hosting or a full LMS infrastructure before validating demand; use links to existing media where appropriate.

### 5. KOVIAN Store — Products and service packages
**Problem:** Businesses may want to sell plans, packages, merchandise or digital products.

**MVP**
- Catalog, variants, price, stock tracking and order status.
- Service packages linked to Gestão, where appropriate.
- Payment-provider abstraction; record payment status from verified provider events.

**Boundaries:** Do not store card data. Do not build payment processing or assume a provider is free. Verify fees, regional availability, webhook security and reconciliation before integration.

### 6. KOVIAN People — Team and internal operations
**Problem:** Small teams need clear ownership of tasks, shifts, responsibilities and onboarding.

**MVP**
- Team directory, roles, tasks, due dates and shift availability.
- Simple checklists and operational handover notes.
- Audit trail and least-privilege access.

**Boundaries:** Do not expand into payroll, sensitive employee profiling, or legal HR compliance without specialist requirements and jurisdiction-specific review.

### 7. KOVIAN Insights — Cross-product indicators
**Problem:** Owners need a consistent view of operations, retention, sales and cash flow.

**MVP**
- Read-only dashboard from explicitly authorized, documented APIs.
- Shared metric definitions, reporting period and data freshness indicators.
- Drill-down links to the owning product, not copied editable records.

**Placement:** Start as a module in the central dashboard/KOVI AI experience. Avoid a separate data warehouse until volume and use cases justify it.

### 8. KOVIAN Business — Business workspace
**Problem:** A small business owner needs one entry point for daily operations without replacing the specialist products.

**MVP**
- Unified workspace, shortcuts, role-aware overview and tasks.
- Deep links to Gestão, Finance and Fitness.
- Read-only summaries through documented APIs.

**Placement:** Treat this as an umbrella/workspace first, not a second CRM or duplicate Gestão. It should orchestrate access and summarize data, while domain records remain in their owning products.

### 9. KOVIAN Analytics — Analytics and business intelligence
**Problem:** Owners need consistent metrics across products and time periods.

**MVP**
- Shared metric dictionary, read-only dashboards, date filters and data freshness.
- Drill-through to the owning product and transparent definitions.
- Synthetic-data validation before connecting real customer data.

**Placement:** This is the productized evolution of KOVIAN Insights. Keep one analytics capability and one set of metric definitions rather than building two overlapping products.

### 10. KOVIAN Marketplace — Commerce and partner ecosystem
**Problem:** Businesses may want to discover services, integrations, templates or partner offers.

**MVP**
- Start with a curated directory and clear partner/service descriptions.
- Track referrals with transparent attribution and consent.
- Add transactions only after seller verification, dispute handling, fees, taxes and payment-provider requirements are understood.

**Placement:** Later-stage initiative. Do not build a payment marketplace as an early MVP.

### 11. KOVI Codex — Developer workflow assistant
**Problem:** The ecosystem needs repeatable, safe engineering workflows across repositories.

**MVP**
- Repository/project inventory, task plans, change summaries and release checklists.
- Branch-first changes, diff review, tests and explicit approval before merge/deploy.
- Secrets redaction and permission boundaries.

**Placement:** Treat as an internal developer tool and workflow capability first, not a customer-facing business app. Never bypass repository permissions or safety checks.

### 12. KOVIAN Social Media — Social and campaign analytics
**Problem:** Businesses need to plan content and understand which campaigns generate qualified leads.

**MVP**
- Content calendar and campaign metadata.
- Link/UTM tracking and manual or authorized connector-based metrics.
- Attribution to CRM leads where consent and data minimization allow.

**Placement:** This is a focused module within KOVIAN Marketing. Split it out only when it has a distinct customer, permissions model and release cadence.

## Shared platform capabilities

Build these once as documented conventions or small reusable packages, not as premature microservices:

- Design system: official logo, shared tokens, accessible controls and responsive patterns.
- Identity and access: clear authentication boundaries, roles, scopes and session behavior.
- API conventions: versioning, pagination, validation, consistent errors and request IDs.
- Auditability: actor, action, timestamp, target and outcome for consequential changes.
- Integration safety: stable IDs, idempotency, timeouts, retries and graceful degradation.
- Notifications: user preferences, consent, quiet hours, delivery status and opt-out.
- Data lifecycle: export, retention, deletion, backups and least-privilege access.
- Observability: privacy-conscious logs and actionable error reporting.

## Recommended implementation sequence

### Phase 0 — Stabilize the foundation
- [ ] Finish the shared visual system in all four current frontends.
- [ ] Run the logo/token parity script from the local workspace.
- [ ] Build, typecheck, lint and test each app using its existing scripts.
- [ ] Document each app's authentication, authorization, API and data ownership.
- [ ] Review mobile, tablet, desktop, keyboard navigation and error/empty/loading states.

### Phase 1 — Complete the core operating loop
- [ ] Gestão: recurring schedule generation, exceptions, capacity, attendance and make-up rules.
- [ ] Gestão: reliable enrollment-to-charge-to-receipt references.
- [ ] Finance: reconciliation, idempotency, pagination and audit-safe financial operations.
- [ ] Fitness: student linkage and training-plan handoff with stable identifiers.
- [ ] Add synthetic-data integration tests; do not use production personal or financial data.

### Phase 2 — Validate adjacent demand
- [x] CRM module added inside Gestão; runtime/database validation pending.
- [ ] Insights module using read-only APIs and documented metric definitions.
- [ ] Measure activation, weekly use, follow-up completion and conversion using privacy-minimized analytics.

### Phase 3 — Expand only after validation
- [ ] Agenda expansion if demand exists beyond Gestão.
- [ ] Marketing planning.
- [ ] Academy.
- [ ] Store.
- [ ] People.

Each candidate requires a user/problem statement, target customer, pricing hypothesis, MVP boundary, data owner, security review, and a measurable validation criterion before implementation.

## Product acceptance checklist

A product or module is not “done” until:
- [ ] Its user and problem are defined.
- [ ] Its source-of-truth data and API contract are documented.
- [ ] Authentication, authorization and sensitive-data handling are reviewed.
- [ ] The shared KOVIAN visual system is used.
- [ ] Loading, empty, error, offline and permission-denied states are covered.
- [ ] Mobile and desktop layouts are reviewed.
- [ ] Typecheck, lint, tests and production build pass where supported.
- [ ] Deployment, rollback, backup and migration steps are documented.
- [ ] Costs, third-party terms and free-tier limits are understood.

## Free-first delivery rules

- Prefer the existing GitHub repositories, branches, pull requests, local npm scripts, system fonts and already-installed dependencies.
- Do not add GitHub Actions or require paid services as a prerequisite.
- Treat a free tier as a constraint to verify, not a guarantee of permanent zero cost.
- Keep new work on feature branches. Do not merge to `main`, deploy, migrate production data, or send external notifications without explicit approval.
