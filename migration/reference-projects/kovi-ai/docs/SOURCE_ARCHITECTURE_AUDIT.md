# KOVIAN Source Architecture Audit

Updated: 2026-09-23

## Purpose

This document records the source-project comparison used to distinguish inherited foundations from KOVIAN-specific implementation. It is an architectural audit, not a claim that the reference projects are identical to the KOVIAN products.

## 1. KOVIAN Fitness / FitHub

### Source foundation

The current KOVIAN Fitness repository retains the original FitHub backend package shape under `com.dev.quikkkk` and the broad frontend organization of `components`, `contexts`, `i18n`, `layouts`, `pages`, `services`, `types` and `utils`.

### Adapted or expanded

KOVIAN Fitness now contains substantially more domain surface than the source foundation, including:

- Student 360 and deterministic student intelligence
- AI safety and governed prescription/publication
- workout execution/player
- exercise intelligence and explicit substitution relationships
- communication and support/team conversations
- scheduling and session operations
- trainer attention/tasks
- automations
- branding and platform subscriptions
- knowledge and learning
- wearables
- commercial marketplace
- fitness finance and payment flows

### KOVIAN-owned boundary

Fitness remains the source of truth for:

- users, trainers and students
- assessments and fitness facts
- workouts and prescriptions
- execution and progression
- attendance/scheduling
- Student 360 deterministic intelligence
- safety and human approval

KOVI is not allowed to become a second Fitness source of truth.

### Remaining audit targets

- Action/Recommendation integration
- complete RBAC and operational flows
- remaining Student 360 UX
- finance/files/dashboard completion
- distributed replay protection
- full E2E/security/performance/production readiness

## 2. KOVIAN Finance / Personal Finance Planner

### Source foundation

The reference project is a React/Next.js personal-finance planner centered on expenses, income, goals, forecasting, import/export, charts and local application state.

### Adapted or expanded

KOVIAN Finance is now a separate Java 21/Spring Boot + React/Vite platform with:

- accounts and ledger
- transactions
- budgets and goals
- recurring transactions
- cards/installments
- debts
- assets/liabilities
- forecasts and analytics
- reconciliation/imports
- notifications
- audit/idempotency/outbox
- security
- Flyway/PostgreSQL
- Redis integration
- KOVI intelligence boundary

### KOVIAN-owned boundary

Finance remains the source of truth for financial facts, ledger invariants, financial rules, forecasts, reconciliation and domain events.

KOVI consumes bounded read-only Finance intelligence through an authenticated internal contract.

### Current KOVI Finance tool surface

The KOVI main branch now exposes governed read-only tools for:

- account listing
- balance
- transactions
- revenue
- financial context
- compact context summary
- forecast
- risk
- cash flow

The Finance adapter maps these tools to the existing `/api/v1/internal/kovi/*` endpoints.

No Finance mutation tool was added in this block.

## 3. KOVI AI / Cline

### Source foundation

Cline provides a large agent/coding-oriented architecture with CLI, IDE, SDK, model and agent packages. Its architectural concepts are relevant as an open-source reference for agent execution and developer tooling.

### KOVIAN adaptation

KOVI AI is not treated as a Cline clone. It is the intelligence/orchestration layer for the KOVIAN ecosystem and separates:

- domain logic
- application orchestration
- provider routing
- permissions
- typed tools
- memory/RAG
- observability
- execution governance
- project/runtime operations
- Fitness/Finance federation

### KOVIAN-owned boundary

KOVI owns generative reasoning and orchestration. Domain products remain owners of their own facts and deterministic business logic.

The intended execution loop is:

User -> KOVI -> authorization -> isolated execution -> verification -> repair -> review -> CI -> report.

### Current implementation gap

The repository already contains substantial project/runtime execution foundations on main, while the older execution-control PR remains isolated and heavily diverged from main. It must not be merged blindly.

The remaining release gate is observed end-to-end execution proof with real isolated runtime, repository/worktree operation, verification, repair, CI evidence and durable reporting.

## 4. Audit rule

Reference projects are used for architecture/product comparison only. New KOVIAN functionality must be implemented in the KOVIAN domain boundaries rather than copied as an opaque fork.

## 5. Verification rule

Documentation, code presence and implementation scope are not equivalent to production readiness. Build, test, CI, deployment and browser validation are only marked complete when actually observed.
