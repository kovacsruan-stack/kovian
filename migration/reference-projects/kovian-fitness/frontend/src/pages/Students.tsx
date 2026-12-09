import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { motion } from 'framer-motion'
import { ArrowRight, Check, Copy, CreditCard, MessageCircle, Phone, Plus, Search, User2, X, ShieldCheck } from 'lucide-react'
import { Input } from '../components/ui/input'
import { EmptyState } from '../components/ui/empty-state'
import { Pagination } from '../components/ui/pagination'
import { getAllClients, createStudent, type ClientProfileResponse } from '../services/user.service'
import { getStudentGroups, type StudentGroupResponse } from '../services/student-group.service'
import type { ClientGender, CreateStudentAdminResponse } from '../types/user.types'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const APP_URL = typeof window !== 'undefined' ? window.location.origin : ''

type AccessData = { student: ClientProfileResponse; email: string; temporaryPassword: string }

const Students = () => {
  const { t } = useTranslation(['admin', 'common'])
  const navigate = useNavigate()
  const [students, setStudents] = useState<ClientProfileResponse[]>([])
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(1)
  const [isLoading, setIsLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [isCreateOpen, setIsCreateOpen] = useState(false)
  const [accessData, setAccessData] = useState<AccessData | null>(null)
  const latestLoadId = useRef(0)

  const loadStudents = useCallback(async (nextPage = 0, query = '') => {
    const loadId = ++latestLoadId.current
    setIsLoading(true)
    setLoadError(null)
    try {
      const result = await getAllClients(nextPage, 12, query.trim() || undefined)
      if (loadId !== latestLoadId.current) return
      setStudents(result.content)
      setTotalPages(Math.max(result.totalPages, 1))
      setPage(nextPage)
    } catch (err) {
      if (loadId !== latestLoadId.current) return
      setStudents([])
      setLoadError(getApiErrorMessage(err, t('common:errors.serverError')))
    } finally {
      if (loadId === latestLoadId.current) setIsLoading(false)
    }
  }, [t])

  useEffect(() => {
    void loadStudents(0, '')
    return () => { latestLoadId.current += 1 }
  }, [loadStudents])
  const handleSearch = () => { void loadStudents(0, search) }
  const handleCreated = (result: CreateStudentAdminResponse) => { setStudents((current) => [result.student, ...current]); setIsCreateOpen(false); setAccessData({ student: result.student, email: result.email, temporaryPassword: result.temporaryPassword }); toast.success(t('students.createdSuccess')) }
  const initials = (student: ClientProfileResponse) => `${student.firstname?.[0] ?? ''}${student.lastname?.[0] ?? ''}`.toUpperCase() || 'AL'

  return <div className="space-y-4 md:space-y-4 md:space-y-6">
    <div className="rounded-2xl bg-gradient-to-r from-emerald-500 to-emerald-600 p-5 text-white md:p-8"><div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between"><div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-100">{t('students.badge')}</p><h1 className="mt-1 text-2xl font-bold md:text-3xl">{t('students.title')}</h1><p className="mt-1 text-emerald-50">{t('students.subtitle')}</p></div><button type="button" onClick={() => setIsCreateOpen(true)} className="inline-flex h-11 items-center justify-center gap-2 rounded-xl bg-white px-4 text-sm font-semibold text-emerald-700 shadow-lg"><Plus className="h-4 w-4" />{t('students.newButton')}</button></div></div>
    <div className="flex flex-col gap-2 sm:flex-row"><div className="relative flex-1"><Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" /><Input value={search} onChange={(event) => setSearch(event.target.value)} onKeyDown={(event) => event.key === 'Enter' && handleSearch()} placeholder={t('students.searchPlaceholder')} className="pl-9" /></div><button type="button" onClick={handleSearch} className="inline-flex h-10 items-center justify-center rounded-xl bg-emerald-600 px-4 text-sm font-semibold text-white">{t('students.searchButton')}</button></div>
    {isLoading ? <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">{Array.from({ length: 6 }).map((_, index) => <div key={index} className="h-40 animate-pulse rounded-2xl bg-muted" />)}</div> : loadError ? <div role="alert" className="rounded-2xl border border-red-200 bg-red-50 p-5 text-sm text-red-700"><p className="font-semibold">{loadError}</p><button type="button" onClick={() => void loadStudents(0, search)} className="mt-3 inline-flex h-10 items-center justify-center rounded-xl bg-emerald-600 px-4 font-semibold text-white">Tentar novamente</button></div> : students.length ? <><div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">{students.map((student) => <motion.div key={student.id} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center gap-3"><div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-primary text-sm font-bold text-primary-foreground">{initials(student)}</div><div className="min-w-0 flex-1"><h2 className="truncate text-base font-semibold text-foreground">{student.firstname} {student.lastname}</h2><p className={`mt-1 text-xs font-medium ${student.active ? 'text-emerald-600' : 'text-muted-foreground'}`}>{student.active ? t('common:status.active') : t('common:status.inactive')}</p></div></div>{student.phone && <div className="mt-4 flex items-center gap-2 text-xs text-muted-foreground"><Phone className="h-3.5 w-3.5" />{student.phone}</div>}<button type="button" onClick={() => navigate(`/alunos/${student.id}/360`)} className="mt-4 inline-flex w-full items-center justify-center gap-2 rounded-xl border border-border bg-background px-4 py-2 text-sm font-semibold text-foreground"><CreditCard className="h-4 w-4" />{t('students.managePlan')}<ArrowRight className="h-4 w-4" /></button></motion.div>)}</div><Pagination currentPage={page} totalPages={totalPages} onPageChange={(nextPage) => void loadStudents(nextPage, search)} /></> : <EmptyState icon={User2} title={t('students.emptyTitle')} description={t('students.emptyDescription')} />}
    {isCreateOpen && <CreateStudentModal onClose={() => setIsCreateOpen(false)} onCreated={handleCreated} />}
    {accessData && <StudentAccessModal data={accessData} onClose={() => setAccessData(null)} />}
  </div>
}

const COUNTRIES = [['BR', 'Brasil'], ['PT', 'Portugal'], ['ES', 'Espanha'], ['FR', 'França'], ['DE', 'Alemanha'], ['IT', 'Itália'], ['IE', 'Irlanda'], ['NL', 'Países Baixos'], ['BE', 'Bélgica'], ['AT', 'Áustria'], ['CH', 'Suíça'], ['GB', 'Reino Unido']] as const

const CreateStudentModal = ({ onClose, onCreated }: { onClose: () => void; onCreated: (result: CreateStudentAdminResponse) => void }) => {
  const { t } = useTranslation('admin')
  const [groups, setGroups] = useState<StudentGroupResponse[]>([])
  const [firstname, setFirstname] = useState(''); const [lastname, setLastname] = useState(''); const [email, setEmail] = useState(''); const [phone, setPhone] = useState(''); const [birthdate, setBirthdate] = useState(''); const [gender, setGender] = useState<ClientGender>('MALE'); const [minor, setMinor] = useState(false); const [countryCode, setCountryCode] = useState('BR'); const [studentGroupId, setStudentGroupId] = useState(''); const [guardianName, setGuardianName] = useState(''); const [guardianPhone, setGuardianPhone] = useState(''); const [guardianBirthdate, setGuardianBirthdate] = useState(''); const [isSubmitting, setIsSubmitting] = useState(false); const [error, setError] = useState<string | null>(null)

  useEffect(() => { let active = true; void getStudentGroups().then((result) => { if (active) setGroups(result.filter((group) => group.active)) }).catch(() => { if (active) setGroups([]) }); return () => { active = false } }, [])

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault(); setError(null); setIsSubmitting(true)
    try {
      const result = await createStudent({ firstname: firstname.trim(), lastname: lastname.trim(), email: email.trim(), phone: phone.trim(), birthdate, gender, minor, countryCode, studentGroupId: studentGroupId || null, guardianName: minor ? guardianName.trim() : null, guardianPhone: minor ? guardianPhone.trim() : null, guardianBirthdate: minor ? guardianBirthdate || null : null })
      onCreated(result)
    } catch (err) { setError(getApiErrorMessage(err, t('students.createFailed'))) } finally { setIsSubmitting(false) }
  }

  return <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 px-4 py-6 backdrop-blur-sm"><motion.div initial={{ opacity: 0, scale: 0.97, y: 10 }} animate={{ opacity: 1, scale: 1, y: 0 }} className="max-h-[calc(100dvh-1rem)] w-full max-w-2xl overflow-y-auto overscroll-contain rounded-2xl border border-border bg-card p-6 shadow-soft-lg">
    <div className="mb-6 flex items-start justify-between gap-4"><div><p className="text-xs font-semibold uppercase tracking-wider text-primary">{t('students.registration')}</p><h2 className="mt-1 text-xl font-bold text-foreground">{t('students.newStudent')}</h2><p className="mt-1 text-sm text-muted-foreground">{t('students.createDescription')}</p></div><button type="button" onClick={onClose} className="flex h-8 w-8 items-center justify-center rounded-full border border-border text-muted-foreground hover:bg-accent"><X className="h-4 w-4" /></button></div>
    <form onSubmit={handleSubmit} className="space-y-5"><div className="grid gap-3 md:grid-cols-2"><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.firstname')}</span><Input required value={firstname} onChange={(e) => setFirstname(e.target.value)} /></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.lastname')}</span><Input required value={lastname} onChange={(e) => setLastname(e.target.value)} /></label><label className="space-y-1.5 md:col-span-2"><span className="text-sm font-medium">{t('students.email')}</span><Input required type="email" value={email} onChange={(e) => setEmail(e.target.value)} /></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.phone')}</span><Input required placeholder="+5538999999999" value={phone} onChange={(e) => setPhone(e.target.value)} /></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.birthdate')}</span><Input required type="date" value={birthdate} onChange={(e) => setBirthdate(e.target.value)} /></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.gender')}</span><select value={gender} onChange={(e) => setGender(e.target.value as ClientGender)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="MALE">{t('students.male')}</option><option value="FEMALE">{t('students.female')}</option><option value="OTHER">{t('students.other')}</option></select></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.country')}</span><select value={countryCode} onChange={(e) => setCountryCode(e.target.value)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{COUNTRIES.map(([code, name]) => <option key={code} value={code}>{name}</option>)}</select></label><label className="space-y-1.5 md:col-span-2"><span className="text-sm font-medium">{t('students.group')}</span><select value={studentGroupId} onChange={(e) => setStudentGroupId(e.target.value)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="">{t('students.noGroup')}</option>{groups.map((group) => <option key={group.id} value={group.id}>{group.name}</option>)}</select><span className="text-[11px] text-muted-foreground">{t('students.groupHint')}</span></label></div>
    <section className="rounded-2xl border border-border bg-muted/30 p-4"><label className="flex cursor-pointer items-center gap-3"><input type="checkbox" checked={minor} onChange={(e) => setMinor(e.target.checked)} className="h-4 w-4" /><span><span className="block text-sm font-semibold">{t('students.minor')}</span><span className="block text-xs text-muted-foreground">{t('students.guardianRequired')}</span></span></label>{minor && <div className="mt-4 grid gap-3 md:grid-cols-2"><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.guardianName')}</span><Input required value={guardianName} onChange={(e) => setGuardianName(e.target.value)} /></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.guardianPhone')}</span><Input required placeholder="+5538999999999" value={guardianPhone} onChange={(e) => setGuardianPhone(e.target.value)} /></label><label className="space-y-1.5"><span className="text-sm font-medium">{t('students.guardianBirthdate')}</span><Input required type="date" value={guardianBirthdate} onChange={(e) => setGuardianBirthdate(e.target.value)} /></label></div>}</section>
    <div className="flex items-start gap-3 rounded-2xl border border-emerald-100 bg-emerald-50 p-4 text-sm text-emerald-900"><ShieldCheck className="mt-0.5 h-5 w-5 shrink-0" /><p><strong>Acesso:</strong> {t('students.accessInfo')}</p></div>{error && <div className="rounded-xl bg-red-50 px-4 py-3 text-sm text-red-600">{error}</div>}
    <div className="sticky bottom-0 -mx-4 flex justify-end gap-2 border-t bg-card/95 px-4 pb-[env(safe-area-inset-bottom)] pt-4 backdrop-blur sm:static sm:mx-0 sm:bg-transparent sm:px-0 sm:pb-0"><button type="button" onClick={onClose} disabled={isSubmitting} className="rounded-xl px-4 py-2.5 text-sm font-medium hover:bg-accent">{t('students.cancel')}</button><button type="submit" disabled={isSubmitting} className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-emerald-600 px-5 text-sm font-semibold text-white disabled:opacity-60">{isSubmitting && <span className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />}{isSubmitting ? t('students.creating') : t('students.createStudent')}</button></div></form>
  </motion.div></div>
}

const StudentAccessModal = ({ data, onClose }: { data: AccessData; onClose: () => void }) => {
  const { t } = useTranslation('admin')
  const [copied, setCopied] = useState(false)
  const fullName = `${data.student.firstname} ${data.student.lastname}`.trim()
  const loginMessage = `Olá, ${data.student.firstname}! Seu acesso ao KOVIAN Fitness foi criado.\n\nLogin: ${data.email}\nSenha temporária: ${data.temporaryPassword}\n\nAcesse: ${APP_URL}/login\n\nPor segurança, altere sua senha após o primeiro acesso.`
  const whatsappDigits = data.student.phone.replace(/\D/g, '')
  const whatsappNumber = whatsappDigits.length <= 11 ? `55${whatsappDigits}` : whatsappDigits
  const whatsappUrl = `https://wa.me/${whatsappNumber}?text=${encodeURIComponent(loginMessage)}`

  const copyAccess = async () => {
    await navigator.clipboard.writeText(loginMessage)
    setCopied(true)
    toast.success(t('students.accessCopied'))
    window.setTimeout(() => setCopied(false), 1800)
  }

  return <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/30 px-4 py-6 backdrop-blur-sm"><motion.div initial={{ opacity: 0, scale: 0.97, y: 10 }} animate={{ opacity: 1, scale: 1, y: 0 }} className="w-full max-w-lg rounded-2xl border border-border bg-card p-6 shadow-soft-lg">
    <div className="flex items-start justify-between gap-4"><div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-600">ACESSO CRIADO</p><h2 className="mt-1 text-xl font-bold text-foreground">{fullName}</h2><p className="mt-1 text-sm text-muted-foreground">{t('students.accessDescription')}</p></div><button type="button" onClick={onClose} className="flex h-8 w-8 items-center justify-center rounded-full border border-border text-muted-foreground hover:bg-accent"><X className="h-4 w-4" /></button></div>
    <div className="mt-5 space-y-3 rounded-2xl bg-muted/40 p-4 text-sm"><div><span className="text-xs text-muted-foreground">{t('students.login')}</span><p className="font-semibold">{data.email}</p></div><div><span className="text-xs text-muted-foreground">{t('students.temporaryPassword')}</span><p className="font-mono font-semibold tracking-wide">{data.temporaryPassword}</p></div><div><span className="text-xs text-muted-foreground">{t('students.access')}</span><p className="font-semibold">{APP_URL}/login</p></div></div>
    <div className="mt-5 rounded-xl border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-900">{t('students.whatsappWarning')}</div>
    <div className="mt-5 grid gap-2 sm:grid-cols-2"><button type="button" onClick={() => void copyAccess()} className="inline-flex h-10 items-center justify-center gap-2 rounded-xl border border-border px-4 text-sm font-semibold">{copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}{copied ? t('students.copied') : t('students.copyData')}</button><button type="button" onClick={() => window.open(whatsappUrl, '_blank', 'noopener,noreferrer')} className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 text-sm font-semibold text-white"><MessageCircle className="h-4 w-4" />{t('students.sendWhatsApp')}</button></div>
    <button type="button" onClick={onClose} className="mt-3 w-full rounded-xl px-4 py-2 text-sm font-semibold text-muted-foreground hover:bg-accent">{t('students.close')}</button>
  </motion.div></div>
}

export default Students