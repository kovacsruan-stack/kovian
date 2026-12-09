import type { FormEvent } from 'react'
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Lock, Mail, ArrowRight, Eye, EyeOff } from 'lucide-react'
import axios from 'axios'
import BrandMark from '../components/BrandMark'
import LanguageSwitcher from '../components/LanguageSwitcher'
import { login } from '../services/auth.service'
import { getMyClientProfile } from '../services/profile.service'
import { getCurrentUser } from '../services/user.service'
import { normalizeRoles, useAuthStore } from '../store/useAuthStore'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const Login = () => {
  const { t } = useTranslation('auth')
  const navigate = useNavigate()
  const { setAuth, clearAuth, token, isAuthenticated, user, fetchCurrentUser } = useAuthStore()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const localAuthBypass = import.meta.env.DEV && import.meta.env.VITE_LOCAL_AUTH_BYPASS === 'true'

  useEffect(() => {
    if (localAuthBypass) {
      setAuth('local-dev-bypass', null, null)
      navigate('/dashboard', { replace: true })
      return
    }
    if (isSubmitting) return
    if ((isAuthenticated || token) && user && !error) {
      navigate('/dashboard', { replace: true })
      return
    }
    if ((isAuthenticated || token) && !user) void fetchCurrentUser()
  }, [isAuthenticated, navigate, token, user, error, isSubmitting, localAuthBypass, setAuth, fetchCurrentUser])

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError(null)
    setIsSubmitting(true)
    clearAuth()
    let sessionCreated = false
    try {
      const auth = await login({ email: email.trim(), password })
      setAuth(auth.accessToken, auth.refreshToken, null)
      sessionCreated = true
      const user = await getCurrentUser()
      setAuth(auth.accessToken, auth.refreshToken, user)
      const roles = normalizeRoles(user.roles)
      if (roles.includes('ADMIN') || roles.includes('TRAINER')) {
        navigate('/dashboard', { replace: true })
        return
      }
      if (!roles.includes('CLIENT')) {
        clearAuth()
        setError(t('login.errors.profileError'))
        return
      }
      try {
        await getMyClientProfile()
        navigate('/dashboard', { replace: true })
      } catch (profileErr) {
        if (axios.isAxiosError(profileErr) && profileErr.response?.status === 404) navigate('/onboarding', { replace: true })
        else {
          clearAuth()
          setError(t('login.errors.profileError'))
        }
      }
    } catch (err) {
      if (sessionCreated) clearAuth()
      const message = getApiErrorMessage(err, t('login.errors.invalidCredentials'))
      setError(message)
      toast.error(message)
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className="relative flex min-h-screen bg-slate-50 text-slate-900">
      <div className="absolute right-4 top-4 z-50 sm:right-6 sm:top-6"><LanguageSwitcher /></div>
      <div className="relative hidden w-1/2 overflow-hidden bg-gradient-to-br from-emerald-50 via-white to-teal-50 lg:flex lg:flex-col lg:items-center lg:justify-center">
        <div className="absolute inset-0 bg-[url('data:image/svg+xml,%3Csvg%20width%3D%2260%22%20height%3D%2260%22%20viewBox%3D%220%200%2060%2060%22%20xmlns%3D%22http%3A%2F%2Fwww.w3.org%2F2000%2Fsvg%22%3E%3Cg%20fill%3D%22none%22%20fill-rule%3D%22evenodd%22%3E%3Cg%20fill%3D%22%23ffffff%22%20fill-opacity%3D%220.05%22%3E%3Cpath%20d%3D%22M36%2034v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6%2034v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6%204V0H4v4H0v2h4v-2H6z%22%2F%3E%3C%2Fg%3E%3C%2Fg%3E%3C%2Fsvg%3E')] opacity-30" />
        <div className="relative z-10 text-center"><BrandMark className="mx-auto mb-6 h-20 w-20" invert /><h2 className="text-3xl font-bold tracking-tight text-slate-900">KOVIAN FITNESS</h2><p className="mt-3 max-w-sm text-slate-600">{t('login.brandDescription')}</p></div>
        <div className="absolute bottom-20 left-20 h-32 w-32 rounded-full border border-emerald-900/10" /><div className="absolute bottom-32 left-32 h-20 w-20 rounded-full border border-emerald-900/10" /><div className="absolute right-20 top-20 h-24 w-24 rounded-full border border-emerald-900/10" />
      </div>
      <div className="flex w-full items-center justify-center px-4 py-12 lg:w-1/2"><motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.5 }} className="w-full max-w-md">
        <div className="mb-8 text-center lg:hidden"><BrandMark showWordmark productLabel className="mx-auto h-16 w-16" /></div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">{t('login.title')}</h1><p className="mt-2 text-sm text-slate-600">{t('login.subtitle')}</p>
        <form onSubmit={handleSubmit} aria-busy={isSubmitting} className="mt-8 space-y-5">
          <div><label htmlFor="email" className="block text-sm font-medium text-slate-700">{t('login.emailLabel')}</label><div className="relative mt-1.5"><Mail className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" /><input id="email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="h-11 w-full rounded-xl border border-slate-200 bg-white pl-10 pr-4 text-sm text-slate-900 shadow-sm transition-all placeholder:text-slate-400 focus:border-emerald-500 focus:outline-none focus:ring-4 focus:ring-emerald-500/10" placeholder={t('login.emailPlaceholder')} /></div></div>
          <div><label htmlFor="password" className="block text-sm font-medium text-[#D8DEE6]">{t('login.passwordLabel')}</label><div className="relative mt-1.5"><Lock className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" /><input id="password" type={showPassword ? "text" : "password"} autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} className="h-11 w-full rounded-xl border border-slate-200 bg-white pl-10 pr-11 text-sm text-slate-900 shadow-sm transition-all placeholder:text-slate-400 focus:border-emerald-500 focus:outline-none focus:ring-4 focus:ring-emerald-500/10" placeholder={t('login.passwordPlaceholder')} /><button type="button" onClick={() => setShowPassword((value) => !value)} className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-slate-500 hover:text-slate-900" aria-label={showPassword ? t('login.hidePassword') : t('login.showPassword')}>{showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></div></div>
          {error && <div role="alert" className="rounded-xl border border-red-400/20 bg-red-400/10 px-4 py-3 text-sm text-red-300">{error}</div>}
          <button type="submit" disabled={isSubmitting} className="flex h-11 w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 text-sm font-semibold text-white shadow-sm shadow-emerald-900/10 transition-all hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50">{isSubmitting && <span className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />}{isSubmitting ? t('login.submittingButton') : t('login.submitButton')}{!isSubmitting && <ArrowRight className="h-4 w-4" />}</button>
        </form>
        <div className="mt-6 text-center text-sm text-slate-600"><Link to="/forgot-password" className="font-semibold text-emerald-700 hover:text-emerald-800">{t('login.forgotPassword')}</Link></div>
        <p className="mt-8 text-center text-sm text-slate-600">{t('login.noAccount')}{' '}<Link to="/register" className="font-semibold text-emerald-700 hover:text-emerald-800">{t('login.createAccount')}</Link></p>
      </motion.div></div>
    </div>
  )
}
export default Login
