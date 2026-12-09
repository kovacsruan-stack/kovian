import { useEffect, useMemo, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { CheckCircle2, Mail, RotateCcw, ShieldCheck } from 'lucide-react'
import { motion } from 'framer-motion'
import LanguageSwitcher from '../components/LanguageSwitcher'
import BrandMark from '../components/BrandMark'
import { resendVerification, verifyEmail } from '../services/auth.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const VerifyEmail = () => {
  const { t } = useTranslation('auth')
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const timeoutRef = useRef<ReturnType<typeof setTimeout> | null>(null)

  const [token, setToken] = useState(searchParams.get('token') ?? '')
  const [email, setEmail] = useState(searchParams.get('email') ?? '')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [isResending, setIsResending] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)
  const [resendSuccess, setResendSuccess] = useState<string | null>(null)

  const tokenPreview = useMemo(() => {
    if (!token) return '—'
    if (token.length <= 12) return token
    return `${token.slice(0, 6)}…${token.slice(-6)}`
  }, [token])

  useEffect(() => {
    const queryToken = searchParams.get('token')
    const queryEmail = searchParams.get('email')

    if (queryToken) setToken(queryToken)
    if (queryEmail) setEmail(queryEmail)

    return () => {
      if (timeoutRef.current) window.clearTimeout(timeoutRef.current)
    }
  }, [searchParams])

  const handleVerify = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const normalizedToken = token.trim()

    if (!normalizedToken) {
      setError(t('verifyEmail.errors.verificationFailed'))
      return
    }

    setError(null)
    setSuccess(null)
    setIsSubmitting(true)

    try {
      const response = await verifyEmail({ token: normalizedToken })
      const message = response.message || t('verifyEmail.success.verified')
      setSuccess(message)
      toast.success(message)
      timeoutRef.current = window.setTimeout(() => {
        navigate('/login', { replace: true })
      }, 1800)
    } catch (err) {
      const message = getApiErrorMessage(err, t('verifyEmail.errors.verificationFailed'))
      setError(message)
      toast.error(message)
    } finally {
      setIsSubmitting(false)
    }
  }

  const handleResend = async () => {
    const normalizedEmail = email.trim()

    if (!normalizedEmail) {
      setError(t('verifyEmail.errors.emailRequired'))
      return
    }

    setError(null)
    setResendSuccess(null)
    setIsResending(true)

    try {
      const response = await resendVerification({ email: normalizedEmail })
      const message = response.message || t('verifyEmail.success.resent')
      setResendSuccess(message)
      toast.success(message)
    } catch (err) {
      const message = getApiErrorMessage(err, t('verifyEmail.errors.resendFailed'))
      setError(message)
      toast.error(message)
    } finally {
      setIsResending(false)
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
            <h2 className="mt-4 text-4xl font-bold tracking-tight text-white">{t('verifyEmail.brandTitle')}</h2>
            <p className="mt-4 max-w-md text-base leading-7 text-[#AEB7C2]">{t('verifyEmail.brandDescription')}</p>
            <div className="mt-8 flex items-center gap-3 text-sm text-[#AEB7C2]">
              <ShieldCheck className="h-5 w-5 text-emerald-400" />
              <span>{t('verifyEmail.securityNote')}</span>
            </div>
          </div>
        </div>
      </div>

      <div className="flex w-full items-center justify-center px-5 py-16 lg:w-1/2 lg:px-10">
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.45 }} className="w-full max-w-md">
          <div className="mb-8 lg:hidden"><BrandMark showWordmark productLabel className="h-14 w-14" /></div>

          <div className="mb-8">
            <span className="text-xs font-semibold uppercase tracking-[0.2em] text-emerald-400">KOVIAN FITNESS</span>
            <h1 className="mt-3 text-3xl font-bold tracking-tight text-white">{t('verifyEmail.title')}</h1>
            <p className="mt-2 text-sm leading-6 text-[#AEB7C2]">{t('verifyEmail.subtitle')}</p>
          </div>

          <div className="rounded-2xl border border-white/10 bg-[#10161D]/90 p-6 shadow-2xl shadow-black/20 backdrop-blur sm:p-7">
            <form onSubmit={handleVerify} aria-busy={isSubmitting} className="space-y-5">
              <div className="space-y-2">
                <label htmlFor="token" className="block text-sm font-medium text-[#D8DEE6]">{t('verifyEmail.tokenLabel')}</label>
                <input id="token" value={token} onChange={(event) => setToken(event.target.value)} placeholder={t('verifyEmail.tokenPlaceholder')} required className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] px-3.5 text-sm text-white outline-none transition focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" />
                <p className="text-xs text-[#7F8A96]">{t('verifyEmail.tokenPreview', { preview: tokenPreview })}</p>
              </div>

              <button type="submit" disabled={isSubmitting || !token.trim()} className="inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-[#00D68F] px-4 text-sm font-semibold text-white shadow-lg shadow-[#00D68F]/10 transition hover:brightness-105 disabled:cursor-not-allowed disabled:opacity-50">
                {isSubmitting ? <span className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" /> : <CheckCircle2 className="h-4 w-4" />}
                {isSubmitting ? t('verifyEmail.verifyingButton') : t('verifyEmail.verifyButton')}
              </button>
            </form>

            <div className="my-6 border-t border-white/10" />

            <div className="rounded-xl border border-white/10 bg-[#080B0F] p-4">
              <div className="mb-3 flex items-center gap-2 text-sm font-medium text-[#D8DEE6]">
                <Mail className="h-4 w-4 text-emerald-400" />
                {t('verifyEmail.resendSection.title')}
              </div>
              <div className="space-y-3">
                <input id="resend-email" type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder={t('verifyEmail.resendSection.emailPlaceholder')} className="h-12 w-full rounded-xl border border-white/10 bg-[#10161D] px-3.5 text-sm text-white outline-none transition focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" />
                <button type="button" disabled={isResending} onClick={handleResend} className="inline-flex h-11 w-full items-center justify-center gap-2 rounded-xl border border-white/10 bg-[#10161D] px-4 text-sm font-semibold text-[#D8DEE6] transition hover:border-emerald-400/30 hover:text-white disabled:cursor-not-allowed disabled:opacity-50">
                  {isResending ? <span className="h-4 w-4 animate-spin rounded-full border-2 border-emerald-400 border-t-transparent" /> : <RotateCcw className="h-4 w-4" />}
                  {isResending ? t('verifyEmail.resendSection.resendingButton') : t('verifyEmail.resendSection.resendButton')}
                </button>
              </div>
            </div>

            {error && <div role="alert" className="mt-5 rounded-xl border border-red-400/20 bg-red-400/10 px-3.5 py-3 text-sm text-red-300">{error}</div>}
            {success && <div role="status" className="mt-5 rounded-xl border border-emerald-400/20 bg-emerald-400/10 px-3.5 py-3 text-sm text-emerald-300">{success}</div>}
            {resendSuccess && <div role="status" className="mt-5 rounded-xl border border-emerald-400/20 bg-emerald-400/10 px-3.5 py-3 text-sm text-emerald-300">{resendSuccess}</div>}

            <Link to="/login" className="mt-5 inline-flex w-full items-center justify-center text-sm font-medium text-[#00D68F] transition hover:text-white">{t('resetPassword.backToLogin')}</Link>
          </div>
        </motion.div>
      </div>
    </div>
  )
}

export default VerifyEmail
