import { useEffect, useState } from 'react'
import { Bot, Loader2, Send } from 'lucide-react'
import { askStudentCopilot, getStudentCopilotHistory, type ProfessionalCopilotResponse } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

export function Student360CopilotPanel({ clientId }: { clientId: string }) {
  const [question, setQuestion] = useState('')
  const [response, setResponse] = useState<ProfessionalCopilotResponse | null>(null)
  const [history, setHistory] = useState<ProfessionalCopilotResponse[]>([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    void getStudentCopilotHistory(clientId, 0, 10).then(v => setHistory(v.content)).catch(() => {})
  }, [clientId])

  const ask = async () => {
    if (!question.trim()) return
    setLoading(true)
    try {
      const result = await askStudentCopilot(clientId, question.trim())
      setResponse(result)
      setHistory(v => [result, ...v].slice(0, 10))
      setQuestion('')
    } catch (e) { toast.error(getApiErrorMessage(e, 'Não foi possível consultar o Copilot.')) }
    finally { setLoading(false) }
  }

  return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
    <div className="mb-5 flex items-center gap-3">
      <div className="rounded-xl bg-primary/10 p-2"><Bot className="h-5 w-5 text-primary" /></div>
      <div><h2 className="font-semibold">Copilot profissional</h2><p className="text-xs text-muted-foreground">Contexto 360 estruturado, com governança e sem alteração automática.</p></div>
    </div>
    <div className="flex gap-2">
      <input value={question} onChange={e => setQuestion(e.target.value)} onKeyDown={e => { if (e.key === 'Enter') void ask() }} placeholder="Pergunte sobre o acompanhamento do aluno..." maxLength={2000} className="min-w-0 flex-1 rounded-xl border border-border bg-background px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-primary/20" />
      <button type="button" disabled={loading || !question.trim()} onClick={() => void ask()} className="rounded-xl bg-primary px-3 text-primary-foreground disabled:opacity-50">{loading ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}</button>
    </div>
    {response && <div className="mt-5 rounded-xl bg-muted/40 p-4">
      <p className="text-sm leading-6">{response.response}</p>
      <div className="mt-4"><p className="text-[10px] font-semibold uppercase tracking-wide text-muted-foreground">Pontos para revisão</p><ul className="mt-2 space-y-1">{response.suggestions.map((s,i) => <li key={i} className="text-xs text-muted-foreground">• {s}</li>)}</ul></div>
      <p className="mt-4 text-[10px] text-muted-foreground">{response.governanceNote}</p>
    </div>}
    {history.length > 0 && <div className="mt-5"><p className="mb-2 text-xs font-semibold">Histórico recente</p><div className="space-y-2">{history.slice(0,5).map(item => <button key={item.id} type="button" onClick={() => setResponse(item)} className="block w-full rounded-lg border border-border p-3 text-left"><p className="text-xs font-medium">{item.response}</p><p className="mt-1 text-[10px] text-muted-foreground">{new Date(item.createdDate).toLocaleString('pt-BR')}</p></button>)}</div></div>}
  </section>
}
