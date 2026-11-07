import { useCallback, useEffect } from "react";

export type KovianLanguage = "pt" | "en";
export type KovianLocale = "pt-BR" | "en-US" | "en-GB" | "en-CA";

const STORAGE_KEY = "kovian-language";
const LOCALE_STORAGE_KEY = "kovian-locale";
const LANGUAGE_EVENT = "kovian:language-change";

function isKovianLocale(value: string | null): value is KovianLocale {
  return value === "pt-BR" || value === "en-US" || value === "en-GB" || value === "en-CA";
}

function languageForLocale(locale: KovianLocale): KovianLanguage {
  return locale === "pt-BR" ? "pt" : "en";
}

function localeFromBrowser(language: string): KovianLocale {
  const normalized = language.toLowerCase();
  if (normalized.startsWith("pt")) return "pt-BR";
  if (normalized === "en-gb" || normalized.startsWith("en-gb-")) return "en-GB";
  if (normalized === "en-ca" || normalized.startsWith("en-ca-")) return "en-CA";
  return "en-US";
}

function readStoredLocale(): KovianLocale {
  try {
    const savedLocale = window.localStorage.getItem(LOCALE_STORAGE_KEY);
    if (isKovianLocale(savedLocale)) return savedLocale;
    const savedLanguage = window.localStorage.getItem(STORAGE_KEY);
    if (savedLanguage === "en") return "en-US";
    if (savedLanguage === "pt") return "pt-BR";
    return typeof navigator !== "undefined" ? localeFromBrowser(navigator.language) : "pt-BR";
  } catch {
    return typeof navigator !== "undefined" ? localeFromBrowser(navigator.language) : "pt-BR";
  }
}

export function useKovianLanguage() {
  const locale: KovianLocale = "pt-BR";
  const language: KovianLanguage = "pt";

  useEffect(() => {
    if (typeof document !== "undefined") document.documentElement.lang = locale;
  }, []);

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

  return { language, locale, changeLanguage, changeLocale, t, formatMoney, formatNumber, formatDateTime, formatDate } as const;
}
