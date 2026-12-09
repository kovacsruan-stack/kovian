# KOVI external integrations

The integration runtime is intentionally separate from domain systems.

## Supported execution boundary

KOVI AI → IntegrationService → N8nIntegrationAdapter → n8n webhook

Each execution carries:
- workspace ID
- user ID
- request/correlation ID
- execution ID
- idempotency key when supplied

Risky integrations require an approval ID. Integration execution is idempotent when an Idempotency-Key is supplied.

## Workflow naming

Use one n8n webhook per integration identifier:

/webhook/kovi/{integrationId}

The workflow should:
1. validate Authorization against KOVI_N8N_API_KEY
2. validate workspace/user/request headers
3. validate operation and input
4. execute only the intended external action
5. return JSON with an optional executionId
6. never access KOVIAN domain databases directly

Examples:
- google-workspace
- microsoft-365
- whatsapp
- telegram
- email
- webhook
