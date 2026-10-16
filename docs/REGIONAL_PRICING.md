# Regional pricing and localization

## Regional price books

Kovian displays a separate proposed price book for Brazil (BRL), Europe (EUR), the United States (USD), and Canada (CAD). The values are fixed commercial proposals and are not converted from live exchange rates.

| Market | Currency | Starter monthly / annual | Pro monthly / annual | Business monthly / annual |
|---|---|---:|---:|---:|
| Brazil | BRL | R$ 49.90 / R$ 499 | R$ 99.90 / R$ 999 | R$ 199.90 / R$ 1,999 |
| Europe | EUR | € 14.90 / € 149 | € 29.90 / € 299 | € 59.90 / € 599 |
| United States | USD | $ 17.90 / $ 179 | $ 34.90 / $ 349 | $ 69.90 / $ 699 |
| Canada | CAD | CA$ 24.90 / CA$ 249 | CA$ 44.90 / CA$ 449 | CA$ 89.90 / CA$ 899 |

Annual prices are ten monthly payments (approximately two months free). They must be reviewed against local taxes, payment fees, support costs, market fit, invoicing and refund requirements before commercial launch.

## Location and language

The landing page requests only the same-origin `GET /api/public/region` endpoint. It does not send the visitor's IP address to a third-party geolocation service. The API uses country-level edge headers only when `KOVIAN_GEOIP_TRUST_PROXY_HEADERS=true`; the default is `false`.

Only enable this setting when the production ingress overwrites client-supplied `CF-IPCountry` or `x-vercel-ip-country` headers and prevents direct untrusted access to the API. Unsupported or missing country data falls back to the browser locale. Visitors can manually change both market and language. The selected locale is stored as an optional preference and reflected in the document's `lang` attribute.

## Checkout safety

The subscription integration currently supports BRL plans only. The interface therefore sends a selected plan to OIDC/checkout only when the current market currency is BRL. Choosing a plan while viewing EUR, USD or CAD routes to the demo and displays a clear notice that international checkout is not enabled. Do not configure international billing until currency-specific provider prices, checkout session creation, webhook reconciliation, tax/invoice handling, refunds, and regional terms are implemented and tested.

Live billing remains controlled by `KOVIAN_STRIPE_LIVE_BILLING_ENABLED=false` by default and must not be enabled merely because a currency is displayed on the landing page.
