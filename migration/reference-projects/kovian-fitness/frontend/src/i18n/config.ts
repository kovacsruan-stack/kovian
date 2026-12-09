import i18n from 'i18next'
import { initReactI18next } from 'react-i18next'
import LanguageDetector from 'i18next-browser-languagedetector'
import HttpBackend from 'i18next-http-backend'

const supportedLanguages = ['pt-BR', 'en'] as const

void i18n
  .use(HttpBackend)
  .use(LanguageDetector)
  .use(initReactI18next)
  .init({
    fallbackLng: ['pt-BR', 'en'],
    supportedLngs: supportedLanguages,
    load: 'currentOnly',
    lng: 'pt-BR',
    defaultNS: 'common',
    ns: [
      'common',
      'auth',
      'landing',
      'dashboard',
      'profile',
      'navigation',
      'validation',
      'progress',
      'sessions',
      'trainers',
      'notifications',
      'memberships',
      'analytics',
      'admin',
      'onboarding',
      'nutrition',
      'workouts',
    ],
    backend: {
      loadPath: '/locales/{{lng}}/{{ns}}.json',
    },
    detection: {
      order: ['localStorage', 'navigator'],
      caches: ['localStorage'],
      lookupLocalStorage: 'i18nextLng',
      convertDetectedLanguage: (language: string) => {
        const normalized = language.trim().toLowerCase()
        if (normalized === 'pt' || normalized.startsWith('pt-')) return 'pt-BR'
        if (normalized === 'en' || normalized.startsWith('en-')) return 'en'
        return 'pt-BR'
      },
    },
    interpolation: {
      escapeValue: false,
    },
    react: {
      useSuspense: false,
    },
  })

export default i18n
