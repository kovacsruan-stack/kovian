import { useEffect, useState } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { useAuthStore } from '../store/useAuthStore'
import type { RoleName } from '../types/user.types'

type ProtectedRouteProps = {
  allowedRoles?: RoleName[]
}

const ProtectedRoute = ({ allowedRoles }: ProtectedRouteProps) => {
  const { isAuthenticated, token, roles, user, fetchCurrentUser, clearAuth } = useAuthStore()
  const location = useLocation()
  const { t } = useTranslation('common')
  const [loadError, setLoadError] = useState(false)
  const [retryCount, setRetryCount] = useState(0)

  useEffect(() => {
    if (isAuthenticated && token && !user && roles.length === 0) {
      void fetchCurrentUser()
      const timeout = setTimeout(() => setLoadError(true), 10_000)
      return () => clearTimeout(timeout)
    }
    setLoadError(false)
  }, [isAuthenticated, token, user, roles, fetchCurrentUser, retryCount])

  if (!isAuthenticated && !token) {
    return <Navigate to="/" replace state={{ from: location }} />
  }

  if (isAuthenticated && token && !user && roles.length === 0) {
    if (loadError) {
      return (
        <div className="flex min-h-[50vh] items-center justify-center">
          <div className="flex flex-col items-center gap-3 rounded-2xl bg-white px-6 py-4 text-sm text-foreground shadow-soft-lg">
            <p>{t('errors.loadFailed')}</p>
            <button
              type="button"
              onClick={() => { setLoadError(false); setRetryCount((count) => count + 1) }}
              className="rounded-xl bg-gradient-to-r from-emerald-500 to-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-soft transition-all hover:shadow-soft-md"
            >
              {t('buttons.retry')}
            </button>
          </div>
        </div>
      )
    }
    return (
      <div className="flex min-h-[50vh] items-center justify-center">
        <div className="flex items-center gap-3 rounded-2xl bg-white px-4 py-3 text-sm text-foreground shadow-soft-lg">
          <span className="inline-flex h-4 w-4 animate-spin rounded-full border-2 border-emerald-200 border-t-emerald-600" />
          {t('buttons.loading')}
        </div>
      </div>
    )
  }

  if (user && roles.length === 0) {
    return (
      <div className="flex min-h-[50vh] items-center justify-center p-4">
        <div role="alert" className="flex max-w-md flex-col items-start gap-3 rounded-2xl border border-border bg-card p-6 text-sm text-foreground shadow-soft-lg">
          <p>Não foi possível identificar o perfil desta conta. Por segurança, o acesso às áreas protegidas foi bloqueado.</p>
          <button
            type="button"
            onClick={clearAuth}
            className="rounded-xl bg-primary px-4 py-2 font-semibold text-primary-foreground"
          >
            Voltar ao início
          </button>
        </div>
      </div>
    )
  }

  if (
    allowedRoles?.length &&
    roles.length > 0 &&
    !allowedRoles.some((role) => roles.includes(role))
  ) {
    return <Navigate to="/dashboard" replace />
  }

  return <Outlet />
}

export default ProtectedRoute
