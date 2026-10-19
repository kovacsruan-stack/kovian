export type MarketCountry = "BR" | "US" | "CA" | "EU";
export type MarketCurrency = "BRL" | "EUR" | "USD" | "CAD";
export type PricingPlanCode = "STARTER" | "PRO" | "BUSINESS";

export type MarketConfig = {
  country: MarketCountry;
  currency: MarketCurrency;
  language: "pt" | "en";
  countryLabel: string;
  prices: Readonly<Record<PricingPlanCode, number>>;
  annualPrices: Readonly<Record<PricingPlanCode, number>>;
};

const EUROPEAN_COUNTRIES = new Set([
  "AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR",
  "HU", "IS", "IE", "IT", "LV", "LI", "LT", "LU", "MT", "NL", "NO", "PL",
  "PT", "RO", "SK", "SI", "ES", "SE", "CH", "GB", "AL", "AD", "BA", "GE",
  "ME", "MK", "MD", "MC", "SM", "RS", "TR", "UA", "VA",
]);

// Fixed regional price books. Annual prices target approximately two months free;
// these are commercial proposals, not live FX conversions or Stripe Price IDs.
const MARKETS: Record<MarketCountry, MarketConfig> = {
  BR: {
    country: "BR", currency: "BRL", language: "pt", countryLabel: "Brasil",
    prices: { STARTER: 49.9, PRO: 99.9, BUSINESS: 199.9 },
    annualPrices: { STARTER: 499, PRO: 999, BUSINESS: 1999 },
  },
  EU: {
    country: "EU", currency: "EUR", language: "en", countryLabel: "Europe",
    prices: { STARTER: 14.9, PRO: 29.9, BUSINESS: 59.9 },
    annualPrices: { STARTER: 149, PRO: 299, BUSINESS: 599 },
  },
  US: {
    country: "US", currency: "USD", language: "en", countryLabel: "United States",
    prices: { STARTER: 17.9, PRO: 34.9, BUSINESS: 69.9 },
    annualPrices: { STARTER: 179, PRO: 349, BUSINESS: 699 },
  },
  CA: {
    country: "CA", currency: "CAD", language: "en", countryLabel: "Canada",
    prices: { STARTER: 24.9, PRO: 44.9, BUSINESS: 89.9 },
    annualPrices: { STARTER: 249, PRO: 449, BUSINESS: 899 },
  },
};

export function normalizeCountryCode(value: unknown): string | null {
  if (typeof value !== "string") return null;
  const normalized = value.trim().toUpperCase();
  return /^[A-Z]{2}$/.test(normalized) && normalized !== "XX" ? normalized : null;
}

export function marketForCountry(value: unknown): MarketConfig | null {
  const country = normalizeCountryCode(value);
  if (!country) return null;
  if (country === "BR") return MARKETS.BR;
  if (country === "US") return MARKETS.US;
  if (country === "CA") return MARKETS.CA;
  if (EUROPEAN_COUNTRIES.has(country)) return MARKETS.EU;
  return null;
}

export function marketFromBrowserLanguage(language?: string | null): MarketConfig {
  const locale = (language ?? "").trim().toLowerCase();
  const country = locale.split("-")[1]?.toUpperCase();
  const market = marketForCountry(country) ?? (locale.startsWith("pt") ? MARKETS.BR : MARKETS.US);
  // Preserve the visitor's explicit browser language even when the currency is regional.
  if (locale.startsWith("pt")) return { ...market, language: "pt" };
  if (locale.startsWith("en")) return { ...market, language: "en" };
  return market;
}

/**
 * Uses only country-level geolocation supplied by the deployment's trusted edge.
 * It deliberately does not send the visitor's IP address to a third-party service.
 */
export async function detectMarket(fetcher: typeof fetch = fetch, browserLanguage?: string | null): Promise<MarketConfig> {
  try {
    const response = await fetcher("/api/public/region", {
      method: "GET",
      headers: { Accept: "application/json" },
      credentials: "omit",
      cache: "no-store",
      signal: AbortSignal.timeout(2500),
    });
    if (response.ok) {
      const data: unknown = await response.json();
      if (data && typeof data === "object" && "countryCode" in data) {
        const market = marketForCountry((data as { countryCode?: unknown }).countryCode);
        if (market) {
          const browserLocale = (browserLanguage ?? (typeof navigator !== "undefined" ? navigator.language : "")).trim().toLowerCase();
          const language = browserLocale.startsWith("pt") ? "pt" : browserLocale.startsWith("en") ? "en" : market.language;
          return { ...market, language };
        }
      }
    }
  } catch {
    // A missing geo endpoint must not block the landing page or pricing display.
  }
  return marketFromBrowserLanguage(browserLanguage ?? (typeof navigator !== "undefined" ? navigator.language : ""));
}

export const SUPPORTED_CHECKOUT_CURRENCIES = ["BRL", "EUR", "USD"] as const;
export type SupportedCheckoutCurrency = (typeof SUPPORTED_CHECKOUT_CURRENCIES)[number];

export function isCheckoutCurrencySupported(currency: MarketCurrency): currency is SupportedCheckoutCurrency {
  return currency === "BRL" || currency === "EUR" || currency === "USD";
}

export function getMarketConfig(country: MarketCountry): MarketConfig {
  return MARKETS[country];
}

export function getMarketByCurrency(currency: MarketCurrency): MarketConfig {
  if (currency === "BRL") return MARKETS.BR;
  if (currency === "EUR") return MARKETS.EU;
  if (currency === "USD") return MARKETS.US;
  return MARKETS.CA;
}
