import axios, {
  type AxiosError,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import type { AuthenticationResponse } from '../types/auth.types'

// In production the static site has no same-origin /api proxy. Use the public
// KOVIAN Fitness API as the safe fallback, while still allowing VITE_API_BASE_URL to
// override it in development or future deployments.
export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL?.trim() ||
  (import.meta.env.DEV
    ? '/api/v1'
    : 'https://kovian-fitness-api-production.up.railway.app/api/v1')

const API_TIMEOUT = 30_000
let fallbackRequestId = 0
const createRequestId = () => {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  fallbackRequestId = (fallbackRequestId + 1) % 1_000_000
  return `${Date.now().toString(36)}-${fallbackRequestId.toString(36)}`
}

type RetriableRequestConfig = InternalAxiosRequestConfig & {
  _retry?: boolean
}

export const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: false,
  timeout: API_TIMEOUT,
  headers: {
    'Content-Type': 'application/json',
  },
})

const refreshApi = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: false,
  timeout: API_TIMEOUT,
  headers: {
    'Content-Type': 'application/json',
  },
})

refreshApi.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  config.headers = config.headers ?? {}
  config.headers['Cache-Control'] = 'no-store'
  config.headers['X-Request-ID'] = createRequestId()
  return config
})

let refreshPromise: Promise<string> | null = null

const clearStoredSession = () => {
  sessionStorage.removeItem('access_token')
  sessionStorage.removeItem('refresh_token')
  sessionStorage.removeItem('user')
  window.dispatchEvent(new Event('kovian:auth-cleared'))
}

const isPublicAuthPath = (url: string) =>
  url.includes('/auth/signin') ||
  url.includes('/auth/signup') ||
  url.includes('/auth/refresh-token') ||
  url.includes('/account-action/')

const shouldRedirectToLogin = () => {
  const publicPaths = [
    '/login',
    '/register',
    '/verify-email',
    '/forgot-password',
    '/reset-password',
  ]

  return !publicPaths.some((path) => window.location.pathname.includes(path))
}

const redirectToLogin = () => {
  if (shouldRedirectToLogin()) {
    window.location.href = '/login'
  }
}

const refreshAccessToken = async () => {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      const refreshToken = sessionStorage.getItem('refresh_token')

      if (!refreshToken) {
        throw new Error('Missing refresh token')
      }

      const { data } = await refreshApi.post<AuthenticationResponse>(
        '/auth/refresh-token',
        { refreshToken },
      )

      if (!data?.accessToken || !data?.refreshToken || typeof data.accessToken !== 'string' || typeof data.refreshToken !== 'string') {
        throw new Error('Invalid refresh response')
      }

      sessionStorage.setItem('access_token', data.accessToken)
      sessionStorage.setItem('refresh_token', data.refreshToken)
      window.dispatchEvent(new Event('kovian:auth-refreshed'))

      return data.accessToken
    })().finally(() => {
      refreshPromise = null
    })
  }

  return refreshPromise
}

// Request interceptor - attach JWT token
api.interceptors.request.use(
  (config: InternalAxiosRequestConfig) => {
    const token = sessionStorage.getItem('access_token')
    const requestId = createRequestId()
    const requestUrl = config.url ?? ''
    const isPublicRequest = isPublicAuthPath(requestUrl)

    const businessUnitId = localStorage.getItem('business_unit_id')
    const localAuthBypass =
      import.meta.env.DEV && import.meta.env.VITE_LOCAL_AUTH_BYPASS === 'true'

    config.headers = config.headers ?? {}
    config.headers['X-Request-ID'] = requestId
    config.headers['Cache-Control'] = 'no-store'

    if (localAuthBypass) {
      config.headers = config.headers ?? {}
      config.headers['X-KOVIAN-LOCAL-AUTH'] = 'true'
    }

    if (token && !isPublicRequest) {
      config.headers = config.headers ?? {}
      config.headers.Authorization = `Bearer ${token}`
      if (businessUnitId) config.headers['X-Business-Unit-Id'] = businessUnitId
    }

    return config
  },
  (error: AxiosError) => {
    return Promise.reject(error)
  },
)

// Response interceptor - handle errors globally
api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as RetriableRequestConfig | undefined
    const requestUrl = originalRequest?.url ?? ''

    if (
      error.response?.status === 403 &&
      error.response.data &&
      typeof error.response.data === 'object' &&
      (error.response.data as { error?: string }).error === 'PLATFORM_SUBSCRIPTION_REQUIRED' &&
      !requestUrl.includes('/platform-subscriptions')
    ) {
      if (window.location.pathname !== '/assinatura') {
        window.location.href = '/assinatura'
      }
      return Promise.reject(error)
    }

    if (
      error.response?.status === 401 &&
      originalRequest &&
      !originalRequest._retry &&
      !isPublicAuthPath(requestUrl)
    ) {
      originalRequest._retry = true

      try {
        const token = await refreshAccessToken()
        originalRequest.headers = originalRequest.headers ?? {}
        originalRequest.headers.Authorization = `Bearer ${token}`
        return api(originalRequest) as Promise<AxiosResponse>
      } catch (refreshError) {
        clearStoredSession()
        redirectToLogin()
        return Promise.reject(refreshError)
      }
    }

    return Promise.reject(error)
  },
)

export default api
