> Languages / Idiomas: [Português (Brasil)](README.pt-BR.md) · [English](README.en.md)

# KOVIAN Fitness

<p align="center"><img src="frontend/public/kovian-icon.svg" alt="KOVIAN" width="150" /></p>


KOVIAN Fitness is the fitness-domain application and source of truth for student, trainer, workout, assessment and operational fitness data.

## Tooling constraint: no GitHub Actions

GitHub Actions is not available for this project. Do not add or rely on Actions workflows, runners, hosted CI/CD, billing diagnostics, or manual workflow dispatch. Run lint, tests, builds, and browser QA locally using the commands below. Revisit this only if the project owner explicitly confirms Actions has been enabled. See [AGENTS.md](AGENTS.md).

## Architecture

- Java 21 / Spring Boot 4
- PostgreSQL + Flyway
- Redis
- Spring Security
- REST/OpenAPI
- React frontend
- KOVI AI integration through governed domain boundaries

## Engineering rules

- Domain facts remain owned by Fitness.
- KOVI is the generative orchestration layer.
- Authorization is enforced at the application boundary.
- Production changes should be small, explicit and regression-tested.
- Do not weaken security or validation to make tests pass.
- User-facing changes require local Chromium QA, including mobile layout and authentication boundaries.

## Validation

Backend:

    ./mvnw -DskipTests compile
    ./mvnw test

Frontend:

    cd frontend
    npm ci
    npm run lint
    npm run build
    npm run qa:chromium

For user-facing changes, run the real application locally and perform browser QA covering navigation, authentication, theme/language controls, responsive layouts, loading/empty/error states and critical workflows.

Canonical Chromium QA:

    cd frontend
    npm run qa:chromium

The frontend smoke suite covers shell rendering, browser errors, bilingual switching, primary navigation, public authentication routes and mobile overflow.

The canonical ecosystem QA checklist lives in the KOVIAN control-plane repository at docs/LOCAL_QA_STANDARD.md.

## Documentation

- [Documentation index — Português](docs/README.md)
- [Documentation index — English](docs/README.en.md)
