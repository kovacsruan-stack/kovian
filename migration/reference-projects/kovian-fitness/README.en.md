# KOVIAN Fitness

The fitness-domain management system within the KOVIAN ecosystem. The project owns the data and business rules for students, trainers, workouts, assessments, and fitness operations.

## Architecture

- Java 21 and Spring Boot 4.
- PostgreSQL and Flyway for persistence and database migrations.
- Redis for caching and coordination capabilities.
- Spring Security and REST/OpenAPI APIs.
- React frontend.
- Governed integration with KOVI AI: the Fitness domain remains the source of truth for fitness data.

## Engineering principles

- Fitness domain facts and rules remain owned by the Fitness application.
- Authorization must be enforced at the application boundary.
- AI integrations must not bypass domain controls.
- Changes should be small, explicit, and regression-tested.
- Security controls and validation must not be weakened to make tests pass.

## Local validation

Backend:

```bash
./mvnw -DskipTests compile
./mvnw test
```

Frontend:

```bash
cd frontend
npm ci
npm run lint
npm run build
npm run qa:chromium
```

The repository documents that GitHub Actions is not available for this project. Run quality gates locally and do not rely on hosted workflows.

## Security and data

Before publication, keep credentials in environment variables and review seeds, fixtures, and Git history. Bootstrap files containing real accounts, email addresses, password hashes, or production data must not be exposed. Never use real student data in public examples.

## Status

Work in progress. The documented commands and tests are local validation mechanisms; they do not, by themselves, establish production approval. Check the project's internal documentation for current operational status.

## AI-assisted development (Vibecoding)

This project is built using Vibecoding, an AI-assisted software development approach. AI tools support solution exploration, implementation, refactoring, documentation, and testing. Requirements, architecture decisions, code review, technical validation, and accountability for the result remain under human direction. AI assistance does not replace tests, security review, or functional validation.

## Languages

- [Português (Brasil)](README.pt-BR.md)
- [English](README.en.md)

## Documentation index

Browse the [English documentation index](docs/README.en.md) or the [Portuguese version](docs/README.md) for architecture, domain, AI, security, operations, QA, and roadmap references.
