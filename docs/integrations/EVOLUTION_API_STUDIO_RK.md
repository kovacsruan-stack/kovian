# Evolution API integration — Studio RK

KOVIAN now has a disabled-by-default Spring transport adapter for Evolution API v2, using `POST /message/sendText/{instance}` and the `apikey` header. It is not yet wired to send payment reminders automatically: public payment declaration, tenant-scoped outbox, consent/opt-out, idempotency, retries, and delivery-event reconciliation must be implemented before transactional sends are enabled.

Set these values in a deployment secret manager, not source control: `KOVIAN_WHATSAPP_EVOLUTION_ENABLED=true`, `KOVIAN_WHATSAPP_EVOLUTION_BASE_URL=https://<private-api-host>`, `KOVIAN_WHATSAPP_EVOLUTION_API_KEY=<secret>`, `KOVIAN_WHATSAPP_EVOLUTION_INSTANCE=studio-rk`. Spring relaxed binding maps them to `kovian.whatsapp.evolution.*`. Production requires HTTPS; HTTP is permitted only on localhost. Phone numbers are normalized/validated as Brazilian numbers. Do not log API keys or payment tokens.

Evolution API can use an unofficial WhatsApp Web/Baileys connector or Meta's official Cloud API connector. Baileys has account restriction risk; test only with a dedicated secondary number and low volume. For commercial production, prefer the official Cloud API connector where possible.

Next: create high-entropy hashed/expiring one-time payment-declaration tokens; record the declaration without marking the receivable PAID; enqueue an idempotent notification to the owner; retry with backoff; consume delivery events. Provider acceptance is not proof of delivery.

## Hardening do adaptador (2026-11-08)

- Conexão limitada a 5 segundos e leitura a 15 segundos; redirects HTTP desabilitados para evitar encaminhar a chave `apikey` a outro host.
- Normalização E.164 com whitelist de DDDs brasileiros válidos e validação de número móvel de 9 dígitos iniciado em 9; números fixos ou DDDs inexistentes são rejeitados antes da chamada de rede.
- Suíte `EvolutionApiClientTest`: 7 testes aprovados após recompilação limpa.
- **Limite de escopo permanece:** este hardening não implementa outbox, webhook, consentimento/opt-out, configuração multi-tenant ou fluxo de cobrança/notificação. A integração não deve ser habilitada para mensagens reais até esses módulos e uma homologação com números de teste estarem concluídos.
