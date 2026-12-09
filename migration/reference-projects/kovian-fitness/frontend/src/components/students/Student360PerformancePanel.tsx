import { useEffect, useState } from 'react'
import { Activity, ArrowDownRight, ArrowUpRight, Loader2, Minus, Trophy } from 'lucide-react'
import { getStudent360Performance, type Student360PerformanceSummary } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

export function Student360PerformancePanel({ clientId }: { clientId: string }) {
  const [data, setData] = useState<Student360PerformanceSummary | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    setLoading(true)
    void getStudent360Performance(clientId, 90)
      .then(value => { if (mounted) setData(value) })
      .catch(error => {
        if (mounted) toast.error(getApiErrorMessage(error, 'Não foi possível carregar a performance.'))
      })
      .finally(() => { if (mounted) setLoading(false) })
    return () => { mounted = false }
  }, [clientId])

  if (loading) {
    return (
      <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
        <div className="flex items-center justify-center gap-2 py-10 text-sm text-muted-foreground">
          <Loader2 className="h-4 w-4 animate-spin" /> Carregando performance...
        </div>
      </section>
    )
  }

  if (!data) return null

  const TrendIcon = data.trend === 'UP' ? ArrowUpRight : data.trend === 'DOWN' ? ArrowDownRight : Minus
  const trendLabel = data.trend === 'UP' ? 'Em evolução' : data.trend === 'DOWN' ? 'Em queda' : data.trend === 'STABLE' ? 'Estável' : 'Dados insuficientes'

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="mb-5 flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
        <div>
          <div className="flex items-center gap-2">
            <Activity className="h-5 w-5 text-primary" />
            <h2 className="font-semibold text-foreground">Performance e evolução</h2>
          </div>
          <p className="mt-1 text-xs text-muted-foreground">Execução real dos últimos {data.periodDays} dias. Os dados vêm dos registros de treino, não da prescrição.</p>
        </div>
        <span className="inline-flex items-center gap-1 rounded-full bg-muted px-3 py-1 text-xs font-semibold">
          <TrendIcon className="h-3.5 w-3.5" /> {trendLabel}
        </span>
      </div>

      {!data.sessions && data.executionTrend.sessions.length === 0 ? (
        <div className="rounded-xl bg-muted/30 p-8 text-center text-sm text-muted-foreground">
          Ainda não há execução suficiente para analisar performance.
        </div>
      ) : (
        <>
          <div className="grid grid-cols-2 gap-3 md:grid-cols-4 lg:grid-cols-7">
            <Metric label="Sessões" value={String(data.sessions)} />
            <Metric label="Dias ativos" value={String(data.activeDays)} />
            <Metric label="Séries" value={String(data.sets)} />
            <Metric label="Repetições" value={String(data.reps)} />
            <Metric label="Volume" value={kg(data.totalVolumeKg)} />
            <Metric label="RPE médio" value={decimal(data.averageRpe)} />
            <Metric label="RIR médio" value={decimal(data.averageRir)} />
          </div>

          {data.executionTrend.latest && <div className="mt-5 rounded-2xl border border-primary/20 bg-primary/5 p-4">
            <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">Última execução concluída</p>
                <p className="mt-1 font-semibold">Semana {data.executionTrend.latest.weekNumber} · Sessão {data.executionTrend.latest.sessionNumber}</p>
              </div>
              <span className="rounded-full bg-background px-3 py-1 text-xs font-semibold">{data.executionTrend.latest.sessionAdherencePercent}% aderência</span>
            </div>
            <div className="mt-3 grid grid-cols-2 gap-3 md:grid-cols-5">
              <Metric label="Volume" value={kg(data.executionTrend.latest.volumeKg)} />
              <Metric label="Séries" value={String(data.executionTrend.latest.sets)} />
              <Metric label="Reps" value={String(data.executionTrend.latest.reps)} />
              <Metric label="RPE" value={decimal(data.executionTrend.latest.averageRpe)} />
              <Metric label="Feedback" value={data.executionTrend.latest.feedbackRating == null ? '—' : String(data.executionTrend.latest.feedbackRating)} />
            </div>
          </div>}

          <div className="mt-6 grid gap-6 lg:grid-cols-[1.2fr_.8fr]">
            <div>
              <div className="mb-3 flex items-center gap-2">
                <Trophy className="h-4 w-4 text-primary" />
                <h3 className="text-sm font-semibold">Exercícios com maior volume</h3>
              </div>
              <div className="overflow-x-auto rounded-xl border">
                <table className="w-full min-w-[620px] text-xs">
                  <thead>
                    <tr className="border-b bg-muted/40 text-left">
                      <th className="p-3">Exercício</th>
                      <th className="p-3">Séries</th>
                      <th className="p-3">Reps</th>
                      <th className="p-3">Volume</th>
                      <th className="p-3">Melhor carga</th>
                      <th className="p-3">1RM est.</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.topExercises.map(exercise => (
                      <tr key={exercise.exerciseId} className="border-b last:border-0">
                        <td className="p-3 font-medium">{exercise.exerciseName}</td>
                        <td className="p-3">{exercise.sets}</td>
                        <td className="p-3">{exercise.reps}</td>
                        <td className="p-3">{kg(exercise.volumeKg)}</td>
                        <td className="p-3">{kg(exercise.bestLoadKg)}</td>
                        <td className="p-3">{kg(exercise.estimatedOneRepMaxKg)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div>
              <h3 className="mb-3 text-sm font-semibold">Tendência das execuções</h3>
              <div className="space-y-2">
                {data.executionTrend.sessions.slice(0, 8).map(session => (
                  <article key={session.executionId} className="rounded-xl border border-border bg-muted/20 p-3">
                    <div className="flex items-center justify-between gap-3">
                      <span className="font-medium">S{session.weekNumber} · T{session.sessionNumber}</span>
                      <span className="text-xs text-muted-foreground">{new Date(session.completedAt).toLocaleDateString('pt-BR')}</span>
                    </div>
                    <div className="mt-2 grid grid-cols-4 gap-2 text-xs text-muted-foreground">
                      <span>{kg(session.volumeKg)}</span>
                      <span>{session.sessionAdherencePercent}%</span>
                      <span>{session.reps} reps</span>
                      <span>{session.volumeChangePercent == null ? '—' : (session.volumeChangePercent > 0 ? '+' : '') + session.volumeChangePercent + '%'}</span>
                    </div>
                  </article>
                ))}
              </div>
            </div>

            <div>
              <h3 className="mb-3 text-sm font-semibold">Últimas sessões</h3>
              <div className="space-y-2">
                {data.recentSessions.map(session => (
                  <article key={session.id} className="rounded-xl border border-border bg-muted/20 p-3">
                    <div className="flex items-center justify-between gap-3">
                      <span className="font-medium">{new Date(session.date).toLocaleDateString('pt-BR')}</span>
                      <span className="text-xs text-muted-foreground">{session.exercises} exercícios</span>
                    </div>
                    <div className="mt-2 grid grid-cols-3 gap-2 text-xs text-muted-foreground">
                      <span>{kg(session.volumeKg)}</span>
                      <span>{session.reps} reps</span>
                      <span>RPE {decimal(session.averageRpe)}</span>
                    </div>
                  </article>
                ))}
              </div>
            </div>
          </div>
        </>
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

const kg = (value: number | null | undefined) => value == null ? '—' : `${Number(value).toFixed(1)} kg`
const decimal = (value: number | null | undefined) => value == null ? '—' : Number(value).toFixed(1)
