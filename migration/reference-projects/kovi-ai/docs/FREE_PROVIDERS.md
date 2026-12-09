# KOVI AI Free-First Provider Strategy

KOVI AI does not require OpenAI as a runtime dependency.

## Provider modes

- KOVI_FREE_ONLY=true is the default and excludes the OpenAI provider from automatic routing.
- openrouter uses the configured OpenRouter model, defaulting to openrouter/free.
- gemini uses the configured Gemini model.
- groq uses the configured Groq model.
- local uses any OpenAI-compatible local server, such as Ollama or another compatible runtime, without requiring an API key.
- openai remains optional and can be enabled only when KOVI_FREE_ONLY=false.

Free-tier availability, quotas, model availability and provider terms can change. KOVI therefore treats provider access as configuration rather than a hard-coded guarantee.

## Recommended zero-cost development paths

### Cloud free-tier path

    KOVI_PROVIDER=auto
    KOVI_FREE_ONLY=true
    KOVI_PROVIDER_ORDER=openrouter,gemini,groq,local,openai
    OPENROUTER_API_KEY=
    GEMINI_API_KEY=
    GROQ_API_KEY=

The router skips providers that are not configured and falls back when an enabled provider fails or its circuit is open.

### Local path

Run an OpenAI-compatible local model server and configure:

    KOVI_PROVIDER=local
    KOVI_FREE_ONLY=true
    KOVI_LOCAL_BASE_URL=http://127.0.0.1:11434/v1
    KOVI_LOCAL_MODEL=llama3.2

A local provider can run without an API key. The adapter sends no Authorization header when KOVI_LOCAL_API_KEY is absent.

## Design rule

The KOVI core depends on KoviModel, not on a provider SDK. Provider selection is isolated in configuration and the router, so adding or removing providers does not change the orchestrator, tools, permissions, memory, RAG or audit layers.

Embeddings remain independently configured. If only local/cloud-free chat providers are configured and no embedding provider is available, chat still works, while semantic RAG/knowledge ingestion remains disabled until an embedding provider is configured.
