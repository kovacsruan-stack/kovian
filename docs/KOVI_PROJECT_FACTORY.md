# KOVI Project Factory

## Goal

Turn a product brief into a production-ready repository using repeatable templates.

## Pipeline

1. Parse brief
2. Resolve requirements
3. Select stack/template
4. Generate architecture
5. Generate repository plan
6. Implement
7. Generate tests
8. Run quality gates
9. Run security checks
10. Deploy to preview
11. Run smoke tests
12. Generate documentation
13. Register portfolio artifact

## Required artifacts

- README.md
- ARCHITECTURE.md
- SECURITY.md
- PROJECT_EVOLUTION.md
- QA_REPORT.md
- API contract when applicable
- database/schema documentation when applicable

## Quality gate

A project is not marked production-ready from source generation alone.

Minimum gate:

- type/compile
- lint
- unit/integration tests where applicable
- security/dependency checks
- runtime verification
- browser QA for user-facing applications
- production build
- preview smoke test

## Templates

Initial template families:

- web
- fullstack
- SaaS
- API
- AI agent

Templates must remain versioned and independently upgradeable.
