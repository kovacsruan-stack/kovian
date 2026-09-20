# n8n workflow templates

These templates are intentionally provider-neutral.

## Webhook contract

Method: POST
Path: /webhook/kovi/{integrationId}

Headers:
- Authorization: Bearer KOVI_N8N_API_KEY
- X-Kovi-Execution-Id
- X-Kovi-Workspace-Id
- X-Kovi-User-Id
- X-Kovi-Request-Id
- Idempotency-Key (when supplied)

Body:
{
  "integrationId": "whatsapp",
  "operation": "send_message",
  "input": {},
  "executionId": "uuid"
}

The workflow must reject unknown operations and invalid credentials. For sensitive external actions, the KOVI approval service must have approved the operation before n8n is invoked.
