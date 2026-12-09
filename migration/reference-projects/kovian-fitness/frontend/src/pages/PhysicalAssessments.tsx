import { useCallback, useEffect, useState } from 'react'
import { Activity, ArrowRight, Search, User2, BriefcaseBusiness } from 'lucide-react'
import { useNavigate, Link } from 'react-router-dom'
import { Input } from '../components/ui/input'
import { Pagination } from '../components/ui/pagination'
import { EmptyState } from '../components/ui/empty-state'
import { getAllClients, type ClientProfileResponse } from '../services/user.service'
import { getApiErrorMessage } from '../utils/errorHandler'
import toast from '../utils/toast'

const PhysicalAssessments = () => {
  const navigate = useNavigate()
  const [students, setStudents] = useState<ClientProfileResponse[]>([])
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [totalPages, setTotalPages] = useState(1)
  const [totalElements, setTotalElements] = useState(0)
  const [loading, setLoading] = useState(true)

  const load = useCallback(async (nextPage = 0, query = '') => {
    setLoading(true)
    try {
      const result = await getAllClients(nextPage, 12, query.trim() || undefined)
      setStudents(result.content)
      setPage(nextPage)
      setTotalPages(Math.max(result.totalPages, 1))
      setTotalElements(result.totalElements)
    } catch (error) {
      setStudents([])
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar os alunos.'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void load(0, '') }, [load])

  return (
    <div className="space-y-4 md:space-y-6">
      <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8">
        <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
          <div className="flex items-center gap-3">
            <div className="rounded-2xl bg-white/15 p-3"><Activity className="h-7 w-7" /></div>
            <div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-100">AVALIAÇÃO</p><h1 className="mt-1 text-2xl font-bold md:text-3xl">Avaliações físicas</h1><p className="mt-2 text-sm text-emerald-50">Acesse cada aluno para consultar o histórico de medidas e avaliações registradas.</p></div>
          </div>
          <Link to="/central-profissional" className="inline-flex items-center justify-center gap-2 rounded-xl bg-white px-4 py-2.5 text-sm font-semibold text-emerald-700 shadow-sm hover:bg-emerald-50"><BriefcaseBusiness className="h-4 w-4" /> Central profissional</Link>
        </div>
      </header>
      <section className="rounded-3xl border border-border bg-card p-4 shadow-soft md:p-5"><div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between"><div><h2 className="font-bold text-foreground">Alunos</h2><p className="text-xs text-muted-foreground">{totalElements} aluno(s) cadastrado(s)</p></div><div className="relative w-full md:max-w-sm"><Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" /><Input value={search} onChange={(event) => setSearch(event.target.value)} onKeyDown={(event) => event.key === 'Enter' && void load(0, search)} placeholder="Buscar aluno..." className="pl-9" /></div></div></section>
      {loading ? <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">{Array.from({ length: 6 }).map((_, index) => <div key={index} className="h-40 animate-pulse rounded-2xl bg-muted" />)}</div> : students.length ? <><div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">{students.map((student) => <article key={student.id} className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex items-center gap-3"><div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-primary text-sm font-bold text-primary-foreground">{`${student.firstname?.[0] ?? ''}${student.lastname?.[0] ?? ''}`.toUpperCase() || 'AL'}</div><div className="min-w-0 flex-1"><h3 className="truncate text-base font-semibold text-foreground">{student.firstname} {student.lastname}</h3><p className={`mt-1 text-xs font-medium ${student.active ? 'text-emerald-600' : 'text-muted-foreground'}`}>{student.active ? 'Aluno ativo' : 'Aluno inativo'}</p></div></div><div className="mt-4 rounded-xl bg-muted/50 p-3 text-xs text-muted-foreground"><p>Histórico de avaliação disponível no perfil 360° do aluno.</p></div><button type="button" onClick={() => navigate(`/alunos/${student.id}/360`)} className="mt-4 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700">Ver avaliação física<ArrowRight className="h-4 w-4" /></button></article>)}</div><Pagination currentPage={page} totalPages={totalPages} onPageChange={(nextPage) => void load(nextPage, search)} /></> : <EmptyState icon={User2} title="Nenhum aluno encontrado" description="Ajuste a busca ou cadastre um novo aluno para começar as avaliações físicas." />}
    </div>
  )
}

export default PhysicalAssessments
