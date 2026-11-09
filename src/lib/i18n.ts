import { useCallback, useEffect, useState } from "react";

export type KovianLanguage = "pt" | "en";
export type KovianLocale = "pt-BR" | "en-US" | "en-GB" | "en-CA";

const LANGUAGE_STORAGE_KEY = "kovian-language";

function readLanguagePreference(): KovianLanguage {
  try {
    return window.localStorage.getItem(LANGUAGE_STORAGE_KEY) === "en" ? "en" : "pt";
  } catch {
    return "pt";
  }
}

export function useKovianLanguage() {
  const [language, setLanguage] = useState<KovianLanguage>(readLanguagePreference);
  const locale: KovianLocale = language === "en" ? "en-US" : "pt-BR";

  useEffect(() => {
    if (typeof document !== "undefined") document.documentElement.lang = locale;
    try {
      window.localStorage.setItem(LANGUAGE_STORAGE_KEY, language);
    } catch {
      // Language preference is optional; the application remains usable without storage.
    }
  }, [language, locale]);

  const changeLocale = useCallback((next: KovianLocale) => {
    setLanguage(next === "pt-BR" ? "pt" : "en");
  }, []);

  const changeLanguage = useCallback((next: KovianLanguage) => {
    setLanguage(next);
  }, []);

  const t = useCallback((pt: string, en: string) => language === "en" ? en : pt, [language]);

  const formatMoney = useCallback((amount: number, currency: string) => {
    try {
      return new Intl.NumberFormat(locale, { style: "currency", currency }).format(amount);
    } catch {
      return new Intl.NumberFormat(locale, { maximumFractionDigits: 2 }).format(amount) + " " + currency;
    }
  }, [locale]);

  const formatNumber = useCallback((value: number, options?: Intl.NumberFormatOptions) => {
    return new Intl.NumberFormat(locale, options).format(value);
  }, [locale]);

  const formatDateTime = useCallback((value: string | number | Date, options: Intl.DateTimeFormatOptions = { dateStyle: "medium", timeStyle: "short" }) => {
    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) return typeof value === "string" ? value : "";
    return new Intl.DateTimeFormat(locale, options).format(date);
  }, [locale]);

  const formatDate = useCallback((value: string | number | Date, options: Intl.DateTimeFormatOptions = { dateStyle: "medium" }) => {
    const date = value instanceof Date ? value : new Date(value);
    if (Number.isNaN(date.getTime())) return typeof value === "string" ? value : "";
    return new Intl.DateTimeFormat(locale, options).format(date);
  }, [locale]);

  return { language, locale, changeLanguage, changeLocale, t, formatMoney, formatNumber, formatDateTime, formatDate } as const;
}
