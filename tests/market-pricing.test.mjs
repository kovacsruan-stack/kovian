import test from "node:test";
import assert from "node:assert/strict";
import { getMarketConfig, marketForCountry, marketFromBrowserLanguage, normalizeCountryCode } from "../src/lib/market.ts";

test("regional price books use independent BRL, EUR, USD and CAD amounts", () => {
  assert.deepEqual(getMarketConfig("BR").prices, { STARTER: 49.9, PRO: 99.9, BUSINESS: 199.9 });
  assert.deepEqual(getMarketConfig("EU").prices, { STARTER: 14.9, PRO: 29.9, BUSINESS: 59.9 });
  assert.deepEqual(getMarketConfig("US").prices, { STARTER: 17.9, PRO: 34.9, BUSINESS: 69.9 });
  assert.deepEqual(getMarketConfig("CA").prices, { STARTER: 24.9, PRO: 44.9, BUSINESS: 89.9 });
  assert.equal(getMarketConfig("BR").currency, "BRL");
  assert.equal(getMarketConfig("EU").currency, "EUR");
  assert.equal(getMarketConfig("US").currency, "USD");
  assert.equal(getMarketConfig("CA").currency, "CAD");
});

test("country resolution groups European countries and keeps US and Canada distinct", () => {
  assert.equal(marketForCountry("PT")?.country, "EU");
  assert.equal(marketForCountry("DE")?.currency, "EUR");
  assert.equal(marketForCountry("US")?.currency, "USD");
  assert.equal(marketForCountry("CA")?.currency, "CAD");
  assert.equal(marketForCountry("BR")?.language, "pt");
  assert.equal(marketForCountry("ZZ"), null);
  assert.equal(marketForCountry("XX"), null);
  assert.equal(normalizeCountryCode(" ca "), "CA");
  assert.equal(normalizeCountryCode("not-a-country"), null);
});

test("browser language is a fallback when trusted edge geolocation is unavailable", () => {
  assert.equal(marketFromBrowserLanguage("pt-BR").country, "BR");
  assert.equal(marketFromBrowserLanguage("en-CA").currency, "CAD");
  assert.equal(marketFromBrowserLanguage("de-DE").currency, "EUR");
  assert.equal(marketFromBrowserLanguage("en-US").currency, "USD");
});

test("public region endpoint trusts country headers only behind explicit trusted proxy configuration", () => {
  const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/publicapi/PublicRegionController.java", import.meta.url), "utf8");
  const security = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java", import.meta.url), "utf8");
  const config = readFileSync(new URL("../apps/api/src/main/resources/application.yml", import.meta.url), "utf8");
  assert.match(controller, /CF-IPCountry/);
  assert.match(controller, /x-vercel-ip-country/);
  assert.match(controller, /if \(!trustProxyHeaders\)/);
  assert.match(controller, /does not read or persist/i);
  assert.match(security, /"\/api\/public\/region"/);
  assert.match(config, /KOVIAN_GEOIP_TRUST_PROXY_HEADERS:false/);
});
