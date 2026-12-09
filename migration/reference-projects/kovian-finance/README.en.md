# KOVIAN Finance

The personal finance platform within the KOVIAN ecosystem, focused on organizing accounts, transactions, planning, and financial intelligence.

## Domain and modules

The repository documents modules for accounts, transactions, categories, budgets, goals, recurring transactions, credit cards, debts, assets and liabilities, financial snapshots, forecasting, and AI insights. Integrations with KOVI AI and KOVIAN Fitness must respect each domain's ownership boundaries.

## Stack

- Java 21 and Spring Boot 4.
- Spring Web MVC, Spring Data JPA, and Spring Security.
- PostgreSQL and Flyway.
- Redis, Actuator, and OpenAPI.
- React frontend.

## Local validation

Backend:

```bash
./mvnw test
```

Frontend:

```bash
cd frontend
npm ci
npm run lint
npm run build
npm run test
npm run test:e2e
npm run qa:chromium
```

GitHub Actions is not available for this project; use the documented local quality gates.

## Security and data

Financial records must remain server-side. Browser persistence should be limited to preferences and transient UI state. Before publication, review migrations, fixtures, logs, and Git history to ensure no real financial data or secrets are present.

The planning foundation references an MIT-licensed open-source project. Review the attribution and upstream-mapping documents before redistribution.

## Status

Work in progress. Local builds and tests do not constitute production approval or authorization to use real financial data.

## AI-assisted development (Vibecoding)

This project is built using Vibecoding, an AI-assisted software development approach. AI tools support solution exploration, implementation, refactoring, documentation, and testing. Requirements, architecture decisions, code review, technical validation, and accountability for the result remain under human direction. AI assistance does not replace tests, security review, or functional validation.

## Languages

- [Português (Brasil)](README.pt-BR.md)
- [English](README.en.md)

## Documentation index

Browse the [English documentation index](docs/README.en.md) or the [Portuguese version](docs/README.md) for architecture, financial domain, integrations, security, QA, and operations.
