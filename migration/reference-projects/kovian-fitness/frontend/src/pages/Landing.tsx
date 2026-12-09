import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import {
  Activity,
  ArrowRight,
  BarChart3,
  CheckCircle2,
  ChevronRight,
  Heart,
  Menu,
  Target,
  TrendingUp,
  Users,
  X,
  Zap,
} from 'lucide-react'
import LanguageSwitcher from '../components/LanguageSwitcher'
import BrandMark from '../components/BrandMark'
import { KOVIAN_BRAND } from '../config/kovian-brand'

const fadeUp = {
  hidden: { opacity: 0, y: 30 },
  visible: { opacity: 1, y: 0 },
}

const stagger = {
  visible: { transition: { staggerChildren: 0.12 } },
}

const Landing = () => {
  const { t } = useTranslation('landing')
  const [isMenuOpen, setIsMenuOpen] = useState(false)
  const brand = KOVIAN_BRAND

  return (
    <div className="min-h-screen bg-[#080B0F] text-white" data-product={brand.productName}>
      <header className="sticky top-0 z-50 border-b border-white/10 bg-[#080B0F]/95 backdrop-blur-xl">
        <div className="mx-auto flex h-[72px] w-full max-w-7xl items-center justify-between gap-3 px-4 sm:px-6">
          <Link to="/" className="shrink-0" aria-label="KOVIAN Fitness" onClick={() => setIsMenuOpen(false)}>
            <BrandMark showWordmark productLabel className="h-11 w-11 sm:h-12 sm:w-12" />
          </Link>

          <nav className="hidden items-center gap-2 md:flex" aria-label="Primary navigation">
            <LanguageSwitcher />
            <Link
              to="/login"
              className="inline-flex h-10 items-center justify-center rounded-xl px-4 text-sm font-semibold text-[#AEB7C2] transition-colors hover:text-white"
            >
              {t('header.signIn')}
            </Link>
            <Link
              to="/register"
              className="inline-flex h-10 items-center justify-center rounded-xl bg-[#00D68F] px-5 text-sm font-bold text-[#06120E] shadow-lg shadow-[#00D68F]/15 transition-all hover:brightness-110"
            >
              {t('header.getStarted')}
            </Link>
          </nav>

          <div className="flex items-center gap-2 md:hidden">
            <LanguageSwitcher />
            <button
              type="button"
              onClick={() => setIsMenuOpen((open) => !open)}
              className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-[#10161D] text-white"
              aria-label={isMenuOpen ? 'Fechar menu' : 'Abrir menu'}
              aria-expanded={isMenuOpen}
              aria-controls="mobile-navigation"
            >
              {isMenuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>
        </div>

        {isMenuOpen && (
          <div
            id="mobile-navigation"
            className="border-t border-white/10 bg-[#080B0F] px-4 py-3 shadow-2xl md:hidden"
          >
            <nav className="mx-auto flex max-w-7xl flex-col gap-2" aria-label="Mobile navigation">
              <Link
                to="/login"
                onClick={() => setIsMenuOpen(false)}
                className="flex min-h-12 items-center justify-between rounded-xl border border-white/10 bg-[#10161D] px-4 text-sm font-semibold text-white"
              >
                <span>{t('header.signIn')}</span>
                <ArrowRight className="h-4 w-4 text-[#00D68F]" />
              </Link>
              <Link
                to="/register"
                onClick={() => setIsMenuOpen(false)}
                className="flex min-h-12 items-center justify-between rounded-xl bg-[#00D68F] px-4 text-sm font-bold text-[#06120E]"
              >
                <span>{t('header.getStarted')}</span>
                <ArrowRight className="h-4 w-4" />
              </Link>
            </nav>
          </div>
        )}
      </header>

      <section className="relative overflow-hidden bg-[#080B0F]">
        <div className="absolute right-0 top-0 h-96 w-96 rounded-full bg-[#00D68F]/10 blur-3xl" />
        <div className="absolute -bottom-20 left-0 h-72 w-72 rounded-full bg-[#10161D] blur-3xl" />
        <div className="container relative mx-auto px-4 py-16 md:px-6 md:py-32 lg:py-40">
          <div className="grid items-center gap-12 lg:grid-cols-2">
            <div>
              <div>
                <span className="inline-flex max-w-full items-center gap-2 rounded-full border border-[#00D68F]/30 bg-[#10161D] px-4 py-2 text-sm font-medium text-[#00D68F]">
                  <Zap className="h-4 w-4 shrink-0" />
                  <span>{t('hero.badge')}</span>
                </span>
              </div>
              <h1 className="mt-6 text-4xl font-bold leading-[1.08] tracking-[-0.03em] text-white md:text-5xl lg:text-6xl">
                {t('hero.title')}{' '}
                <span className="bg-gradient-to-r from-[#00D68F] to-[#7FFFD4] bg-clip-text text-transparent">
                  {t('hero.titleHighlight')}
                </span>
              </h1>
              <p className="mt-6 max-w-lg text-lg leading-8 text-[#AEB7C2]">
                {t('hero.subtitle')}
              </p>
              <div className="mt-8 flex flex-col gap-3 sm:flex-row">
                <Link to="/register" className="inline-flex h-12 items-center justify-center gap-2 rounded-xl bg-[#00D68F] px-8 text-base font-semibold text-[#06120E] shadow-lg shadow-[#00D68F]/15 transition-all hover:brightness-110">
                  {t('hero.ctaPrimary')}
                  <ArrowRight className="h-5 w-5" />
                </Link>
                <Link to="/login" className="inline-flex h-12 items-center justify-center gap-2 rounded-xl border border-white/15 bg-[#080B0F] px-8 text-base font-semibold text-[#AEB7C2] transition-all hover:border-[#00D68F]/50 hover:text-[#00D68F]">
                  {t('hero.ctaSecondary')}
                </Link>
              </div>
            </div>

            <motion.div initial={{ opacity: 0, x: 40 }} animate={{ opacity: 1, x: 0 }} transition={{ duration: 0.8, delay: 0.3 }} className="relative hidden lg:block">
              <div className="relative h-[400px] w-full">
                <div className="absolute right-0 top-0 w-80 rounded-2xl bg-[#080B0F] p-5 shadow-2xl shadow-black/30">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#00D68F]/10">
                      <Activity className="h-5 w-5 text-[#00D68F]" />
                    </div>
                    <div>
                      <p className="text-sm font-semibold text-white">{t('hero.mockWorkoutTitle')}</p>
                      <p className="text-xs text-gray-400">{t('hero.mockWorkoutSubtitle')}</p>
                    </div>
                  </div>
                  <div className="mt-4 space-y-2">
                    {['Bench Press 4x8', 'Pull Ups 3x10', 'Shoulder Press 3x12'].map((item) => (
                      <div key={item} className="flex items-center gap-2 rounded-lg bg-[#10161D] px-3 py-2">
                        <CheckCircle2 className="h-4 w-4 text-[#00D68F]" />
                        <span className="text-sm text-[#AEB7C2]">{item}</span>
                      </div>
                    ))}
                  </div>
                  <div className="mt-4 h-2 overflow-hidden rounded-full bg-white/10">
                    <div className="h-full w-3/4 rounded-full bg-gradient-to-r from-emerald-500 to-emerald-400" />
                  </div>
                  <p className="mt-2 text-right text-xs text-gray-400">{t('hero.mockWorkoutProgress')}</p>
                </div>

                <motion.div animate={{ y: [0, -8, 0] }} transition={{ duration: 3, repeat: Infinity, ease: 'easeInOut' }} className="absolute -left-4 top-32 rounded-xl bg-[#080B0F] p-4 shadow-xl shadow-black/30">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-[#10161D]">
                      <TrendingUp className="h-5 w-5 text-[#00D68F]" />
                    </div>
                    <div>
                      <p className="text-2xl font-bold text-white">486</p>
                      <p className="text-xs text-gray-400">{t('hero.mockCalories')}</p>
                    </div>
                  </div>
                </motion.div>

                <motion.div animate={{ y: [0, 8, 0] }} transition={{ duration: 4, repeat: Infinity, ease: 'easeInOut', delay: 1 }} className="absolute -left-8 bottom-20 rounded-xl bg-[#080B0F] p-4 shadow-xl shadow-black/30">
                  <div className="flex items-center gap-3">
                    <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-[#00D68F]/10">
                      <TrendingUp className="h-5 w-5 text-[#00D68F]" />
                    </div>
                    <div>
                      <p className="text-sm font-semibold text-white">{t('hero.mockWeeklyGoal')}</p>
                      <p className="text-xs font-medium text-[#00D68F]">{t('hero.mockWeeklyChange')}</p>
                    </div>
                  </div>
                </motion.div>
              </div>
            </motion.div>
          </div>
        </div>
      </section>

      <section className="py-20 md:py-28">
        <div className="container mx-auto px-4 md:px-6">
          <motion.div initial={{ opacity: 0, y: 20 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} className="text-center">
            <h2 className="text-3xl font-bold text-white md:text-4xl">{t('features.title')}</h2>
            <p className="mt-4 text-lg text-[#AEB7C2]">{t('features.subtitle')}</p>
          </motion.div>
          <motion.div initial="hidden" whileInView="visible" viewport={{ once: true, margin: '-100px' }} variants={stagger} className="mt-14 grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {[
              { icon: Activity, title: t('features.workoutLogging.title'), desc: t('features.workoutLogging.description'), color: 'from-emerald-500 to-emerald-600' },
              { icon: BarChart3, title: t('features.progressAnalytics.title'), desc: t('features.progressAnalytics.description'), color: 'from-blue-500 to-blue-600' },
              { icon: Heart, title: t('features.nutritionTracking.title'), desc: t('features.nutritionTracking.description'), color: 'from-rose-500 to-rose-600' },
              { icon: Activity, title: t('features.performanceMetrics.title'), desc: t('features.performanceMetrics.description'), color: 'from-violet-500 to-violet-600' },
              { icon: Target, title: t('features.goalSetting.title'), desc: t('features.goalSetting.description'), color: 'from-amber-500 to-amber-600' },
              { icon: Users, title: t('features.communitySupport.title'), desc: t('features.communitySupport.description'), color: 'from-cyan-500 to-cyan-600' },
            ].map((feature, i) => (
              <motion.div key={i} variants={fadeUp} className="group rounded-2xl border border-white/10 bg-[#10161D] p-6 transition-all duration-300 hover:border-[#00D68F]/30 hover:shadow-xl hover:shadow-black/20">
                <div className={`flex h-12 w-12 items-center justify-center rounded-xl bg-gradient-to-br ${feature.color} text-white shadow-lg`}>
                  <feature.icon className="h-6 w-6" />
                </div>
                <h3 className="mt-5 text-lg font-semibold text-white">{feature.title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-[#AEB7C2]">{feature.desc}</p>
                <div className="mt-4 flex items-center gap-1 text-sm font-medium text-[#00D68F] opacity-0 transition-opacity group-hover:opacity-100">
                  {t('features.learnMore')} <ChevronRight className="h-4 w-4" />
                </div>
              </motion.div>
            ))}
          </motion.div>
        </div>
      </section>

      <section className="bg-[#10161D] py-20 md:py-28">
        <div className="container mx-auto px-4 md:px-6">
          <motion.div initial={{ opacity: 0, y: 20 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} className="text-center">
            <h2 className="text-3xl font-bold text-white md:text-4xl">{t('howItWorks.title')}</h2>
            <p className="mt-4 text-lg text-[#AEB7C2]">{t('howItWorks.subtitle')}</p>
          </motion.div>
          <div className="relative mt-16">
            <div className="absolute left-1/2 top-0 hidden h-full w-0.5 -translate-x-1/2 bg-gradient-to-b from-[#00D68F]/20 via-[#00D68F]/60 to-[#00D68F]/20 lg:block" />
            <div className="grid gap-12 lg:grid-cols-3">
              {[
                { step: 1, icon: Users, title: t('howItWorks.step1.title'), desc: t('howItWorks.step1.description') },
                { step: 2, icon: Activity, title: t('howItWorks.step2.title'), desc: t('howItWorks.step2.description') },
                { step: 3, icon: TrendingUp, title: t('howItWorks.step3.title'), desc: t('howItWorks.step3.description') },
              ].map((step, i) => (
                <motion.div key={i} initial={{ opacity: 0, y: 30 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} transition={{ delay: i * 0.15 }} className="relative text-center">
                  <div className="relative z-10 mx-auto flex h-16 w-16 items-center justify-center rounded-2xl bg-[#00D68F] text-[#06120E] shadow-lg shadow-[#00D68F]/15">
                    <step.icon className="h-7 w-7" />
                  </div>
                  <div className="absolute -top-8 left-1/2 -translate-x-1/2 rounded-full bg-[#00D68F]/10 px-3 py-1 text-xs font-bold text-[#00D68F]">{step.step}</div>
                  <h3 className="mt-6 text-lg font-semibold text-white">{step.title}</h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#AEB7C2]">{step.desc}</p>
                </motion.div>
              ))}
            </div>
          </div>
        </div>
      </section>

      <section className="py-20 md:py-28">
        <div className="container mx-auto px-4 md:px-6">
          <div className="grid gap-8 md:grid-cols-3">
            {[
              { value: t('stats.users.value'), label: t('stats.users.label'), icon: Users },
              { value: t('stats.workouts.value'), label: t('stats.workouts.label'), icon: Activity },
              { value: t('stats.achievement.value'), label: t('stats.achievement.label'), icon: TrendingUp },
            ].map((stat, i) => (
              <motion.div key={i} initial={{ opacity: 0, y: 20 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }} transition={{ delay: i * 0.1 }} className="rounded-2xl bg-[#10161D] p-8 text-center">
                <stat.icon className="mx-auto h-8 w-8 text-[#00D68F]" />
                <p className="mt-4 text-4xl font-bold text-white">{stat.value}</p>
                <p className="mt-2 text-sm text-[#AEB7C2]">{stat.label}</p>
              </motion.div>
            ))}
          </div>
        </div>
      </section>

      <section className="bg-[#00D68F] py-20 md:py-28">
        <div className="container mx-auto px-4 text-center md:px-6">
          <motion.div initial={{ opacity: 0, y: 20 }} whileInView={{ opacity: 1, y: 0 }} viewport={{ once: true }}>
            <h2 className="text-3xl font-bold text-[#06120E] md:text-4xl">{t('cta.title')}</h2>
            <p className="mt-4 text-lg text-[#06120E]/75">{t('cta.subtitle')}</p>
            <Link to="/register" className="mt-8 inline-flex h-12 items-center justify-center gap-2 rounded-xl bg-[#080B0F] px-8 text-base font-semibold text-white shadow-xl transition-all hover:bg-[#10161D] hover:shadow-2xl">
              {t('cta.button')}
              <ArrowRight className="h-5 w-5" />
            </Link>
          </motion.div>
        </div>
      </section>

      <footer className="border-t border-white/10 bg-[#080B0F] py-12">
        <div className="container mx-auto px-4 md:px-6">
          <div className="flex flex-col items-center justify-between gap-4 md:flex-row">
            <BrandMark showWordmark productLabel className="h-9 w-9" />
            <p className="text-sm text-gray-400">{t('footer.copyright')}</p>
          </div>
        </div>
      </footer>
    </div>
  )
}

export default Landing
