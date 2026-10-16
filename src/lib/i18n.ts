import { useCallback, useEffect, useState } from "react";

export type KovianLanguage = "pt" | "en";

const STORAGE_KEY = "kovian-language";
const LANGUAGE_EVENT = "kovian:language-change";

function readStoredLanguage(): KovianLanguage {
  try {
    const saved = window.localStorage.getItem(STORAGE_KEY);
    if (saved === "en" || saved === "pt") return saved;
    return typeof navigator !== "undefined" && navigator.language.toLowerCase().startsWith("en") ? "en" : "pt";
  } catch {
    // Storage can be unavailable in private browsing or under restrictive policies.
    return typeof navigator !== "undefined" && navigator.language.toLowerCase().startsWith("en") ? "en" : "pt";
  }
}

export function useKovianLanguage() {
  const [language, setLanguage] = useState<KovianLanguage>(readStoredLanguage);

  useEffect(() => {
    const synchronize = () => setLanguage(readStoredLanguage());
    window.addEventListener(LANGUAGE_EVENT, synchronize);
    window.addEventListener("storage", synchronize);
    return () => {
      window.removeEventListener(LANGUAGE_EVENT, synchronize);
      window.removeEventListener("storage", synchronize);
    };
  }, []);

  const changeLanguage = useCallback((next: KovianLanguage) => {
    // Runtime validation also protects callers that bypass TypeScript at a boundary.
    const normalized: KovianLanguage = next === "en" ? "en" : "pt";
    try {
      window.localStorage.setItem(STORAGE_KEY, normalized);
    } catch {
      // Keep the current session usable even if the preference cannot be persisted.
    }
    setLanguage(normalized);
    window.dispatchEvent(new Event(LANGUAGE_EVENT));
  }, []);

  const t = useCallback((pt: string, en: string) => language === "en" ? en : pt, [language]);
  const locale = language === "en" ? "en-US" : "pt-BR";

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

  return { language, changeLanguage, t, locale, formatMoney, formatNumber, formatDateTime, formatDate } as const;
}
