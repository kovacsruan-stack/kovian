import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { CalendarClock, CheckCircle2, Clock3, History, Plus, RefreshCw, X } from 'lucide-react'
import { assignPlanToClient, getClientProgramQueue, getMyPlans } from '../../services/workout.service'
import type { ClientWorkoutPlanResponse, ProgramQueueResponse, WorkoutPlanResponse } from '../../types/workout.types'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

type Props = { clientId: string }

const toApiDateTime = (value: string) => value.length === 16 ? `${value.replace('T', ' ')}:00` : value.replace('T', ' ')
const formatDate = (value?: string | null) => value ? new Date(value).toLocaleDateString('pt-BR') : 'Sem data'

const ProgramCard = ({ assignment, current = false }: { assignment: ClientWorkoutPlanResponse; current?: boolean }) => (
  <div className={`rounded-xl border p-4 ${current ? 'border-emerald-500/30 bg-emerald-500/5' : 'border-border bg-card'}`}>
    <div className="flex items-start justify-between gap-3">
      <div className="min-w-0">
        <div className="font-semibold text-foreground">{assignment.workoutPlan.name}</div>
        <div className="mt-1 text-xs text-muted-foreground">{assignment.workoutPlan.difficultyLevel} • {assignment.workoutPlan.durationWeeks} semanas • {assignment.workoutPlan.sessionsPerWeek}x/semana</div>
      </div>
      {current && <span className="shrink-0 rounded-full bg-emerald-500/10 px-2.5 py-1 text-xs font-semibold text-emerald-700">Atual</span>}
    </div>
    <div className="mt-3 grid grid-cols-2 gap-2 text-xs text-muted-foreground">
      <span>Início: {formatDate(assignment.startDate)}</span>
      <span>Status: {assignment.status}</span>
      {assignment.endDate && <span>Fim: {formatDate(assignment.endDate)}</span>}
      <span>Progresso: {Math.round(assignment.completionPercentage ?? 0)}%</span>
    </div>
  </div>
)

const Student360ProgramQueue = ({ clientId }: Props) => {
  const [queue, setQueue] = useState<ProgramQueueResponse | null>(null)
  const [plans, setPlans] = useState<WorkoutPlanResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [open, setOpen] = useState(false)
  const [planId, setPlanId] = useState('')
  const [startDate, setStartDate] = useState('')

  const minDate = useMemo(() => {
    const now = new Date()
    now.setMinutes(now.getMinutes() - now.getTimezoneOffset())
    return now.toISOString().slice(0, 16)
  }, [])

  const load = async () => {
    setLoading(true)
    try {
      const [nextQueue, plansPage] = await Promise.all([getClientProgramQueue(clientId), getMyPlans(0, 100)])
      setQueue(nextQueue)
      setPlans(plansPage.content.filter((plan) => plan.active))
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar a fila de programas.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [clientId])

  const handleSchedule = async (event: FormEvent) => {
    event.preventDefault()
    if (!planId || !startDate) return
    setSaving(true)
    try {
      await assignPlanToClient(planId, { clientId, startDate: toApiDateTime(startDate) })
      toast.success('Próxima ficha programada com sucesso.')
      setOpen(false)
      setPlanId('')
      setStartDate('')
      await load()
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível programar a ficha.'))
    } finally {
      setSaving(false)
    }
  }

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
        <div>
          <div className="flex items-center gap-2"><CalendarClock className="h-5 w-5 text-primary" /><h2 className="font-semibold text-foreground">Fila de programas</h2></div>
          <p className="mt-1 text-sm text-muted-foreground">Organize a ficha atual, as próximas e o histórico sem substituir o programa que o aluno está executando.</p>
        </div>
        <div className="flex gap-2">
          <button type="button" onClick={() => void load()} disabled={loading} className="inline-flex items-center gap-2 rounded-xl border border-border px-3 py-2 text-sm font-semibold hover:bg-muted disabled:opacity-60"><RefreshCw className={`h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Atualizar</button>
          <button type="button" onClick={() => setOpen(true)} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground"><Plus className="h-4 w-4" />Programar próxima ficha</button>
        </div>
      </div>

      {loading ? <div className="mt-5 grid gap-3 md:grid-cols-3">{[1,2,3].map((item) => <div key={item} className="h-32 animate-pulse rounded-xl bg-muted" />)}</div> : queue && <div className="mt-5 space-y-5">
        <div>
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold"><CheckCircle2 className="h-4 w-4 text-emerald-600" />Programa atual</div>
          {queue.current ? <ProgramCard assignment={queue.current} current /> : <div className="rounded-xl border border-dashed border-border p-5 text-sm text-muted-foreground">Nenhum programa ativo no momento.</div>}
        </div>
        <div>
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold"><Clock3 className="h-4 w-4 text-primary" />Próximos programas <span className="text-xs font-normal text-muted-foreground">{queue.upcoming.length}</span></div>
          {queue.upcoming.length ? <div className="grid gap-3 md:grid-cols-2">{queue.upcoming.map((assignment) => <ProgramCard key={assignment.id} assignment={assignment} />)}</div> : <div className="rounded-xl border border-dashed border-border p-5 text-sm text-muted-foreground">Nenhuma ficha futura programada.</div>}
        </div>
        <div>
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold"><History className="h-4 w-4 text-muted-foreground" />Histórico <span className="text-xs font-normal text-muted-foreground">{queue.history.length}</span></div>
          {queue.history.length ? <div className="grid gap-3 md:grid-cols-2">{queue.history.slice(0, 6).map((assignment) => <ProgramCard key={assignment.id} assignment={assignment} />)}</div> : <div className="rounded-xl border border-dashed border-border p-5 text-sm text-muted-foreground">Nenhum programa no histórico.</div>}
        </div>
      </div>}

      {open && <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4" role="dialog" aria-modal="true" aria-labelledby="schedule-program-title">
        <div className="w-full max-w-lg rounded-2xl border border-border bg-card p-5 shadow-xl">
          <div className="flex items-center justify-between gap-3"><div><h3 id="schedule-program-title" className="text-lg font-semibold">Programar próxima ficha</h3><p className="mt-1 text-sm text-muted-foreground">A ficha atual permanece preservada.</p></div><button type="button" onClick={() => setOpen(false)} className="rounded-lg p-2 hover:bg-muted" aria-label="Fechar"><X className="h-5 w-5" /></button></div>
          <form onSubmit={handleSchedule} className="mt-5 space-y-4">
            <label className="block"><span className="mb-1.5 block text-sm font-medium">Programa</span><select value={planId} onChange={(event) => setPlanId(event.target.value)} required className="w-full rounded-xl border border-border bg-background px-3 py-2.5"><option value="">Selecione um programa</option>{plans.map((plan) => <option key={plan.id} value={plan.id}>{plan.name}</option>)}</select></label>
            <label className="block"><span className="mb-1.5 block text-sm font-medium">Data e hora de início</span><input type="datetime-local" value={startDate} min={minDate} onChange={(event) => setStartDate(event.target.value)} required className="w-full rounded-xl border border-border bg-background px-3 py-2.5" /></label>
            <div className="rounded-xl bg-muted/50 p-3 text-xs text-muted-foreground">O backend continuará sendo a autoridade da atribuição e validação. Esta ação apenas cria uma nova atribuição futura para o aluno.</div>
            <div className="flex justify-end gap-2"><button type="button" onClick={() => setOpen(false)} className="rounded-xl border border-border px-4 py-2.5 text-sm font-semibold">Cancelar</button><button type="submit" disabled={saving || !planId || !startDate} className="rounded-xl bg-primary px-4 py-2.5 text-sm font-semibold text-primary-foreground disabled:opacity-60">{saving ? 'Programando...' : 'Programar ficha'}</button></div>
          </form>
        </div>
      </div>}
    </section>
  )
}

export default Student360ProgramQueue
