import { useCallback, useEffect, useState } from "react";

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
  const [locale, setLocale] = useState<KovianLocale>(readStoredLocale);
  const language = languageForLocale(locale);

  useEffect(() => {
    if (typeof document !== "undefined") document.documentElement.lang = locale;
  }, [locale]);

  useEffect(() => {
    const synchronize = () => setLocale(readStoredLocale());
    window.addEventListener(LANGUAGE_EVENT, synchronize);
    window.addEventListener("storage", synchronize);
    return () => {
      window.removeEventListener(LANGUAGE_EVENT, synchronize);
      window.removeEventListener("storage", synchronize);
    };
  }, []);

  const changeLocale = useCallback((next: KovianLocale) => {
    const normalized: KovianLocale = isKovianLocale(next) ? next : "pt-BR";
    try {
      window.localStorage.setItem(LOCALE_STORAGE_KEY, normalized);
      window.localStorage.setItem(STORAGE_KEY, languageForLocale(normalized));
    } catch {
      // Keep the current session usable even if the preference cannot be persisted.
    }
    setLocale(normalized);
    window.dispatchEvent(new Event(LANGUAGE_EVENT));
  }, []);

  const changeLanguage = useCallback((next: KovianLanguage) => {
    changeLocale(next === "en" ? "en-US" : "pt-BR");
  }, [changeLocale]);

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
