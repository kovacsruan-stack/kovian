import { useState } from 'react'
import type { FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { useNavigate, Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Mail, Lock, ArrowRight, Eye, EyeOff } from 'lucide-react'
import BrandMark from '../components/BrandMark'
import LanguageSwitcher from '../components/LanguageSwitcher'
import { register } from '../services/auth.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const Register = () => {
  const { t } = useTranslation('auth')
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [showConfirmPassword, setShowConfirmPassword] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  const validate = () => {
    if (!email || !password || !confirmPassword) { setError(t('register.errors.allFieldsRequired')); return false }
    if (password.length < 8) { setError(t('register.errors.passwordTooShort')); return false }
    if (password !== confirmPassword) { setError(t('register.errors.passwordMismatch')); return false }
    return true
  }

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    setError(null)
    if (!validate()) return
    setIsSubmitting(true)
    try {
      await register({ email, password, confirmPassword })
      navigate('/verify-email', { replace: true, state: { email } })
    } catch (err) {
      const message = getApiErrorMessage(err, t('register.errors.registrationFailed'))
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
            <h2 className="mt-4 text-4xl font-bold tracking-tight text-white">{t('register.brandTitle')}</h2>
            <p className="mt-4 max-w-md text-base leading-7 text-[#AEB7C2]">{t('register.brandDescription')}</p>
          </div>
        </div>
      </div>
      <div className="flex w-full items-center justify-center px-5 py-14 lg:w-1/2 lg:px-10">
        <motion.div initial={{ opacity: 0, y: 16 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.45 }} className="w-full max-w-md">
          <div className="mb-8 lg:hidden"><BrandMark showWordmark productLabel className="h-14 w-14" /></div>
          <div className="mb-8">
            <span className="text-xs font-semibold uppercase tracking-[0.2em] text-emerald-400">KOVIAN FITNESS</span>
            <h1 className="mt-3 text-3xl font-bold tracking-tight text-white">{t('register.title')}</h1>
            <p className="mt-2 text-sm leading-6 text-[#AEB7C2]">{t('register.subtitle')}</p>
          </div>
          <div className="rounded-2xl border border-white/10 bg-[#10161D]/90 p-6 shadow-2xl shadow-black/20 backdrop-blur sm:p-7">
            <form onSubmit={handleSubmit} aria-busy={isSubmitting} className="space-y-5">
              <div>
                <label htmlFor="email" className="mb-2 block text-sm font-medium text-[#D8DEE6]">{t('register.emailLabel')}</label>
                <div className="relative"><Mail className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7F8A96]" /><input id="email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] pl-10 pr-4 text-sm text-white outline-none placeholder:text-[#6F7A87] focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" placeholder={t('register.emailPlaceholder')} /></div>
              </div>
              <div>
                <label htmlFor="password" className="mb-2 block text-sm font-medium text-[#D8DEE6]">{t('register.passwordLabel')}</label>
                <div className="relative"><Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7F8A96]" /><input id="password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" required value={password} onChange={(e) => setPassword(e.target.value)} className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] pl-10 pr-11 text-sm text-white outline-none placeholder:text-[#6F7A87] focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" placeholder={t('register.passwordPlaceholder')} /><button type="button" onClick={() => setShowPassword((value) => !value)} className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-[#7F8A96] hover:text-white" aria-label={showPassword ? t('register.hidePassword') : t('register.showPassword')}>{showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></div>
              </div>
              <div>
                <label htmlFor="confirmPassword" className="mb-2 block text-sm font-medium text-[#D8DEE6]">{t('register.confirmPasswordLabel')}</label>
                <div className="relative"><Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#7F8A96]" /><input id="confirmPassword" type={showConfirmPassword ? 'text' : 'password'} autoComplete="new-password" required value={confirmPassword} onChange={(e) => setConfirmPassword(e.target.value)} className="h-12 w-full rounded-xl border border-white/10 bg-[#080B0F] pl-10 pr-11 text-sm text-white outline-none placeholder:text-[#6F7A87] focus:border-emerald-400/60 focus:ring-2 focus:ring-emerald-500/10" placeholder={t('register.confirmPasswordPlaceholder')} /><button type="button" onClick={() => setShowConfirmPassword((value) => !value)} className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-lg text-[#7F8A96] hover:text-white" aria-label={showConfirmPassword ? t('register.hideConfirmation') : t('register.showConfirmation')}>{showConfirmPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></div>
              </div>
              {error && <div role="alert" className="rounded-xl border border-red-400/20 bg-red-400/10 px-3.5 py-3 text-sm text-red-300">{error}</div>}
              <button type="submit" disabled={isSubmitting} className="flex h-12 w-full items-center justify-center gap-2 rounded-xl bg-[#00D68F] text-sm font-semibold text-white shadow-lg shadow-[#00D68F]/10 transition hover:brightness-105 disabled:cursor-not-allowed disabled:opacity-50">
                {isSubmitting && <span className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />}{isSubmitting ? t('register.submittingButton') : t('register.submitButton')}{!isSubmitting && <ArrowRight className="h-4 w-4" />}
              </button>
            </form>
            <p className="mt-6 text-center text-sm text-[#AEB7C2]">{t('register.haveAccount')}{' '}<Link to="/login" className="font-semibold text-[#00D68F] transition hover:text-white">{t('register.signIn')}</Link></p>
          </div>
        </motion.div>
      </div>
    </div>
  )
}

export default Register
