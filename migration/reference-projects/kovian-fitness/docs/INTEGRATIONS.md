# KOVIAN Fitness integrations

Fitness owns fitness-domain facts. External integrations must remain adapters around the domain boundary.

## Existing integrations

- KOVI AI: governed intelligence gateway.
- Resend/SMTP: transactional email.
- Google Calendar and Outlook Calendar: calendar synchronization.
- R2-compatible object storage: media/files.
- Telegram: optional notifications.
- OpenFGA: optional authorization provider.
- OpenTelemetry + Prometheus: observability.

## Integration-ready capabilities

| Integration | Planned capability | Activation |
|---|---|---|
| Stripe | plans, checkout, subscriptions, billing webhooks | server secret + webhook secret |
| PostHog | onboarding, engagement and feature analytics | public project key |
| Slack | operational/admin alerts | webhook/OAuth |
| Notion | documentation/knowledge export | integration token |
| Figma | shared design system | workspace integration |
| Canva | marketing/content production | workspace integration |
| Vercel | frontend hosting/CDN/firewall/preview | platform configuration |
| Browser QA | smoke/e2e/accessibility verification | preview/local URL |

All optional integrations must be fail-closed and must not block core workout/domain operations when unavailable.
