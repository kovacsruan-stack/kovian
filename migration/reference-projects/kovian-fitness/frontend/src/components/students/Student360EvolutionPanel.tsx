import { useEffect, useState } from 'react'
import { AlertTriangle, Loader2, TrendingDown, TrendingUp } from 'lucide-react'
import { getStudent360Evolution, type Student360EvolutionSummary } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

export function Student360EvolutionPanel({ clientId }: { clientId: string }) {
  const [data, setData] = useState<Student360EvolutionSummary | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    void getStudent360Evolution(clientId, 180)
      .then(value => { if (mounted) setData(value) })
      .catch(error => { if (mounted) toast.error(getApiErrorMessage(error, 'Não foi possível carregar a evolução.')) })
      .finally(() => { if (mounted) setLoading(false) })
    return () => { mounted = false }
  }, [clientId])

  if (loading) return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex justify-center gap-2 py-10 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" /> Carregando evolução...</div></section>
  if (!data) return null

  return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
    <div className="mb-5">
      <h2 className="font-semibold text-foreground">Evolução integrada</h2>
      <p className="mt-1 text-xs text-muted-foreground">Avaliações, metas, performance e aderência consolidadas em uma única leitura operacional.</p>
    </div>

    <div className="grid grid-cols-2 gap-3 md:grid-cols-5">
      <Metric label="Avaliações" value={String(data.assessments)} />
      <Metric label="Progresso médio das metas" value={`${Math.round(data.averageGoalProgress)}%`} />
      <Metric label="Sessões" value={String(data.performance.sessions)} />
      <Metric label="Aderência" value={data.adherence.adherencePercentage == null ? '—' : `${data.adherence.adherencePercentage}%`} />
      <Metric label="Inatividade" value={`${data.adherence.inactiveDays} dias`} />
    </div>

    {data.indicators.length > 0 && <div className="mt-6">
      <h3 className="mb-3 text-sm font-semibold">Mudanças entre avaliações</h3>
      <div className="grid gap-3 md:grid-cols-3">
        {data.indicators.map(item => {
          const Icon = item.trend === 'UP' ? TrendingUp : item.trend === 'DOWN' ? TrendingDown : null
          return <div key={item.code} className="rounded-xl bg-muted/40 p-4">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs text-muted-foreground">{item.label}</span>
              {Icon && <Icon className="h-4 w-4 text-primary" />}
            </div>
            <p className="mt-2 text-lg font-bold">{item.latestValue} {item.unit}</p>
            <p className="text-xs text-muted-foreground">{item.absoluteChange > 0 ? '+' : ''}{item.absoluteChange} {item.unit}{item.percentageChange != null ? ` • ${item.percentageChange}%` : ''}</p>
          </div>
        })}
      </div>
    </div>}

    <div className="mt-6 grid gap-6 lg:grid-cols-2">
      <div>
        <h3 className="mb-3 text-sm font-semibold">Metas</h3>
        <div className="space-y-3">
          {data.goals.length === 0 && <p className="text-sm text-muted-foreground">Nenhuma meta registrada.</p>}
          {data.goals.map(goal => <div key={goal.id} className="rounded-xl border border-border p-3">
            <div className="flex items-center gap-2">
              <span className="font-medium">{goal.title}</span>
              {goal.atRisk && <span className="inline-flex items-center gap-1 rounded-full bg-amber-500/10 px-2 py-0.5 text-[10px] font-semibold text-amber-700"><AlertTriangle className="h-3 w-3" /> Atenção</span>}
            </div>
            <div className="mt-2 h-2 overflow-hidden rounded-full bg-muted"><div className="h-full rounded-full bg-primary" style={{ width: `${Math.min(100, Math.max(0, goal.progressPercentage ?? 0))}%` }} /></div>
            <div className="mt-1 text-xs text-muted-foreground">{Math.round(goal.progressPercentage ?? 0)}% • {goal.status}{goal.daysToTarget >= 0 ? ` • ${goal.daysToTarget} dias` : ''}</div>
          </div>)}
        </div>
      </div>

      <div>
        <h3 className="mb-3 text-sm font-semibold">Performance</h3>
        <div className="rounded-xl border border-border p-4">
          <div className="grid grid-cols-2 gap-3 text-sm">
            <Metric label="Volume" value={`${data.performance.totalVolumeKg.toLocaleString('pt-BR')} kg`} />
            <Metric label="Tendência" value={data.performance.trend} />
            <Metric label="RPE médio" value={data.performance.averageRpe == null ? '—' : String(data.performance.averageRpe)} />
            <Metric label="RIR médio" value={data.performance.averageRir == null ? '—' : String(data.performance.averageRir)} />
            <Metric label="Execuções analisadas" value={String(data.performance.executionTrend.sessions.length)} />
          </div>
        </div>
      </div>

      {data.performance.executionTrend.sessions.length > 1 && <div className="mt-5 rounded-xl border border-border p-4">
        <h3 className="mb-3 text-sm font-semibold">Tendência das sessões concluídas</h3>
        <div className="grid gap-2 md:grid-cols-2">
          {data.performance.executionTrend.sessions.slice(0, 8).map(session => (
            <div key={session.executionId} className="flex items-center justify-between gap-3 rounded-lg bg-muted/40 p-3 text-xs">
              <span className="font-medium">S{session.weekNumber} · T{session.sessionNumber}</span>
              <span>{session.sessionAdherencePercent}%</span>
              <span>{Number(session.volumeKg).toLocaleString('pt-BR')} kg</span>
              <span>{session.feedbackRating == null ? '—' : session.feedbackRating + '/5'}</span>
            </div>
          ))}
        </div>
      </div>}
    </div>
  </section>
}

const Metric = ({ label, value }: { label: string; value: string }) => <div className="rounded-xl bg-muted/40 p-3"><span className="text-[11px] text-muted-foreground">{label}</span><p className="mt-1 text-sm font-bold">{value}</p></div>
