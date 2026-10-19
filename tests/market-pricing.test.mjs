import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const market = readFileSync(new URL("../src/lib/market.ts", import.meta.url), "utf8");
const landing = readFileSync(new URL("../src/LandingPage.tsx", import.meta.url), "utf8");
const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/publicapi/PublicRegionController.java", import.meta.url), "utf8");
const security = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java", import.meta.url), "utf8");
const billing = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/billing/StripeBillingController.java", import.meta.url), "utf8");
const billingMigration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V3__tenant_billing_and_stripe_events.sql", import.meta.url), "utf8");
const config = readFileSync(new URL("../apps/api/src/main/resources/application.yml", import.meta.url), "utf8");
const regionTests = readFileSync(new URL("../apps/api/src/test/java/com/kovian/api/publicapi/PublicRegionControllerTest.java", import.meta.url), "utf8");

test("regional price books use independent BRL, EUR, USD and CAD amounts", () => {
  for (const token of ['currency: "BRL"', 'currency: "EUR"', 'currency: "USD"', 'currency: "CAD"']) assert.ok(market.includes(token), token);
  for (const amount of ["49.9", "99.9", "199.9", "14.9", "29.9", "59.9", "17.9", "34.9", "69.9", "24.9", "44.9", "89.9"]) assert.ok(market.includes(amount), amount);
});

test("country resolution groups Europe while keeping the US and Canada distinct", () => {
  assert.match(market, /EUROPEAN_COUNTRIES/);
  assert.match(market, /country === "US"/);
  assert.match(market, /country === "CA"/);
  assert.match(market, /country === "BR"/);
  assert.match(market, /marketFromBrowserLanguage/);
  assert.match(market, /normalizeCountryCode/);
  assert.match(market, /locale.startsWith\("pt"\)/);
});

test("landing page selects regional currency and supports manual country override", () => {
  assert.match(landing, /detectMarket\(\)/);
  assert.match(landing, /kovian-market-country/);
  assert.match(landing, /selectMarket/);
  assert.match(landing, /\(billingInterval === "year" \? market\.annualPrices : market\.prices\)\[plan\.code as keyof typeof market\.prices\]/);
  assert.match(landing, /market\.currency/);
  assert.match(landing, /changeLocale\(detected\.language === "pt" \? "pt-BR" : localeForMarket\(detected\.country\)\)/);
});

test("public region endpoint trusts country headers only behind explicit trusted proxy configuration", () => {
  assert.match(controller, /CF-IPCountry/);
  assert.match(controller, /x-vercel-ip-country/);
  assert.match(controller, /if \(!trustProxyHeaders\)/);
  assert.match(controller, /No IP address is read or persisted/i);
  assert.match(security, /"\/api\/public\/region"/);
  assert.match(config, /KOVIAN_GEOIP_TRUST_PROXY_HEADERS:false/);
});

const i18n = readFileSync(new URL("../src/lib/i18n.ts", import.meta.url), "utf8");

test("automatic language defaults to the browser locale until a user preference exists", () => {
  assert.match(i18n, /const savedLocale = window\.localStorage\.getItem\(LOCALE_STORAGE_KEY\)/);
  assert.match(i18n, /savedLanguage === "en"/);
  assert.match(i18n, /savedLanguage === "pt"/);
  assert.match(i18n, /localeFromBrowser\(navigator\.language\)/);
  assert.match(landing, /marketFromBrowserLanguage\(typeof navigator !== "undefined" \? navigator\.language : "pt-BR"\)/);
});

test("regional prices are fixed price books rather than live exchange-rate conversions", () => {
  const expectedMarkets = {
    BR: { currency: "BRL", prices: "STARTER: 49.9, PRO: 99.9, BUSINESS: 199.9" },
    EU: { currency: "EUR", prices: "STARTER: 14.9, PRO: 29.9, BUSINESS: 59.9" },
    US: { currency: "USD", prices: "STARTER: 17.9, PRO: 34.9, BUSINESS: 69.9" },
    CA: { currency: "CAD", prices: "STARTER: 24.9, PRO: 44.9, BUSINESS: 89.9" },
  };
  for (const [country, expected] of Object.entries(expectedMarkets)) {
    const entry = market.match(new RegExp(`\\b${country}:\\s*\\{([\\s\\S]*?)\\n\\s*\\},`))?.[1] ?? "";
    assert.ok(entry, `missing ${country} price book`);
    assert.ok(entry.includes(`currency: "${expected.currency}"`), `${country} currency mismatch`);
    assert.ok(entry.includes(`prices: { ${expected.prices} }`), `${country} monthly prices mismatch`);
  }
  assert.match(landing, /formatMoney\(\(billingInterval === "year" \? market\.annualPrices : market\.prices\)\[plan\.code as keyof typeof market\.prices\], market\.currency\)/);
});

test("geo detection only consumes country-level trusted edge metadata and never sends IP to a third party", () => {
  assert.match(market, /fetcher\("\/api\/public\/region"/);
  assert.match(market, /credentials: "omit"/);
  assert.match(market, /cache: "no-store"/);
  assert.doesNotMatch(market, /ipify|ipinfo\.io|ip-api\.com/);
  assert.match(controller, /trustProxyHeaders/);
});

test("landing hides the country/currency selector while retaining automatic regional pricing", () => {
  assert.doesNotMatch(landing, /Moeda local:|Local currency:|Alterar país\/moeda|Change country\/currency/);
  assert.match(landing, /formatMoney\(\(billingInterval === "year" \? market\.annualPrices : market\.prices\)\[plan\.code as keyof typeof market\.prices\], market\.currency\)/);
  assert.match(landing, /detectMarket\(\)/);
});

test("annual price books are centralized for all regions and are not derived from runtime FX", () => {
  for (const token of ["annualPrices:", "STARTER: 499", "PRO: 999", "BUSINESS: 1999", "STARTER: 149", "PRO: 299", "BUSINESS: 599", "STARTER: 179", "PRO: 349", "BUSINESS: 699", "STARTER: 249", "PRO: 449", "BUSINESS: 899"]) {
    assert.ok(market.includes(token), token);
  }
  assert.match(market, /Fixed regional price books/);
  assert.doesNotMatch(market, /exchangeRate|convertCurrency|fetchExchangeRate/i);
});


test("Stripe billing uses tenant-scoped authorization, server-side lookup keys and signed webhooks", () => {
  assert.match(billing, /resolveActiveMembership\(jwt, slug\)/);
  assert.match(billing, /requireBillingRole/);
  assert.match(billing, /kovian_.*lookupPlan/);
  assert.match(billing, /lookup_keys\[\]/);
  assert.match(billing, /verifySignature\(payload, signature, webhookSecret\)/);
  assert.match(billing, /Math\.abs\(Instant\.now\(\)\.getEpochSecond\(\) - epoch\) > 300/);
  assert.match(billing, /stripe_webhook_events/);
  assert.equal((billing.split("stripe_subscription_event_created_at < ?").length - 1), 3);
  assert.ok(billing.includes("stripe_subscription_event_created_at=?,updated_at=now() WHERE stripe_subscription_id=? AND stripe_subscription_event_created_at < ?"));
  assert.ok(billing.includes("stripe_subscription_event_created_at=?,updated_at=now() WHERE stripe_customer_id=? AND stripe_subscription_id IS NULL AND stripe_subscription_event_created_at < ?"));
  assert.ok(billing.includes("stripe_invoice_event_created_at < ?"));
  const billingOrderingMigration = readFileSync(new URL("../apps/api/src/main/resources/db/migration/V8__order_billing_webhook_state.sql", import.meta.url), "utf8");
  assert.ok(billingOrderingMigration.includes("stripe_subscription_event_created_at BIGINT NOT NULL DEFAULT 0"));
  assert.ok(billingOrderingMigration.includes("stripe_invoice_event_created_at BIGINT NOT NULL DEFAULT 0"));
  assert.match(security, /\/api\/tenants\/\*\/billing\/webhook/);
});

test("annual and monthly landing prices are selectable without changing the regional price book", () => {
  assert.match(landing, /useState<"month" \| "year">\("month"\)/);
  assert.match(landing, /market\.annualPrices/);
  assert.match(landing, /billed annually/);
  assert.match(landing, /setBillingInterval\("year"\)/);
});

test("geo-detected market preserves an explicit supported browser language", () => {
  assert.match(market, /const language = browserLocale\.startsWith\("pt"\) \? "pt" : browserLocale\.startsWith\("en"\) \? "en" : market\.language/);
});


test("international checkout supports BRL, EUR and USD via /billing/checkout-session without trusting browser prices", () => {
  const api = readFileSync(new URL("../src/lib/api.ts", import.meta.url), "utf8");
  const gate = readFileSync(new URL("../src/AuthGate.tsx", import.meta.url), "utf8");
  assert.match(market, /SUPPORTED_CHECKOUT_CURRENCIES = \["BRL", "EUR", "USD"\]/);
  assert.match(landing, /canSubscribe && onSignIn && isCheckoutCurrencySupported\(market\.currency\)/);
  assert.match(landing, /canSubscribe && checkoutCurrencySupported \? t\("Escolher "/);
  assert.match(landing, /\/billing\/checkout-session/);
  assert.match(api, /export function createStripeCheckoutSession\(/);
  assert.match(api, /tenantPath\(tenantSlug, "\/billing\/checkout-session"\)/);
  assert.match(billing, /@PostMapping\(\{"\/checkout", "\/checkout-session"\}\)/);
  assert.match(billing, /price\.path\("unit_amount"\)\.asLong\(-1\) <= 0/);
  assert.match(gate, /createStripeCheckoutSession\(selected\.tenantSlug, apiOptions/);
});

test("document language metadata follows the selected locale for accessibility", () => {
  const i18n = readFileSync(new URL("../src/lib/i18n.ts", import.meta.url), "utf8");
  assert.match(i18n, /document\.documentElement\.lang = locale/);
  assert.match(i18n, /\}, \[locale\]\)/);
});


test("API unit tests cover untrusted and trusted country-header handling", () => {
  assert.match(regionTests, /ignoresClientSuppliedCountryHeadersUnlessTrustedEdgeIsEnabled/);
  assert.match(regionTests, /prefersValidCloudflareCountryAndNormalizesCase/);
  assert.match(regionTests, /fallsBackToValidVercelCountryWhenCloudflareHeaderIsInvalid/);
});
