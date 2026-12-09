import axios from 'axios'
import i18n from '../i18n/config'

export interface ApiError {
  message: string
  code?: string
  status?: number
  details?: Record<string, unknown>
}

const getAuthMessageByStatus = (status: number): string | null => {
  const messages: Record<number, string> = {
    400: i18n.t('common:errors.badRequest'),
    401: i18n.t('common:errors.unauthorized'),
    403: i18n.t('common:errors.forbidden'),
    404: i18n.t('common:errors.notFound'),
    409: i18n.t('common:errors.conflict'),
    422: i18n.t('common:errors.validationError'),
    429: i18n.t('common:errors.rateLimitError'),
    500: i18n.t('common:errors.error'),
  }
  return messages[status] ?? null
}

const translateBackendError = (value?: string): string | null => {
  if (!value) return null

  const normalized = value.trim().toLowerCase().replace(/[ _-]+/g, '')
  const key = normalized.replace(/^.*:/, '').replace(/[.]/g, '')
  const knownTranslations: Record<string, string> = {
    invalidcredentials: i18n.t('auth:login.errors.invalidCredentials'),
    errorsinvalidcredentials: i18n.t('auth:login.errors.invalidCredentials'),
    unauthorized: i18n.t('common:errors.unauthorized'),
    errorsunauthorized: i18n.t('common:errors.unauthorized'),
    forbidden: i18n.t('common:errors.forbidden'),
    errorsforbidden: i18n.t('common:errors.forbidden'),
  }

  return knownTranslations[key] ?? knownTranslations[normalized] ?? null
}

export const getApiErrorMessage = (
  error: unknown,
  fallback = i18n.t('common:errors.error'),
) => {
  if (axios.isAxiosError(error)) {
    const status = error.response?.status
    const responseData = error.response?.data as
      | { message?: string; error?: string; code?: string }
      | undefined

    if (!error.response) {
      return i18n.t('common:errors.networkError')
    }

    const translatedCode = translateBackendError(responseData?.code)
    if (translatedCode) return translatedCode

    const translatedError = translateBackendError(responseData?.error)
    if (translatedError) return translatedError

    const translatedMessage = translateBackendError(responseData?.message)
    if (translatedMessage) return translatedMessage

    // Never show raw backend/i18n identifiers such as "errors.invalidCredentials".
    const backendMessage = responseData?.message ?? responseData?.error
    if (backendMessage && !/^[a-z0-9_.:-]+$/i.test(backendMessage.trim())) return backendMessage

    if (status) {
      const authMessage = getAuthMessageByStatus(status)
      if (authMessage) return authMessage
    }

    return fallback
  }

  return error instanceof Error ? error.message : fallback
}

export default { getApiErrorMessage }
