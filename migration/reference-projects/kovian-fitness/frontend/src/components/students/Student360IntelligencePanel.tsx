import { useEffect, useState } from 'react'
import { AlertTriangle, CheckCircle2, Loader2, ShieldAlert } from 'lucide-react'
import { Card, CardContent, CardHeader, CardTitle } from '../ui/card'
import { getStudent360Intelligence, type Student360IntelligenceResponse } from '../../services/student-context.service'

const priorityClass = (priority: string) =>
  priority === 'CRITICAL'
    ? 'border-red-500/30 bg-red-500/5 text-red-800'
    : priority === 'HIGH'
      ? 'border-amber-500/30 bg-amber-500/5 text-amber-800'
      : 'border-border bg-muted/20 text-foreground'

export function Student360IntelligencePanel({ clientId }: { clientId: string }) {
  const [data, setData] = useState<Student360IntelligenceResponse | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let active = true
    setLoading(true)
    void getStudent360Intelligence(clientId, 28)
      .then(value => { if (active) setData(value) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [clientId])

  if (loading) return <Card><CardContent className="flex items-center gap-2 p-5 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" />Gerando leitura operacional...</CardContent></Card>
  if (!data) return null

  const status = data.summary.operationalStatus
  const statusLabel = status === 'REVIEW_REQUIRED' ? 'Revisão necessária' : status === 'ATTENTION' ? 'Atenção' : status === 'MONITOR' ? 'Monitorar' : 'Em acompanhamento'

  return (
    <Card>
      <CardHeader>
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <CardTitle className="flex items-center gap-2"><ShieldAlert className="h-5 w-5 text-primary" />Inteligência operacional 360°</CardTitle>
            <p className="mt-1 text-sm text-muted-foreground">Sinais derivados dos dados existentes para apoiar o acompanhamento profissional. Não altera prescrição automaticamente.</p>
          </div>
          <span className="rounded-full bg-muted px-3 py-1 text-xs font-semibold">{statusLabel}</span>
        </div>
      </CardHeader>
      <CardContent>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Aderência</p><p className="mt-1 text-xl font-bold">{Math.round(data.summary.adherencePercent)}%</p></div>
          <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Sequência atual</p><p className="mt-1 text-xl font-bold">{data.summary.currentStreakDays} dias</p></div>
          <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Sinais</p><p className="mt-1 text-xl font-bold">{data.summary.signalCount}</p></div>
          <div className="rounded-xl border p-3"><p className="text-xs text-muted-foreground">Plano ativo</p><p className="mt-1 text-xl font-bold">{data.summary.activePlan ? 'Sim' : 'Não'}</p></div>
        </div>

        {data.signals.length === 0 ? (
          <div className="mt-4 flex items-center gap-2 rounded-xl border border-emerald-500/20 bg-emerald-500/5 p-4 text-sm text-emerald-800">
            <CheckCircle2 className="h-4 w-4" /> Nenhum sinal operacional prioritário encontrado no período.
          </div>
        ) : (
          <div className="mt-4 space-y-2">
            {data.signals.map(signal => (
              <article key={signal.code} className={`rounded-xl border p-4 ${priorityClass(signal.priority)}`}>
                <div className="flex items-start gap-3">
                  <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
                  <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-sm font-semibold">{signal.title}</h3>
                      <span className="rounded-full bg-background/70 px-2 py-0.5 text-[10px] font-bold">{signal.priority}</span>
                    </div>
                    <p className="mt-1 text-xs leading-5">{signal.reason}</p>
                    <p className="mt-2 text-xs font-medium">Próximo passo: {signal.recommendedAction}</p>
                    <p className="mt-1 text-[10px] opacity-70">Fonte: {signal.source}</p>
                  </div>
                </div>
              </article>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  )
}
