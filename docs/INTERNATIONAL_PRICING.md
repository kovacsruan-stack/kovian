# KOVIAN international pricing and localization

Updated: 2026-10-16

## Proposed monthly list prices

These are launch hypotheses for validation, not prices yet registered with the payment provider. Prices are fixed by market and are not converted from a live exchange rate.

| Plan | Brazil (BRL) | Europe (EUR) | United States (USD) | Canada (CAD) |
|---|---:|---:|---:|---:|
| Starter | R$ 49.90 | € 14.90 | US$ 17.90 | CA$ 24.90 |
| Pro | R$ 99.90 | € 29.90 | US$ 34.90 | CA$ 44.90 |
| Business | R$ 199.90 | € 59.90 | US$ 69.90 | CA$ 89.90 |

The price book is intentionally independent per currency. Do not change only the currency symbol or convert the Brazilian price at runtime.

## Region and language behavior

- The landing page calls `GET /api/public/region` and uses a country code provided by the deployment edge.
- The API accepts Cloudflare `CF-IPCountry` or Vercel `x-vercel-ip-country` only when `KOVIAN_GEOIP_TRUST_PROXY_HEADERS=true`.
- Enable that variable only when the trusted ingress overwrites the corresponding headers. Do not enable it when clients can send arbitrary headers directly to the API.
- The API returns only a country code; it does not read, retain, or forward the visitor IP to a third-party geolocation service.
- If trusted edge country data is not available, the site falls back to the browser locale. Visitors can manually select Brazil, Europe, United States, or Canada.
- The market choice is stored locally. The language choice is separate and remains manually adjustable. Portuguese browser locales remain Portuguese even when the currency is EUR.
- Countries outside the supported market map fall back to the browser language and a default market until additional localized price books are approved.

## Payment and compliance release gates

- The current implementation changes the marketing display only. It does not, by itself, authorize a charge or prove that checkout will charge the displayed amount.
- Before subscriptions launch, register each plan/currency combination with the selected payment provider, store provider price identifiers server-side, and resolve checkout price by the authenticated workspace and selected market. Never accept arbitrary amounts or provider price IDs from the browser.
- Verify that the displayed price, checkout currency, invoices, renewals, cancellation state, and subscription entitlements agree end to end.
- Confirm tax handling before selling: EU VAT and any applicable OSS obligations, Canadian federal/provincial taxes, and Brazilian tax/invoicing requirements. Show whether tax is included or added at checkout.
- Test checkout and webhooks in sandbox for every currency. Do not enable live keys until pricing, legal/tax review, refund/cancellation flows, and end-to-end QA are complete.

## Market research snapshot (October 2026)

Published scheduling and service-management competitors show a broad range of entry and team pricing: SimplyBook.me publishes monthly tiers around €13.90–€59.90; Acuity Scheduling around US$20–US$61; Square Appointments in Canada lists free, CA$35 and CA$85 per-location tiers. Billing units and included features differ, so these figures are directional benchmarks, not like-for-like feature comparisons.
