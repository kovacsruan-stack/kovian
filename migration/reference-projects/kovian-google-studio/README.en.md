# KOVIAN — Google AI Studio prototype

A repository related to KOVIAN, a white-label management system for service businesses.

## Documented scope

- React, TypeScript, and Vite interface.
- Business landing page and plan presentation.
- Demo dashboard.
- CRM, customer records, and contact history.
- Calendar, bookings, and conflict validation.
- Group sessions, capacity, and waitlists.
- Service catalog, plans, and contracts.
- Demo finance module.
- White-label customization.
- Public booking workflow.
- OIDC authentication foundation using Authorization Code + PKCE.

## Run locally

```bash
npm install
npm run dev
npm run lint
npm run build
```

The documented local port is 3000. Check the current scripts and configuration before running commands.

## Relationship to other repositories

This repository appears related to the [KOVIAN](https://github.com/kovacsruan-stack/kovian) project. Compare commits, structure, integrations, and purpose before merging, renaming, or archiving. No automatic consolidation has been performed.

## Limitations and security

The local demo mode must not be treated as a shared production workflow. Do not use real customer data. Before production use, validate the backend, database, OIDC, multi-workspace isolation, shared persistence, backups, and edge security.

## Status

Prototype/alternative development version. Check the main repository and status documents before assuming which features are implemented.

## AI-assisted development (Vibecoding)

This project is built using Vibecoding, an AI-assisted software development approach. AI tools support solution exploration, implementation, refactoring, documentation, and testing. Requirements, architecture decisions, code review, technical validation, and accountability for the result remain under human direction. AI assistance does not replace tests, security review, or functional validation.

## Languages

- [Português (Brasil)](README.pt-BR.md)
- [English](README.en.md)

## Documentation index

Browse the [English documentation index](docs/README.en.md) or the [Portuguese index](docs/README.md) for product architecture, contracts, registries, governance, integrations, development, validation, and operations.
