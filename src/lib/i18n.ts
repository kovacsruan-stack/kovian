import { useCallback, useEffect, useSyncExternalStore } from "react";

export type KovianLanguage = "pt" | "en";
export type KovianLocale = "pt-BR" | "en-US" | "en-GB" | "en-CA";

type LanguageState = { language: KovianLanguage; locale: KovianLocale };

let languageState: LanguageState = { language: "pt", locale: "pt-BR" };
const languageListeners = new Set<() => void>();

function subscribeLanguage(listener: () => void) {
  languageListeners.add(listener);
  return () => languageListeners.delete(listener);
}

function getLanguageSnapshot(): LanguageState {
  return languageState;
}

function updateLanguage(next: LanguageState) {
  if (next.language === languageState.language && next.locale === languageState.locale) return;
  languageState = next;
  languageListeners.forEach(listener => listener());
}

export function useKovianLanguage() {
  const { language, locale } = useSyncExternalStore(
    subscribeLanguage,
    getLanguageSnapshot,
    getLanguageSnapshot,
  );

  useEffect(() => {
    if (typeof document !== "undefined") document.documentElement.lang = locale;
  }, [locale]);

  const changeLocale = useCallback((next: KovianLocale) => {
    updateLanguage({ locale: next, language: next === "pt-BR" ? "pt" : "en" });
  }, []);

  const changeLanguage = useCallback((next: KovianLanguage) => {
    updateLanguage({ language: next, locale: next === "pt" ? "pt-BR" : "en-US" });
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
