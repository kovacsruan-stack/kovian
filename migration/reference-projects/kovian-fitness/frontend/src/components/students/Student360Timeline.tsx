import { useEffect, useMemo, useState } from 'react'
import { Activity, CalendarDays, CreditCard, Dumbbell, FileText, HeartPulse, Loader2, Salad, Target, Trophy, UserCheck } from 'lucide-react'
import { getStudent360Timeline, type Student360TimelineEvent } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

const iconByType: Record<string, typeof Activity> = {
  MEMBERSHIP: CreditCard,
  PAYMENT: CreditCard,
  CONTRACT: FileText,
  WORKOUT: Dumbbell,
  NUTRITION: Salad,
  ASSESSMENT: HeartPulse,
  GOAL: Target,
  CLASS: CalendarDays,
  ATTENDANCE: UserCheck,
}

const labelByType: Record<string, string> = {
  MEMBERSHIP: 'Plano',
  PAYMENT: 'Pagamento',
  CONTRACT: 'Contrato',
  WORKOUT: 'Treino',
  NUTRITION: 'Nutrição',
  ASSESSMENT: 'Avaliação',
  GOAL: 'Meta',
  CLASS: 'Turma',
  ATTENDANCE: 'Presença',
}

export function Student360Timeline({ clientId }: { clientId: string }) {
  const [events, setEvents] = useState<Student360TimelineEvent[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    setLoading(true)
    void getStudent360Timeline(clientId, 50)
      .then(value => { if (mounted) setEvents(value) })
      .catch(error => { if (mounted) toast.error(getApiErrorMessage(error, 'Não foi possível carregar a linha do tempo.')) })
      .finally(() => { if (mounted) setLoading(false) })
    return () => { mounted = false }
  }, [clientId])

  const grouped = useMemo(() => {
    const groups = new Map<string, Student360TimelineEvent[]>()
    events.forEach(event => {
      const key = new Date(event.date).toLocaleDateString('pt-BR', { year: 'numeric', month: 'long' })
      const current = groups.get(key) ?? []
      current.push(event)
      groups.set(key, current)
    })
    return Array.from(groups.entries())
  }, [events])

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="mb-5 flex items-center gap-2">
        <Activity className="h-5 w-5 text-primary" />
        <div>
          <h2 className="font-semibold text-foreground">Linha do tempo do aluno</h2>
          <p className="text-xs text-muted-foreground">Histórico operacional consolidado em ordem cronológica.</p>
        </div>
      </div>

      {loading ? (
        <div className="flex items-center justify-center gap-2 py-10 text-sm text-muted-foreground">
          <Loader2 className="h-4 w-4 animate-spin" /> Carregando histórico...
        </div>
      ) : !events.length ? (
        <div className="py-10 text-center text-sm text-muted-foreground">Ainda não há eventos suficientes para montar a linha do tempo.</div>
      ) : (
        <div className="space-y-6">
          {grouped.map(([period, periodEvents]) => (
            <div key={period}>
              <h3 className="mb-3 text-xs font-bold uppercase tracking-wider text-muted-foreground">{period}</h3>
              <div className="relative ml-2 border-l border-border pl-6">
                <div className="space-y-4">
                  {periodEvents.map(event => {
                    const Icon = iconByType[event.type] ?? Trophy
                    return (
                      <article key={event.id} className="relative rounded-xl border border-border bg-muted/20 p-4">
                        <span className="absolute -left-[34px] top-4 flex h-6 w-6 items-center justify-center rounded-full border border-border bg-card">
                          <Icon className="h-3.5 w-3.5 text-primary" />
                        </span>
                        <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
                          <div>
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">{labelByType[event.type] ?? event.type}</span>
                              <span className="rounded-full bg-muted px-2 py-0.5 text-[11px] font-medium">{event.status}</span>
                            </div>
                            <p className="mt-1 font-medium text-foreground">{event.title}</p>
                          </div>
                          <time className="text-xs text-muted-foreground">{new Date(event.date).toLocaleString('pt-BR')}</time>
                        </div>
                      </article>
                    )
                  })}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  )
}
