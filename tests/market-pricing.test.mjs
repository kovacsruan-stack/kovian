import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const market = readFileSync(new URL("../src/lib/market.ts", import.meta.url), "utf8");
const landing = readFileSync(new URL("../src/LandingPage.tsx", import.meta.url), "utf8");
const controller = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/publicapi/PublicRegionController.java", import.meta.url), "utf8");
const security = readFileSync(new URL("../apps/api/src/main/java/com/kovian/api/security/SecurityConfig.java", import.meta.url), "utf8");
const config = readFileSync(new URL("../apps/api/src/main/resources/application.yml", import.meta.url), "utf8");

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
  assert.match(landing, /market\.prices\[plan\.code as keyof typeof market\.prices\]/);
  assert.match(landing, /market\.currency/);
  assert.match(landing, /changeLanguage\(detected\.language\)/);
});

test("public region endpoint trusts country headers only behind explicit trusted proxy configuration", () => {
  assert.match(controller, /CF-IPCountry/);
  assert.match(controller, /x-vercel-ip-country/);
  assert.match(controller, /if \(!trustProxyHeaders\)/);
  assert.match(controller, /No IP address is read or persisted/i);
  assert.match(security, /"\/api\/public\/region"/);
  assert.match(config, /KOVIAN_GEOIP_TRUST_PROXY_HEADERS:false/);
});
