import { useEffect, useState } from 'react'
import { AlertTriangle, CheckCircle2, Loader2 } from 'lucide-react'
import { getStudent360Attention, type Student360AttentionSummary } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

const severityClass: Record<string, string> = {
  HIGH: 'border-red-500/20 bg-red-500/5',
  MEDIUM: 'border-amber-500/20 bg-amber-500/5',
  LOW: 'border-blue-500/20 bg-blue-500/5',
}

export function Student360AttentionPanel({ clientId }: { clientId: string }) {
  const [data, setData] = useState<Student360AttentionSummary | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    void getStudent360Attention(clientId)
      .then(value => { if (mounted) setData(value) })
      .catch(error => { if (mounted) toast.error(getApiErrorMessage(error, 'Não foi possível carregar a Central de Atenção.')) })
      .finally(() => { if (mounted) setLoading(false) })
    return () => { mounted = false }
  }, [clientId])

  if (loading) return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex justify-center gap-2 py-8 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" /> Carregando atenção...</div></section>
  if (!data) return null

  return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
    <div className="mb-5 flex items-center justify-between gap-3">
      <div>
        <h2 className="font-semibold text-foreground">Central de Atenção</h2>
        <p className="mt-1 text-xs text-muted-foreground">Indicadores que podem exigir revisão profissional.</p>
      </div>
      <span className="rounded-full bg-muted px-3 py-1 text-xs font-semibold">{data.total} ponto(s)</span>
    </div>

    {data.items.length === 0 ? (
      <div className="flex items-center gap-2 rounded-xl bg-emerald-500/5 p-4 text-sm text-emerald-700">
        <CheckCircle2 className="h-4 w-4" /> Nenhum ponto de atenção identificado.
      </div>
    ) : (
      <div className="space-y-3">
        {data.items.map(item => <article key={`${item.code}:${item.title}`} className={`rounded-xl border p-4 ${severityClass[item.severity] ?? severityClass.LOW}`}>
          <div className="flex gap-3">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-primary" />
            <div className="min-w-0 flex-1">
              <div className="flex flex-wrap items-center gap-2">
                <h3 className="text-sm font-semibold">{item.title}</h3>
                <span className="rounded-full bg-background/70 px-2 py-0.5 text-[10px] font-bold">{item.severity}</span>
              </div>
              <p className="mt-1 text-xs leading-5 text-muted-foreground">{item.description}</p>
              <div className="mt-3 rounded-lg bg-background/60 p-3">
                <p className="text-[10px] font-semibold uppercase tracking-wide text-muted-foreground">Ação sugerida</p>
                <p className="mt-1 text-xs leading-5 text-foreground">{item.suggestedAction}</p>
              </div>
            </div>
          </div>
        </article>)}
      </div>
    )}
  </section>
}
