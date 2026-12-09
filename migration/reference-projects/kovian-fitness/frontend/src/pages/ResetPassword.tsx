import type { FormEvent } from 'react'
import { useEffect, useMemo, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowLeft, Eye, EyeOff, Lock, ShieldCheck } from 'lucide-react'
import LanguageSwitcher from '../components/LanguageSwitcher'
import BrandMark from '../components/BrandMark'
import { resetPassword } from '../services/auth.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const ResetPassword = () => {
  const { t } = useTranslation('auth')
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const timeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null)
  const [token, setToken] = useState(searchParams.get('token') ?? '')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)

  useEffect(() => () => {
    if (timeoutRef.current) window.clearTimeout(timeoutRef.current)
  }, [])

  const tokenPreview = useMemo(() => {
    if (!token) return t('resetPassword.noToken')
    if (token.length <= 8) return token
    return `${token.slice(0, 4)}••••${token.slice(-4)}`
  }, [token, t])

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    setSuccess(null)

    const normalizedToken = token.trim()
    if (!normalizedToken) {
      setError(t('resetPassword.noToken'))
      return
    }
    if (password.length < 8) {
      setError(t('resetPassword.errors.passwordTooShort'))
      return
    }
    if (password !== confirmPassword) {
      setError(t('resetPassword.errors.passwordMismatch'))
      return
    }

    setIsSubmitting(true)

    try {
      const response = await resetPassword({
        token: normalizedToken,
        password,
        confirmPassword,
      })
      const message = response.message || t('resetPassword.success.reset')
      setSuccess(message)
      toast.success(message)
      timeoutRef.current = window.setTimeout(() => navigate('/login', { replace: true }), 1400)
    } catch (err) {
      const message = getApiErrorMessage(err, t('resetPassword.errors.resetFailed'))
      setError(message)
      toast.error(message)
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className="relative flex min-h-screen overflow-hidden bg-[#080B0F] text-white">
      <div className="absolute right-4 top-4 z-50 sm:right-6 sm:top-6"><LanguageSwitcher /></div>

      <div className="hidden w-1/2 lg:flex lg:items-center lg:justify-center lg:border-r lg:border-white/5">
        <div className="relative w-full max-w-lg px-12">
          <div className="absolute -left-16 top-1/2 h-72 w-72 -translate-y-1/2 rounded-full bg-emerald-500/10 blur-3xl" />
          <div className="relative">
            <BrandMark className="mb-7 h-16 w-16" invert />
            <span className="text-xs font-semibold uppercase tracking-[0.24em] text-emerald-400">KOVIAN FITNESS</span>
            <h2 className="mt-4 text-4xl font-bold tracking-tight text-white">{t('resetPassword.brandTitle')}</h2>
            <p className="mt-4 max-w-md text-base leading-7 text-[#AEB7C2]">{t('resetPassword.brandDescription')}</p>
            <div className="mt-8 flex items-center gap-3 text-sm text-[#AEB7C2]">
              <ShieldCheck className="h-5 w-5 text-emerald-400" />
              <span>{t('resetPassword.securityNote')}</span>
            </div>
          </div>
        </div>
      </div>

      <div className="flex w-full items-center justify-center px-5 py-16 lg:w-1/2 lg:px-10">
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.45 }} className="w-full max-w-md">
          <div className="mb-8 lg:hidden"><BrandMark showWordmark productLabel className="h-14 w-14" /></div>

          <div className="mb-8">
            <span className="text-xs font-semibold uppercase tracking-[0.2em] text-emerald-400">KOVIAN FITNESS</span>
            <h1 className="mt-3 text-3xl font-bold tracking-tight text-white">{t('resetPassword.title')}</h1>
            <p className="mt-2 text-sm leading-6 text-[#AEB7C2]">{t('resetPassword.subtitle')}</p>
          </div>

          <div className="rounded-2xl border border-white/10 bg-[#10161D]/90 p-6 shadow-2xl shadow-black/20 backdrop-blur sm:p-7">
            <form onSubmit={handleSubmit} aria-busy={isSubmitting} className="space-y-5">
              <div className="rounded-xl border border-white/10 bg-[#080B0F] px-3.5 py-3 text-xs text-[#7F8A96]">
                {t('resetPassword.tokenPreview', { preview: tokenPreview })}
              </div>

              <div className="space-y-2">
                <label htmlFor="token" className="block text-sm font-medium text-[#D8DEE6]">{t('resetPassword.tokenLabel')}</label>
                <input id="token" value={token} onChange={(event) => setToken(event.target.value)} placeholder={t('resetPassword.tokenPlaceholder')} required className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] px-3.5 text-sm text-white outline-none transition focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" />
              </div>

              <div className="space-y-2">
                <label htmlFor="password" className="block text-sm font-medium text-[#D8DEE6]">{t('resetPassword.passwordLabel')}</label>
                <div className="relative">
                  <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7F8A96]" />
                  <input id="password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" required value={password} onChange={(event) => setPassword(event.target.value)} className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] pl-10 pr-11 text-sm text-white outline-none placeholder:text-[#6F7A87] focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" placeholder={t('resetPassword.passwordPlaceholder')} />
                  <button type="button" onClick={() => setShowPassword((value) => !value)} className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-[#7F8A96] hover:text-white" aria-label={showPassword ? t('resetPassword.hidePassword') : t('resetPassword.showPassword')}>{showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button>
                </div>
              </div>

              <div className="space-y-2">
                <label htmlFor="confirmPassword" className="block text-sm font-medium text-[#D8DEE6]">{t('resetPassword.confirmPasswordLabel')}</label>
                <div className="relative">
                  <ShieldCheck className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7F8A96]" />
                  <input id="confirmPassword" type={showConfirmPassword ? 'text' : 'password'} autoComplete="new-password" required value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] pl-10 pr-11 text-sm text-white outline-none placeholder:text-[#6F7A87] focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" placeholder={t('resetPassword.confirmPasswordPlaceholder')} />
                  <button type="button" onClick={() => setShowConfirmPassword((value) => !value)} className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-[#7F8A96] hover:text-white" aria-label={showConfirmPassword ? t('resetPassword.hideConfirmation') : t('resetPassword.showConfirmation')}>{showConfirmPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button>
                </div>
              </div>

              {error && <div role="alert" className="rounded-xl border border-red-400/20 bg-red-400/10 px-3.5 py-3 text-sm text-red-300">{error}</div>}
              {success && <div role="status" className="rounded-xl border border-emerald-400/20 bg-emerald-400/10 px-3.5 py-3 text-sm text-emerald-300">{success}</div>}

              <button type="submit" disabled={isSubmitting || !token.trim()} className="inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-[#00D68F] px-4 text-sm font-semibold text-white shadow-lg shadow-[#00D68F]/10 transition hover:brightness-105 disabled:cursor-not-allowed disabled:opacity-50">
                {isSubmitting && <span className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />}
                {isSubmitting ? t('resetPassword.submittingButton') : t('resetPassword.submitButton')}
              </button>
            </form>

            <Link to="/login" className="mt-6 inline-flex w-full items-center justify-center gap-2 text-sm font-medium text-[#00D68F] transition hover:text-white">
              <ArrowLeft className="h-4 w-4" />
              {t('resetPassword.backToLogin')}
            </Link>
          </div>
        </motion.div>
      </div>
    </div>
  )
}

export default ResetPassword
