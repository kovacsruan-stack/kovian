# n8n workflow contract

Every KOVI-managed n8n workflow should expose one webhook:

`POST /webhook/kovi/<integrationId>`

Input:

```json
{
  "integrationId": "n8n",
  "operation": "send_message",
  "input": {},
  "executionId": "uuid"
}
```

The workflow must preserve the execution ID and return JSON when possible. Provider credentials stay inside n8n credentials or secret stores; never place them in KOVI payloads.

Recommended workflow structure:

1. Webhook
2. Validate KOVI headers
3. Idempotency check
4. Provider operation
5. Normalize result
6. Respond to KOVI
7. Optional asynchronous notification

n8n is not allowed to become a privileged database bridge to Finance or Fitness. Domain writes go through domain APIs.
