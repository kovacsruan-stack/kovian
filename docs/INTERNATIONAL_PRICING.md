# KOVIAN international pricing and localization

Updated: 2026-10-16

## Recommended launch price book

These are proposed KOVIAN list prices for market validation, not competitor prices and not prices registered with Stripe. Each market is priced independently; do not convert BRL to EUR/USD/CAD at runtime.

| Plan | Brazil monthly | Brazil annual | Europe monthly | Europe annual | US monthly | US annual | Canada monthly | Canada annual |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Starter | R$ 49.90 | R$ 499 | € 14.90 | € 149 | US$ 17.90 | US$ 179 | CA$ 24.90 | CA$ 249 |
| Pro | R$ 99.90 | R$ 999 | € 29.90 | € 299 | US$ 34.90 | US$ 349 | CA$ 44.90 | CA$ 449 |
| Business | R$ 199.90 | R$ 1,999 | € 59.90 | € 599 | US$ 69.90 | US$ 699 | CA$ 89.90 | CA$ 899 |

Annual prices are intentionally set near ten monthly payments (approximately two months free). This discount is a hypothesis to encourage annual commitment while retaining cash-flow sustainability; validate willingness to pay and churn before launch. Values are stored in src/lib/market.ts as display-price books. The current landing page still displays monthly prices only; annual billing UI and checkout mapping are not yet implemented.

## Competitor benchmark (official public pages checked 2026-10-16)

Prices are as published on vendor pages at the time checked; currencies, taxes, billing units and feature bundles differ. They are directional benchmarks, not direct equivalents.

| Competitor | Market/currency | Published price observed | Comparable capabilities | Source |
|---|---|---|---|---|
| Acuity Scheduling | US, USD | Starter US$ 20 monthly or US$ 16/month billed annually; Standard US$ 34 monthly or US$ 27/month annually; Premium US$ 61 monthly or US$ 49/month annually | Appointment scheduling, client forms, reminders, payment integrations; calendars scale 1 / 6 / 36 | https://www.acuityscheduling.com/pricing/ |
| Square Appointments | Canada, CAD | Free for one location; Plus CA$ 35/month/location; Premium CA$ 85/month/location | Booking site, staff calendars, reminders, staff management and payments; transaction processing is additional | https://squareup.com/ca/en/appointments/pricing?country_redirection=true |
| Fresha | USD on the inspected global pricing page | US$ 19.95/month for one-person businesses; US$ 14.95 per bookable team member/month for teams | Scheduling, customer management, waitlists, POS, inventory, reports and marketing; marketplace acquisition and payment fees may apply | https://www.fresha.com/pricing |
| SimplyBook.me | Multi-currency; regional page varies | Recheck country-specific current prices before publication; older observed ranges are not treated as current evidence | Booking, providers, locations and client-facing booking website | https://simplybook.me/en/pricing |

### Positioning recommendation

- Starter: owner-operated service business; one location, two staff members, core client/service records and public booking.
- Pro: growing team; five staff members, up to two locations, operational reports and basic automation.
- Business: multi-team operation; fifteen staff members, up to five locations, advanced reports and automation.
- Treat AI usage, SMS/WhatsApp delivery, payment processing, extra locations and unusually high-volume API usage as metered or explicitly capped costs. Do not promise unlimited usage before cost monitoring exists.
- KOVIAN's proposed prices sit below Acuity's mid/high tiers and below Square Canada's paid tiers, while being higher than a free/basic booking tool. Differentiated value must be the unified workspace, white-label experience and operational management—not appointment booking alone.

## Regional currency decision

- Brazil: BRL, Portuguese (pt-BR).
- European market: EUR for the initial supported market group. English is the fallback language, but do not imply that the current product is fully translated into every European language. Country-specific language packs are future work.
- United States: USD, English.
- Canada: recommend CAD rather than USD for local pricing. Square's Canadian page prices by location in CAD; local currency reduces conversion ambiguity. Offer English and French as intended language options for Canada, but French localization is not implemented yet in the current pt/en language union.
- The UI should say that displayed currency is a regional quote, not proof of the currency that checkout will charge. The final checkout must use a server-resolved price for that currency.
- Manual market/language selection must override the IP-derived suggestion and persist. Browser locale is a fallback, not an authoritative country signal.

## Region and language behavior

- The landing page calls GET /api/public/region and uses a country code provided by the deployment edge.
- The API accepts Cloudflare CF-IPCountry or Vercel x-vercel-ip-country only when KOVIAN_GEOIP_TRUST_PROXY_HEADERS=true.
- Enable that variable only when the trusted ingress overwrites the corresponding headers. Do not enable it when clients can send arbitrary headers directly to the API.
- The API returns only a country code; it does not read, retain, or forward the visitor IP to a third-party geolocation service.
- If trusted edge country data is not available, the site falls back to the browser locale. Visitors can manually select Brazil, Europe, United States, or Canada.
- The market choice is stored locally. The language choice is separate and remains manually adjustable. Portuguese browser locales remain Portuguese even when the currency is EUR.
- Countries outside the supported market map fall back to the browser language and a default market until additional localized price books are approved.
- Current localization coverage is partial; do not market the application as fully translated until all routes, forms, validation messages, API errors, email templates and accessibility labels have been translated and tested.

## Stripe architecture and release gates

1. Create separate Stripe Price objects for each valid plan × currency × interval combination (3 plans × 4 currencies × 2 intervals = 24 Prices), where the Stripe account and product configuration support the currency. Keep exact Price IDs in server-side configuration or a database table; never accept a Price ID or amount from the browser.
2. Backend checkout input should accept only a plan code and interval. Resolve the tenant/workspace from authenticated server-side membership, derive the allowed market from saved billing country or a validated account choice, and map to an allowlisted Stripe Price ID. A visitor's IP can suggest a display market but must not determine an authenticated customer's billing address or tax location.
3. Persist Stripe customer/subscription IDs against the workspace with uniqueness constraints. Verify webhook signatures against the raw request body, store processed event IDs under a unique constraint, acknowledge duplicates safely, and make handlers idempotent.
4. Process subscription lifecycle events (checkout.session.completed, customer.subscription.created/updated/deleted, invoice.paid, invoice.payment_failed, and relevant refund/dispute events) by re-fetching authoritative Stripe objects when event ordering is ambiguous. Entitlements must derive from server-side subscription state, not the success redirect.
5. Store billing status separately from workspace authorization. Define explicit states for trialing, active, past_due, unpaid, canceled and incomplete; decide grace periods and access downgrade policy before release.
6. Use Stripe test mode and test Price IDs/webhooks for all supported currencies. Do not use live keys or trigger real charges during development. Do not deploy or enable production billing without explicit owner approval.

## Taxes, processing costs and annual billing

- Stripe processing rates depend on the account country, payment method and cross-border transaction. Verify current official pricing for the actual KOVIAN Stripe account country; do not assume one rate applies to Brazil, the EU, US and Canada.
- Confirm EU VAT and OSS obligations, Canadian federal/provincial sales taxes, and Brazilian tax/invoicing requirements with qualified tax advice. Checkout must state whether tax is included or added.
- Annual plans reduce payment frequency and can improve cash flow, but refunds, proration, cancellation, and entitlement timing need explicit policies. Do not implement annual discounts as a frontend-only calculation.
- Before release, test checkout, renewals, failed/late payments, cancellation, refunds, duplicate/out-of-order webhooks, tax display, and currency consistency end to end.

## Current implementation status

- Regional monthly display prices are centralized in src/lib/market.ts.
- Annual regional amounts are present in the same config as proposed values, but annual selection/display and server-side checkout resolution are not implemented.
- The current branch inspection did not find the claimed Stripe dependency, Stripe controller, or V3 billing migration in the PR's changed-file list. Treat Stripe integration as not yet present in the inspected branch until those files are added and verified.
- Display prices are not registered payment prices, and the frontend canSubscribe path must not be treated as evidence of working subscription checkout.
