# KOVIAN

An integrated, white-label management platform for service businesses such as clinics, studios, consultancies, salons, and independent professionals.

## Documented features

- Business landing page and plan presentation.
- Operational dashboard.
- CRM and customer records.
- Scheduling, bookings, and conflict detection.
- Group classes, capacity management, and waitlists.
- Service catalog, plans, and contracts.
- Basic finance, payments, and expenses.
- White-label customization.
- JSON backup export/import with validation.
- Public booking workflow.
- OIDC authentication foundation using Authorization Code + PKCE.

## Stack and local setup

- React, TypeScript, and Vite.
- Node.js 22+ and npm.

```bash
npm install
npm run dev
npm run lint
npm run build
```

The documented local URL is `http://localhost:3000`.

## Important limitations

The local demo mode is not a shared operational calendar across devices. Before using the product with real customers, configure and validate the API, PostgreSQL, OIDC, workspace isolation, shared persistence, TLS, backup/restore, and real browser workflows. See `docs/PROJECT_STATUS.md`.

## Security

Do not use real customer data in public demos. Review backup scripts, environment files, and Git history before changing repository visibility.

## Status

Work in progress. A working interface or successful build does not mean the SaaS has been approved for production.

## AI-assisted development (Vibecoding)

This project is built using Vibecoding, an AI-assisted software development approach. AI tools support solution exploration, implementation, refactoring, documentation, and testing. Requirements, architecture decisions, code review, technical validation, and accountability for the result remain under human direction. AI assistance does not replace tests, security review, or functional validation.

## Languages

- [Português (Brasil)](README.pt-BR.md)
- [English](README.en.md)

## Documentation

Use the [English documentation index](docs/README.en.md) or the [Portuguese documentation index](docs/README.md) to navigate architecture, contracts, APIs, security, development, QA, operations, audits, and project status.

## Centralized KOVIAN ecosystem

The four source projects are now organized in this repository under [migration/reference-projects/](migration/reference-projects/), without replacing the existing canonical application:

- [KOVIAN Fitness](migration/reference-projects/kovian-fitness/)
- [KOVIAN Finance](migration/reference-projects/kovian-finance/)
- [KOVI AI](migration/reference-projects/kovi-ai/)
- [KOVIAN Google Studio](migration/reference-projects/kovian-google-studio/)

See the [centralization index](migration/README.md), [architecture plan](docs/MONOREPO_MIGRATION_PLAN.md), and [import audit](migration/IMPORT_AUDIT_2026-12-09.md). These directories are reference snapshots; functional integration of each domain is validated separately.
