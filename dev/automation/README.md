# KOVI external automation

The local stack includes n8n only as the external integration executor for KOVI AI.

Endpoint:
- n8n: http://localhost:5678

KOVI AI:
- http://localhost:3000

The KOVI AI integration runtime calls:
POST /webhook/kovi/{integrationId}

The shared development secret is configured with KOVI_N8N_API_KEY. Workflows should validate the Authorization header before executing external actions.

Recommended workflow pattern:

KOVI → integration gateway → n8n webhook → external provider → response → KOVI

Do not use n8n to mutate Finance/Fitness databases directly. Domain mutations remain behind their owned APIs and authorization rules.
