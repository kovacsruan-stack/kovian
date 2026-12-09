import { useCallback, useEffect } from "react";

export type KovianLanguage = "pt" | "en";
export type KovianLocale = "pt-BR" | "en-US" | "en-GB" | "en-CA";

function resolveLanguage(locale: KovianLocale): KovianLanguage {
  return locale.startsWith("en") ? "en" : "pt";
}

export function useKovianLanguage() {
  const locale: KovianLocale = "pt-BR";
  const language: KovianLanguage = "pt";

  useEffect(() => {
    if (typeof document !== "undefined") document.documentElement.lang = locale;
  }, [locale]);

  // The first release is intentionally Brazilian Portuguese only.
  const changeLocale = useCallback((_next: KovianLocale) => undefined, []);
  const changeLanguage = useCallback((_next: KovianLanguage) => undefined, []);
  const t = useCallback((pt: string, _en: string) => pt, []);

  const formatMoney = useCallback((amount: number, currency: string) => {
    try {
      return new Intl.NumberFormat(locale, { style: "currency", currency }).format(amount);
    } catch {
      return new Intl.NumberFormat(locale, { maximumFractionDigits: 2 }).format(amount) + " " + currency;
    }
  }, []);

  const formatNumber = useCallback((value: number, options?: Intl.NumberFormatOptions) => {
    return new Intl.NumberFormat(locale, options).format(value);
  }, []);

  const formatDateTime = useCallback((value: string | number | Date, options: Intl.DateTimeFormatOptions = { dateStyle: "medium", timeStyle: "short" }) => {
    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) return typeof value === "string" ? value : "";
    return new Intl.DateTimeFormat(locale, options).format(date);
  }, []);

  const formatDate = useCallback((value: string | number | Date, options: Intl.DateTimeFormatOptions = { dateStyle: "medium" }) => {
    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) return typeof value === "string" ? value : "";
    return new Intl.DateTimeFormat(locale, options).format(date);
  }, []);

  return {
    language: language as KovianLanguage,
    locale: locale as KovianLocale,
    changeLanguage,
    changeLocale,
    t,
    formatMoney,
    formatNumber,
    formatDateTime,
    formatDate,
  } as const;
}
