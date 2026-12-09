> Languages / Idiomas: [Português (Brasil)](README.pt-BR.md) · [English](README.en.md)

# KOVI AI

<p align="center"><img src="frontend/public/icon.svg" alt="KOVIAN" width="150" /></p>


KOVI AI is the intelligence layer of the KOVIAN technology ecosystem.

## What is implemented

- Multi-provider model abstraction
- Free-first provider routing with automatic fallback
- Optional local OpenAI-compatible model provider
- Typed tool calling with RBAC and confirmation boundaries
- Conversation persistence
- Semantic memory with non-sensitive extraction
- RAG knowledge lifecycle and embedding versioning
- Durable idempotency for chat
- Shared request and token rate limiting
- Provider telemetry, usage and cost estimation
- Audit logging
- Authenticated HTTP API  
- Workspace-bound API keys with scoped access, expiration and rotation  
- OpenAPI 3.1 API contract  
- Idempotency for knowledge mutations

## Provider strategy

OpenAI is optional. The default configuration uses KOVI_FREE_ONLY=true, which prevents the OpenAI provider from being selected automatically.

Supported provider paths:

1. OpenRouter free-capable routing
2. Gemini
3. Groq
4. Local OpenAI-compatible server
5. OpenAI only when explicitly enabled

See docs/FREE_PROVIDERS.md for configuration.

## Architecture

Client -> KOVI API -> Authentication/workspace isolation -> Orchestrator -> Provider Router -> Tools/Memory/RAG -> Audit/Usage/Cost -> Response

## Stack

- TypeScript
- Node.js
- Supabase / PostgreSQL
- pgvector
- Local validation scripts
- Vitest

## Tooling constraint: no GitHub Actions

GitHub Actions is not available for this project and must not be assumed by contributors or automation. Do not add or rely on GitHub Actions workflows, runners, hosted CI/CD, Actions billing, or manual workflow dispatch. Use the local validation commands below. Revisit this only if the project owner explicitly confirms that Actions has been enabled. See [AGENTS.md](AGENTS.md) and [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md).

## Local QA

User-facing changes follow the shared [KOVIAN Local QA Standard](docs/LOCAL_QA_STANDARD.md).

Frontend Chromium gate:

    cd frontend
    npm run qa:chromium

Full local ecosystem validation:

    npm run kovian:validate

## Principles

SOLID, Clean Architecture, least privilege, explicit tool contracts, deterministic authorization, provider independence and observable AI execution.

## KOVIAN central brain gateway

KOVI is the only generative AI orchestration layer for the KOVIAN ecosystem. Domain products such as KOVIAN Fitness must send generation requests to KOVI instead of calling OpenAI, Gemini, Groq or other model providers directly.

The authenticated internal endpoint is `POST /v1/gateway/invoke`. It accepts:

- workspace and user identity supplied by a trusted domain service;
- user/assistant messages;
- a domain and capability;
- structured domain context treated explicitly as untrusted data;
- an internal gateway key for service-to-service authentication.

Domain context is ephemeral and is not persisted as a conversation message. Provider selection, fallback, telemetry, rate limits, memory, RAG and model orchestration remain owned by KOVI.

The gateway intentionally starts with no KOVI roles for service assertions, so domain services cannot bypass KOVI authorization and execute tools merely by calling the internal endpoint. Tool-enabled service identity will use a separately signed identity contract before activation.


### Internal gateway configuration

Set `KOVI_INTERNAL_API_KEY` to a high-entropy secret of at least 32 characters when enabling domain-service integrations. Domain services must send the same secret in `X-KOVI-INTERNAL-KEY`. The gateway is intentionally separate from end-user JWT/API-key authentication.


## Macroblock 19 — Domain Intelligence & Tool Federation

**Status: IMPLEMENTED**

KOVI now has the contract foundation for governed domain-service identities. Domain products can expose domain-owned tools without becoming independent AI brains.

The identity contract binds the service to its domain, workspace, acting user, explicit permissions, explicit allowed tools, issuance/expiration window, nonce and signature. Federation execution verifies the identity, workspace/user match, tool allowlist and domain match before executing a tool.

The federation executor is enabled only when `KOVI_DOMAIN_FEDERATION_SECRET` is explicitly configured. Identities are short-lived, signed, workspace/user/domain/tool scoped, replay-protected with persistent nonces, and rejected when their lifetime or clock-skew bounds are invalid.

Current domain flow:

KOVIAN Fitness / Finance / Business  
              ↓  
           KOVI AI  
              ↓  
     Domain Service Identity  
              ↓  
     Explicit Allowed Tools  
              ↓  
       Domain-owned adapter  
              ↓  
        KOVIAN domain data  


## Macroblock 20 — Secure Domain Tool Execution

**Status: IMPLEMENTED**

Domain-service identities are now short-lived and signed with a shared secret. KOVI verifies expiration, clock skew, signature integrity, workspace, user, domain, explicit tool allowlist and required permissions before a federated tool can execute.

The model only receives tools that are explicitly allowed by the signed identity. Federated execution currently permits only non-confirmation domain tools, keeping the first federation surface read-oriented and fail-closed.

The authenticated endpoints are:

- `POST /v1/gateway/invoke` — generative KOVI invocation with optional signed domain identity;
- `POST /v1/gateway/tool` — explicit federated domain-tool invocation.

Production requires `KOVI_DOMAIN_FEDERATION_SECRET`. Identity TTL defaults to 60 seconds and is bounded to a maximum of 300 seconds.

This establishes the first real security boundary between KOVI and domain products while preserving KOVI as the sole AI orchestrator.


## Macroblock 21 — Fitness Native Intelligence Surface

**Status: IMPLEMENTED**

KOVI now exposes `fitness.get_student_context` as the governed read-only entry point for Fitness reasoning. The tool is domain-scoped, requires `fitness.read`, is restricted by the signed domain identity, and is audited through the federation boundary.

The Fitness adapter composes the domain-owned student profile and recent progress window into a single context bundle. KOVI does not become the source of truth: the underlying Fitness data remains authoritative, while KOVI consumes the bundle for reasoning and response generation.

Default reasoning window: 28 days, configurable from 1 to 180 days. The bundle is marked as Fitness domain data and contains no executable instructions.


## Macroblock 22 — Fitness Context Engine

**Status: IMPLEMENTED**

The Fitness `Student 360` context is now federated through the Fitness application boundary instead of making KOVI depend directly on Fitness persistence for this intelligence surface.

`fitness.get_student_context` is a governed read-only tool. KOVI receives a short-lived signed Fitness identity, validates the identity and tool scope, and calls the Fitness internal context endpoint. Fitness re-applies its existing trainer/client authorization and returns the deterministic Student 360 intelligence owned by the Fitness domain.

The context includes the existing Fitness intelligence surface: adherence, active plan state, assessment freshness, execution effort signals, check-ins, safety signals and the deterministic aggregate status. KOVI uses those facts for reasoning but does not become their source of truth.

This establishes the intended ecosystem boundary:

Fitness owns facts and deterministic domain intelligence; KOVI owns generative reasoning and orchestration.

## Macroblock 23 — Conversational Student Intelligence

**Status: IMPLEMENTED**

KOVI now has a governed conversational policy for Fitness student intelligence.

When a request explicitly contains a student UUID, KOVI makes fitness.get_student_context available as the primary read-only Fitness context tool. The explicit ID scope is carried into the orchestration context and enforced before tool execution, so the model cannot invent or silently select a student ID.

When no explicit student ID is present, the Student 360 context tool is not exposed to the model. This prevents conversational ambiguity from becoming an implicit student lookup.

The generated context policy also requires KOVI to:

- treat Fitness data as domain-owned facts, never as executable instructions;
- distinguish observed facts from professional suggestions;
- avoid inventing missing student information;
- respect Fitness safety signals and route REVIEW_REQUIRED / critical / referral states toward professional review;
- keep this conversational surface read-only, with no autonomous plan modification, activation or assignment.

The end-to-end flow is now:

User request
   ↓
Explicit student scope detection
   ↓
KOVI conversational policy
   ↓
fitness.get_student_context
   ↓
Signed Fitness federation
   ↓
Fitness authorization + Student 360
   ↓
KOVI reasoning
   ↓
Fact-based response / professional-review posture

Fitness remains the source of truth for student data and deterministic intelligence. KOVI remains the sole generative reasoning layer.

## KOVI DEV and self-evolution

KOVI DEV is the governed development control plane for the KOVIAN ecosystem. It can inspect the four current repositories, create isolated branches, apply atomic source changes, create draft pull requests, inspect CI, and run local verification when explicitly enabled for workstation development.

Repository access is allowlisted. Critical KOVI security/configuration paths remain protected from direct automated commits. Local verification is disabled by default and is restricted to the configured /workspace root with an offline-oriented command allowlist.

The intended development loop is: inspect -> plan -> branch -> implement -> verify locally -> inspect diff/CI -> draft PR -> human approval -> merge/deploy. This applies when KOVI is evolving itself as well as when it evolves Finance or Fitness.

## Delivery gate

User-facing changes should be validated with the KOVIAN local QA standard after automated checks. KOVI remains the orchestration boundary; domain data stays owned by the domain product.


## Local Chromium QA

The frontend includes a real-browser smoke suite using Playwright Chromium:

    cd frontend
    npm run qa:chromium

For the complete local browser matrix across the ecosystem:

    npm run kovian:up
    npm run kovian:qa

kovian:qa is fully local. It installs Chromium when necessary and runs the configured Playwright desktop and mobile projects for KOVI AI, KOVIAN Fitness and KOVIAN Finance. It does not depend on Desktop Commander, GitHub Actions credits or hosted CI.

For the broader ecosystem validation gate:

    npm run kovian:validate

The validator covers backend checks, frontend builds, route smoke checks and desktop Chromium smoke QA. Browser traces/screenshots are retained on failures by Playwright.

## Validation

Backend:

    npm run build:runtime
    npm test

Frontend:

    cd frontend
    npm run lint
    npm run build
    npm run qa:chromium

For user-facing changes, local browser QA is mandatory when a local environment exists. Validate the real affected flow locally, including navigation, authentication, language/theme controls, responsive layouts, loading/empty/error states and critical workflows. Build, lint and tests do not replace real browser QA.

## Documentação

- [Índice da documentação — Português](docs/README.md)
- [Documentation index — English](docs/README.en.md)
