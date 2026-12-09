# KOVI AI - Free-First Provider Strategy

KOVI AI is the ecosystem intelligence layer and already implements provider-neutral routing.

## Default order

`openrouter -> gemini -> groq -> local -> openai`

`KOVI_FREE_ONLY=true` removes OpenAI from automatic selection.

## Rules

- Provider adapters implement the KOVI model contract.
- Provider routing owns fallback and circuit breaking.
- Domain authorization never depends on provider selection.
- Secrets remain server-side.
- Local OpenAI-compatible inference can be enabled through `KOVI_LOCAL_BASE_URL`.
- OpenAI remains an explicit future paid upgrade.

## Current hardening

- provider health state
- cooldown after failures
- telemetry-neutral routing
- bounded provider attempts
- rate limiting and token reservations
- structured output routing
- tool execution boundary
- explicit approval for high-risk mutations
- domain-context federation with untrusted-data treatment

## Operational rule

A provider outage must degrade the intelligence layer without bypassing domain security, workspace isolation or approval requirements.
