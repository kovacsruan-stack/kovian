import { useEffect, useMemo, useState } from 'react'
import { ArrowRight, CalendarCheck2, ClipboardCheck, CreditCard, MessageSquareWarning, RefreshCw, UserRoundX } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { getTrainerAttention, type AttentionItem } from '../services/trainer-attention.service'
import toast from '../utils/toast'
import { getApiErrorMessage } from '../utils/errorHandler'

const typeLabel = (type: string) => ({ INACTIVE: 'Sem frequência', MEMBERSHIP: 'Plano', PAYMENT: 'Financeiro', FEEDBACK: 'Feedback', ASSESSMENT: 'Avaliação' }[type] || type)

export default function TrainerAttention() {
  const [data, setData] = useState<{ items: AttentionItem[]; counts: Record<string, number>; activeStudents: number } | null>(null)
  const [loading, setLoading] = useState(true)
  const navigate = useNavigate()

  const load = () => {
    setLoading(true)
    getTrainerAttention()
      .then(setData)
      .catch(error => toast.error(getApiErrorMessage(error, 'Não foi possível carregar a central de atenção.')))
      .finally(() => setLoading(false))
  }

  useEffect(() => { load() }, [])

  const grouped = useMemo(() => {
    const result: Record<string, AttentionItem[]> = {}
    for (const item of data?.items ?? []) (result[item.priority] ??= []).push(item)
    return result
  }, [data])

  return (
    <div className="space-y-6">
      <header className="rounded-3xl border border-border bg-card p-6 shadow-soft md:p-8">
        <div className="flex items-start justify-between gap-4">
          <div><p className="text-xs font-bold uppercase tracking-[0.18em] text-primary">Operação</p><h1 className="mt-2 text-2xl font-bold md:text-3xl">Central de atenção</h1><p className="mt-2 max-w-2xl text-sm text-muted-foreground">Veja rapidamente quais alunos precisam de acompanhamento e entre direto no contexto deles.</p></div>
          <button type="button" onClick={load} disabled={loading} className="inline-flex h-10 items-center gap-2 rounded-xl border border-border px-3 text-sm font-semibold hover:bg-muted disabled:opacity-50"><RefreshCw className={loading ? 'h-4 w-4 animate-spin' : 'h-4 w-4'} />Atualizar</button>
        </div>
      </header>

      {loading ? <div className="grid gap-3 md:grid-cols-3">{[1, 2, 3].map(x => <div key={x} className="h-24 animate-pulse rounded-2xl bg-muted" />)}</div> : (
        <>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            {(['Alta', 'Média'] as const).map(key => <div key={key} className="rounded-2xl border border-border bg-card p-4"><p className="text-xs text-muted-foreground">Atenção {key.toLowerCase()}</p><p className="mt-1 text-2xl font-bold">{grouped[key]?.length || 0}</p></div>)}
            <div className="rounded-2xl border border-border bg-card p-4"><p className="text-xs text-muted-foreground">Alunos ativos</p><p className="mt-1 text-2xl font-bold">{data?.activeStudents || 0}</p></div>
            <div className="rounded-2xl border border-border bg-card p-4"><p className="text-xs text-muted-foreground">Itens pendentes</p><p className="mt-1 text-2xl font-bold">{data?.items.length || 0}</p></div>
          </div>
          <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
            <div><h2 className="font-bold">Ações prioritárias</h2><p className="text-xs text-muted-foreground">Itens organizados por urgência operacional.</p></div>
            {data?.items.length ? <div className="mt-4 divide-y divide-border">{data.items.map(item => <AttentionRow key={item.id} item={item} onOpen={() => navigate('/alunos/' + item.clientId + '/360')} />)}</div> : <div className="mt-4 rounded-xl border border-dashed border-border p-10 text-center text-sm text-muted-foreground">Nenhum acompanhamento prioritário no momento.</div>}
          </section>
        </>
      )}
    </div>
  )
}

function AttentionRow({ item, onOpen }: { item: AttentionItem; onOpen: () => void }) {
  const icon = item.type === 'PAYMENT' ? <CreditCard className="h-4 w-4" /> : item.type === 'FEEDBACK' ? <MessageSquareWarning className="h-4 w-4" /> : item.type === 'ASSESSMENT' ? <ClipboardCheck className="h-4 w-4" /> : item.type === 'MEMBERSHIP' ? <CalendarCheck2 className="h-4 w-4" /> : <UserRoundX className="h-4 w-4" />
  return <div className="flex items-center gap-3 py-4"><div className="rounded-xl bg-muted p-2">{icon}</div><div className="min-w-0 flex-1"><div className="flex flex-wrap items-center gap-2"><span className="font-semibold">{item.clientName}</span><span className="rounded-full bg-muted px-2 py-0.5 text-[10px] font-semibold">{typeLabel(item.type)}</span><span className="text-[10px] font-semibold text-muted-foreground">{item.priority}</span></div><p className="mt-1 text-sm text-muted-foreground">{item.detail}</p></div><button type="button" onClick={onOpen} className="inline-flex shrink-0 items-center gap-1 rounded-xl border border-border px-3 py-2 text-xs font-semibold hover:bg-muted">Abrir aluno<ArrowRight className="h-3.5 w-3.5" /></button></div>
}
