import { useEffect, useState } from 'react'
import { AlertTriangle, CheckCircle2, Clock3, Loader2, TrendingDown, TrendingUp } from 'lucide-react'
import { getStudent360Adherence, type Student360AdherenceSummary } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

export function Student360AdherencePanel({ clientId }: { clientId: string }) {
  const [data, setData] = useState<Student360AdherenceSummary | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    setLoading(true)
    void getStudent360Adherence(clientId, 90)
      .then(value => { if (mounted) setData(value) })
      .catch(error => {
        if (mounted) toast.error(getApiErrorMessage(error, 'Não foi possível carregar a aderência.'))
      })
      .finally(() => { if (mounted) setLoading(false) })
    return () => { mounted = false }
  }, [clientId])

  if (loading) return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex items-center justify-center gap-2 py-10 text-sm text-muted-foreground">
        <Loader2 className="h-4 w-4 animate-spin" /> Carregando aderência...
      </div>
    </section>
  )

  if (!data) return null

  const adherence = data.adherencePercentage
  const status = adherence == null ? 'SEM_DADOS' : adherence >= 80 ? 'GOOD' : adherence >= 70 ? 'WATCH' : 'ATTENTION'
  const StatusIcon = status === 'GOOD' ? TrendingUp : status === 'ATTENTION' ? TrendingDown : status === 'WATCH' ? Clock3 : AlertTriangle

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="mb-5 flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
        <div>
          <div className="flex items-center gap-2">
            <StatusIcon className="h-5 w-5 text-primary" />
            <h2 className="font-semibold text-foreground">Aderência e atenção</h2>
          </div>
          <p className="mt-1 text-xs text-muted-foreground">Presença esperada x execução registrada nos últimos {data.periodDays} dias.</p>
        </div>
        <div className="rounded-xl bg-muted/50 px-4 py-2 text-right">
          <div className="text-lg font-bold">{adherence == null ? '—' : `${adherence.toFixed(1)}%`}</div>
          <div className="text-[11px] text-muted-foreground">aderência</div>
        </div>
      </div>

      <div className="grid grid-cols-2 gap-3 md:grid-cols-5">
        <Metric label="Esperadas" value={String(data.expectedSessions)} />
        <Metric label="Realizadas" value={String(data.realizedSessions)} />
        <Metric label="Dias inativo" value={String(data.inactiveDays)} />
        <Metric label="Sequência atual" value={String(data.currentStreak)} />
        <Metric label="Última sessão" value={data.latestSession ? new Date(data.latestSession).toLocaleDateString('pt-BR') : '—'} />
      </div>

      {data.attention.length > 0 && (
        <div className="mt-5 space-y-2">
          {data.attention.map(item => (
            <article key={item.code} className="flex gap-3 rounded-xl border border-amber-500/20 bg-amber-500/5 p-3">
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
              <div>
                <p className="text-sm font-semibold">{item.title}</p>
                <p className="text-xs text-muted-foreground">{item.description}</p>
              </div>
              <span className="ml-auto self-start rounded-full bg-muted px-2 py-0.5 text-[10px] font-semibold">{item.severity}</span>
            </article>
          ))}
        </div>
      )}

      {data.attention.length === 0 && (
        <div className="mt-5 flex items-center gap-2 rounded-xl bg-emerald-500/5 p-3 text-sm text-emerald-700">
          <CheckCircle2 className="h-4 w-4" /> Nenhum ponto de atenção operacional identificado neste período.
        </div>
      )}

      {data.assignments.length > 0 && (
        <div className="mt-5">
          <h3 className="mb-3 text-sm font-semibold">Aderência por programa</h3>
          <div className="space-y-3">
            {data.assignments.map(item => (
              <div key={item.assignmentId}>
                <div className="mb-1 flex justify-between gap-3 text-xs">
                  <span className="font-medium">{item.planName}</span>
                  <span className="text-muted-foreground">{item.realizedSessions}/{item.expectedSessions}</span>
                </div>
                <div className="h-2 overflow-hidden rounded-full bg-muted">
                  <div className="h-full rounded-full bg-primary" style={{ width: `${Math.min(100, Math.max(0, item.adherence))}%` }} />
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </section>
  )
}

const Metric = ({ label, value }: { label: string; value: string }) => (
  <div className="rounded-xl bg-muted/40 p-3">
    <span className="text-[11px] text-muted-foreground">{label}</span>
    <p className="mt-1 text-sm font-bold text-foreground">{value}</p>
  </div>
)
