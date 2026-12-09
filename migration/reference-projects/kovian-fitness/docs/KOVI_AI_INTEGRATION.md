# KOVI AI Integration

KOVIAN Fitness delegates generative AI to KOVI AI.

## Runtime configuration

Set the following environment variables in the Fitness runtime:

- `KOVI_AI_ENABLED=true`
- `KOVI_AI_BASE_URL=https://<kovi-host>`
- `KOVI_AI_INTERNAL_API_KEY=<same-secret-configured-in-KOVI>`
- `KOVI_AI_WORKSPACE_ID=<KOVI-workspace-uuid>`
- `KOVI_AI_MODEL=kovi`

The same internal key must be configured in KOVI as `KOVI_INTERNAL_API_KEY`.

## Architecture

Fitness domain logic builds the prompt and authorized domain context. The Fitness provider abstraction sends the generation request to KOVI. KOVI owns provider selection, fallback, model routing, observability, rate limiting, memory and RAG.

Fitness must not add new direct OpenAI/Gemini/Groq calls.

## Security boundary

The KOVI gateway is authenticated with a service-to-service key. The gateway starts with an empty KOVI role set for service assertions, so the Fitness integration cannot bypass KOVI authorization to execute tools. Domain context is marked as untrusted data and is kept ephemeral.

Before enabling tool execution from domain services, the ecosystem must introduce a signed service identity contract with explicit workspace and permission claims.


## Student 360 federation

Fitness now issues a short-lived signed domain identity when invoking KOVI. The identity is bound to the current user and workspace and explicitly allows fitness.get_student_context with fitness.read.

KOVI may reason over the Student 360 context only through the governed Fitness service boundary. The internal endpoint is protected by the shared HMAC identity, validates user/tool/domain claims, preserves existing Fitness authorization, and rejects replayed nonces.

Required additional settings:

- KOVI_DOMAIN_FEDERATION_SECRET — shared with KOVI AI and required for signed domain federation;
- KOVI_DOMAIN_IDENTITY_TTL_SECONDS — short identity lifetime, default 60 seconds.

The Fitness database remains the source of truth. KOVI receives a read-only context bundle and does not gain direct ownership of Fitness authorization or persistence.
