import { useEffect, useState } from 'react'
import { CheckCircle2, Clock3, Loader2, Plus } from 'lucide-react'
import { createStudentFollowUp, getProfessionalNotifications, getStudentFollowUps, markProfessionalNotificationRead, updateStudentFollowUpStatus, type ProfessionalFollowUp, type ProfessionalNotification } from '../../services/management.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

export function Student360FollowUpsPanel({ clientId }: { clientId: string }) {
  const [items, setItems] = useState<ProfessionalFollowUp[]>([])
  const [loading, setLoading] = useState(true)
  const [creating, setCreating] = useState(false)
  const [notifications, setNotifications] = useState<ProfessionalNotification[]>([])

  const load = () => getStudentFollowUps(clientId).then(data => setItems(data.content)).catch(e => toast.error(getApiErrorMessage(e, 'Não foi possível carregar os follow-ups.')))
  const loadNotifications = () => getProfessionalNotifications(0, 10).then(data => setNotifications(data.content.filter(n => !n.readAt && n.clientId === clientId))).catch(() => {})

  useEffect(() => { void Promise.all([load(), loadNotifications()]).finally(() => setLoading(false)) }, [clientId])

  const create = async () => {
    setCreating(true)
    try {
      await createStudentFollowUp(clientId, {
        title: 'Follow-up profissional',
        description: 'Revisar contexto e evolução do aluno.',
        priority: 'MEDIUM',
        idempotencyKey: crypto.randomUUID(),
      })
      toast.success('Follow-up criado.')
      await load()
    } catch (e) { toast.error(getApiErrorMessage(e, 'Não foi possível criar o follow-up.')) }
    finally { setCreating(false) }
  }

  const complete = async (item: ProfessionalFollowUp) => {
    try {
      await updateStudentFollowUpStatus(clientId, item.id, 'COMPLETED')
      await load()
    } catch (e) { toast.error(getApiErrorMessage(e, 'Não foi possível atualizar o follow-up.')) }
  }

  if (loading) return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex justify-center gap-2 py-8 text-sm text-muted-foreground"><Loader2 className="h-4 w-4 animate-spin" /> Carregando follow-ups...</div></section>

  return <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
    <div className="mb-5 flex items-center justify-between gap-3">
      <div><h2 className="font-semibold">Follow-ups profissionais</h2><p className="mt-1 text-xs text-muted-foreground">Tarefas de acompanhamento sem alteração automática da prescrição.</p></div>
      <button type="button" disabled={creating} onClick={create} className="inline-flex items-center gap-2 rounded-xl bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-50"><Plus className="h-4 w-4" /> Novo</button>
    </div>
    {notifications.length > 0 && <div className="mb-5 rounded-xl border border-amber-500/20 bg-amber-500/5 p-3"><p className="text-xs font-semibold">Notificações pendentes</p><div className="mt-2 space-y-2">{notifications.map(n => <button key={n.id} type="button" onClick={async () => { try { await markProfessionalNotificationRead(n.id); setNotifications(v => v.filter(x => x.id !== n.id)) } catch (e) { toast.error(getApiErrorMessage(e, 'Não foi possível marcar a notificação.')) } }} className="block w-full rounded-lg bg-background/60 p-2 text-left"><p className="text-xs font-semibold">{n.title}</p><p className="text-[11px] text-muted-foreground">{n.message}</p></button>)}</div></div>}
    {items.length === 0 ? <div className="py-8 text-center text-sm text-muted-foreground">Nenhum follow-up registrado.</div> : <div className="space-y-2">
      {items.map(item => <article key={item.id} className="flex items-center gap-3 rounded-xl border border-border p-3">
        {item.status === 'COMPLETED' ? <CheckCircle2 className="h-4 w-4 text-emerald-600" /> : <Clock3 className="h-4 w-4 text-primary" />}
        <div className="min-w-0 flex-1"><p className="text-sm font-medium">{item.title}</p><p className="text-xs text-muted-foreground">{item.description}</p>{item.dueDate && <p className="mt-1 text-[11px] text-muted-foreground">Prazo: {new Date(item.dueDate).toLocaleString('pt-BR')}</p>}</div>
        <span className="rounded-full bg-muted px-2 py-1 text-[10px] font-semibold">{item.priority}</span>
        {item.status !== 'COMPLETED' && item.status !== 'CANCELLED' && <button type="button" onClick={() => void complete(item)} className="rounded-lg border border-border px-2 py-1 text-[11px] font-medium">Concluir</button>}
      </article>)}
    </div>}
  </section>
}
