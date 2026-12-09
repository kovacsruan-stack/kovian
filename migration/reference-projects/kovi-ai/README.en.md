# KOVI AI

The intelligence and orchestration layer of the KOVIAN ecosystem. This project centralizes model-provider integrations, tools, memory, retrieval-augmented generation (RAG), and execution policies.

## Documented capabilities

- Multi-provider abstraction and fallback routing.
- Free-first provider configuration, with OpenAI optional and explicitly enabled.
- Typed tool calling with RBAC and confirmation boundaries.
- Conversation persistence and semantic memory.
- Knowledge lifecycle and RAG with embedding versioning.
- Idempotency, rate limiting, telemetry, and audit logging.
- Authenticated API and workspace-scoped API keys.
- Governed integrations with KOVIAN domain services.

## Architecture and stack

Client → KOVI API → authentication and workspace isolation → orchestrator → provider router → tools/memory/RAG → audit and telemetry.

- TypeScript and Node.js.
- Supabase/PostgreSQL and pgvector.
- Vitest and local validation scripts.

KOVI is the generative orchestration layer. Domain products remain responsible for their own data and business rules.

## Local validation

Check the repository scripts and QA documentation. UI validation includes real Chromium; full ecosystem validation is run locally according to the commands documented in the repository.

GitHub Actions is not available for this project. Do not rely on hosted workflows unless the owner explicitly confirms that the feature has been enabled.

## Security

- Provider secrets and internal keys belong only in the server-side environment.
- Service identities must be short-lived, signed, domain/workspace-scoped, and verified before execution.
- Context received from domain services must be treated as untrusted data.
- Side-effecting tools require explicit authorization and, where applicable, confirmation.
- Do not publish tokens, keys, database dumps, or user data.

## Status

Work in progress. The listed capabilities reflect repository documentation and must be confirmed through tests and environment configuration before operational use.

## AI-assisted development (Vibecoding)

This project is built using Vibecoding, an AI-assisted software development approach. AI tools support solution exploration, implementation, refactoring, documentation, and testing. Requirements, architecture decisions, code review, technical validation, and accountability for the result remain under human direction. AI assistance does not replace tests, security review, or functional validation.

## Languages

- [Português (Brasil)](README.pt-BR.md)
- [English](README.en.md)

## Documentation index

Browse the [English documentation index](docs/README.en.md) or the [Portuguese version](docs/README.md) for architecture, runtime, providers, integrations, security, QA, and roadmap.
