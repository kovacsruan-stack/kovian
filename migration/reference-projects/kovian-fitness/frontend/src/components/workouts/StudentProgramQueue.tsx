import { CalendarClock, CheckCircle2, Clock3, History } from 'lucide-react'
import { useEffect, useState } from 'react'
import { getClientProgramQueue, type ProgramQueueResponse } from '../../services/workout.service'
import type { ClientWorkoutPlanResponse } from '../../types/workout.types'
import toast from '../../utils/toast'
import { getApiErrorMessage } from '../../utils/errorHandler'

type Props = { clientId: string }

const formatDate = (value?: string | null) => value
  ? new Date(value).toLocaleDateString('pt-BR')
  : 'Sem data'

const statusLabel = (status: ClientWorkoutPlanResponse['status']) => ({
  ASSIGNED: 'Atribuído',
  IN_PROGRESS: 'Em andamento',
  COMPLETED: 'Concluído',
  CANCELLED: 'Cancelado',
}[status] ?? status)

const ProgramCard = ({ assignment }: { assignment: ClientWorkoutPlanResponse }) => (
  <div className="rounded-xl border border-border bg-card p-4">
    <div className="flex items-start justify-between gap-3">
      <div className="min-w-0">
        <p className="truncate font-semibold text-foreground">{assignment.workoutPlan.name}</p>
        <p className="mt-1 text-xs text-muted-foreground">
          {formatDate(assignment.startDate)}{assignment.endDate ? ` até ${formatDate(assignment.endDate)}` : ''}
        </p>
      </div>
      <span className="shrink-0 rounded-full bg-muted px-2.5 py-1 text-xs font-medium text-foreground">
        {statusLabel(assignment.status)}
      </span>
    </div>
    <div className="mt-4 flex items-center justify-between text-xs text-muted-foreground">
      <span>{Math.round(assignment.completionPercentage ?? 0)}% concluído</span>
      <span>{assignment.completedWorkouts ?? 0}/{assignment.totalWorkouts ?? 0} treinos</span>
    </div>
    <div className="mt-2 h-2 overflow-hidden rounded-full bg-muted">
      <div
        className="h-full rounded-full bg-primary transition-all"
        style={{ width: `${Math.max(0, Math.min(100, assignment.completionPercentage ?? 0))}%` }}
      />
    </div>
  </div>
)

const StudentProgramQueue = ({ clientId }: Props) => {
  const [queue, setQueue] = useState<ProgramQueueResponse | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    setLoading(true)
    void getClientProgramQueue(clientId)
      .then((result) => { if (mounted) setQueue(result) })
      .catch((error) => {
        if (mounted) toast.error(getApiErrorMessage(error, 'Não foi possível carregar a fila de programas.'))
      })
      .finally(() => { if (mounted) setLoading(false) })
    return () => { mounted = false }
  }, [clientId])

  if (loading) return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="mb-4 h-6 w-48 animate-pulse rounded bg-muted" />
      <div className="h-28 animate-pulse rounded-xl bg-muted" />
    </section>
  )

  const upcoming = queue?.upcoming ?? []
  const history = queue?.history ?? []

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex items-start justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <CalendarClock className="h-5 w-5 text-primary" />
            <h2 className="font-semibold text-foreground">Fila de programas</h2>
          </div>
          <p className="mt-1 text-sm text-muted-foreground">
            Programa atual, próximas fichas e histórico sem substituir o planejamento existente.
          </p>
        </div>
        <div className="rounded-lg bg-muted px-3 py-2 text-center">
          <div className="font-semibold text-foreground">{upcoming.length}</div>
          <div className="text-[11px] text-muted-foreground">próximos</div>
        </div>
      </div>

      <div className="mt-5 space-y-5">
        <div>
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-foreground">
            <CheckCircle2 className="h-4 w-4 text-primary" /> Atual
          </div>
          {queue?.current ? <ProgramCard assignment={queue.current} /> : (
            <p className="rounded-xl border border-dashed border-border p-4 text-sm text-muted-foreground">
              Nenhum programa ativo neste momento.
            </p>
          )}
        </div>

        <div>
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-foreground">
            <Clock3 className="h-4 w-4 text-primary" /> Próximos programas
          </div>
          {upcoming.length ? (
            <div className="grid gap-3 md:grid-cols-2">
              {upcoming.map((assignment) => <ProgramCard key={assignment.id} assignment={assignment} />)}
            </div>
          ) : (
            <p className="rounded-xl border border-dashed border-border p-4 text-sm text-muted-foreground">
              Nenhuma ficha futura programada.
            </p>
          )}
        </div>

        <div>
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-foreground">
            <History className="h-4 w-4 text-primary" /> Histórico
          </div>
          {history.length ? (
            <div className="grid gap-3 md:grid-cols-2">
              {history.slice(0, 6).map((assignment) => <ProgramCard key={assignment.id} assignment={assignment} />)}
            </div>
          ) : (
            <p className="rounded-xl border border-dashed border-border p-4 text-sm text-muted-foreground">
              Nenhum programa anterior registrado.
            </p>
          )}
        </div>
      </div>
    </section>
  )
}

export default StudentProgramQueue
