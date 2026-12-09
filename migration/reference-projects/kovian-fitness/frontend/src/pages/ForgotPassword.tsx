import type { FormEvent } from 'react'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import LanguageSwitcher from '../components/LanguageSwitcher'
import { ArrowLeft, Mail, Send } from 'lucide-react'
import BrandMark from '../components/BrandMark'
import { forgotPassword } from '../services/auth.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const ForgotPassword = () => {
  const { t } = useTranslation('auth')
  const [email, setEmail] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState<string | null>(null)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    setSuccess(null)
    setIsSubmitting(true)

    try {
      const response = await forgotPassword({ email: email.trim() })
      const message =
        response.message ||
        t('forgotPassword.success.sent')
      setSuccess(message)
      toast.success(message)
    } catch (err) {
      const message = getApiErrorMessage(
        err,
        t('forgotPassword.errors.sendFailed'),
      )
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
            <h2 className="mt-4 text-4xl font-bold tracking-tight text-white">{t('forgotPassword.brandTitle')}</h2>
            <p className="mt-4 max-w-md text-base leading-7 text-[#AEB7C2]">{t('forgotPassword.brandDescription')}</p>
          </div>
        </div>
      </div>
      <div className="flex w-full items-center justify-center px-5 py-20 lg:w-1/2 lg:px-10">
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.45 }} className="w-full max-w-md">
          <div className="mb-8 lg:hidden"><BrandMark showWordmark productLabel className="h-14 w-14" /></div>
          <div className="mb-8">
            <span className="text-xs font-semibold uppercase tracking-[0.2em] text-emerald-400">KOVIAN FITNESS</span>
            <h1 className="mt-3 text-3xl font-bold tracking-tight text-white">{t('forgotPassword.title')}</h1>
            <p className="mt-2 text-sm leading-6 text-[#AEB7C2]">{t('forgotPassword.subtitle')}</p>
          </div>
          <div className="rounded-2xl border border-white/10 bg-[#10161D]/90 p-6 shadow-2xl shadow-black/20 backdrop-blur sm:p-7">
            <form onSubmit={handleSubmit} aria-busy={isSubmitting} className="space-y-5">
              <div className="space-y-2">
                <label htmlFor="email" className="block text-sm font-medium text-[#D8DEE6]">{t('forgotPassword.emailLabel')}</label>
                <div className="relative">
                  <Mail className="absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7F8A96]" />
                  <input id="email" type="email" autoComplete="email" required value={email} onChange={(event) => setEmail(event.target.value)} className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] pl-10 pr-4 text-sm text-white outline-none transition focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" placeholder={t('forgotPassword.emailPlaceholder')} />
                </div>
              </div>
              {error && <div role="alert" className="rounded-xl border border-red-400/20 bg-red-400/10 px-3.5 py-3 text-sm text-red-300">{error}</div>}
              {success && <div role="status" aria-live="polite" className="rounded-xl border border-emerald-400/20 bg-emerald-400/10 px-3.5 py-3 text-sm text-emerald-300">{success}</div>}
              <button type="submit" disabled={isSubmitting} className="inline-flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-[#00D68F] px-4 text-sm font-semibold text-white shadow-lg shadow-[#00D68F]/10 transition hover:brightness-105 disabled:cursor-not-allowed disabled:opacity-50">
                {isSubmitting ? <span className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" /> : <Send className="h-4 w-4" />}
                <span>{isSubmitting ? t('forgotPassword.submittingButton') : t('forgotPassword.submitButton')}</span>
              </button>
            </form>
            <Link to="/login" className="mt-5 inline-flex w-full items-center justify-center gap-2 text-sm font-medium text-[#00D68F] transition hover:text-white">
              <ArrowLeft className="h-4 w-4" />{t('forgotPassword.backToLogin')}
            </Link>
          </div>
        </motion.div>
      </div>
    </div>
  )
}

export default ForgotPassword
