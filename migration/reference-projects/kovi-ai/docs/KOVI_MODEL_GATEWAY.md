# KOVI Model Gateway

KOVI uses a provider-neutral model gateway.

## Current providers
- OpenRouter
- Gemini
- Groq
- Local OpenAI-compatible runtime
- OpenAI

## Free-first policy
When KOVI_FREE_ONLY is enabled, paid OpenAI routing is excluded. The gateway prefers configured free/local providers.

## Capability-aware routing
The router classifies requests into:
- coding
- research
- multimodal
- general

Provider profiles declare specialties, cost class and priority. The router combines capability match, cost class, configured priority, availability and circuit-breaker state.

## Reliability
Each provider has:
- failure threshold;
- cooldown;
- fallback;
- latency telemetry;
- success/failure telemetry;
- model/provider attribution.

## Future extensions
- context-window matching;
- tool-calling capability registry;
- structured-output capability registry;
- per-model token limits;
- dynamic quota tracking;
- quality feedback;
- project-level provider grants;
- model evaluation and routing policies;
- budget-aware commercial project routing.

Credentials never enter model context or ordinary logs.
