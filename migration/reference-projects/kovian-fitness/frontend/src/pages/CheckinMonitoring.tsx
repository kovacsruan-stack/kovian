import { useEffect, useState } from 'react'
import { Activity, AlertTriangle, CheckCircle2, Moon, Send, ShieldAlert, Sparkles, Zap } from 'lucide-react'
import { createCheckin, getCheckinDashboard, resolveCheckinAlert, type CheckinDashboard } from '../services/checkin.service'
import toast from '../utils/toast'

const initial = { energy: 3, sleep: 3, stress: 3, soreness: 3, notes: '' }

export default function CheckinMonitoring() {
  const [data, setData] = useState<CheckinDashboard | null>(null)
  const [form, setForm] = useState(initial)
  const [days, setDays] = useState(30)
  const [saving, setSaving] = useState(false)
  const [loading, setLoading] = useState(true)

  const load = async () => {
    setLoading(true)
    try { setData(await getCheckinDashboard(days)) }
    catch { toast.error('Não foi possível carregar o monitoramento.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [days])

  const submit = async () => {
    setSaving(true)
    try { await createCheckin(form); setForm(initial); toast.success('Check-in registrado.'); await load() }
    catch { toast.error('Não foi possível registrar o check-in.') }
    finally { setSaving(false) }
  }

  const resolve = async (id: string) => {
    try { await resolveCheckinAlert(id); await load(); toast.success('Alerta resolvido.') }
    catch { toast.error('Não foi possível resolver o alerta.') }
  }

  const alerts = data?.alerts ?? []
  const checkins = data?.checkins ?? []
  const metric = (key: string) => Number(data?.[key as keyof CheckinDashboard] ?? 0).toFixed(1)

  return <div className="mx-auto max-w-7xl space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8">
      <p className="text-xs font-bold uppercase tracking-[0.16em] text-emerald-100">Relacionamento</p>
      <div className="mt-2 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
        <div><h1 className="text-2xl font-bold md:text-3xl">Check-ins e retenção</h1><p className="mt-2 max-w-2xl text-sm text-emerald-50">Transforme o check-in em acompanhamento operacional: sinais, risco e ações de retenção.</p></div>
        <select value={days} onChange={e => setDays(Number(e.target.value))} className="rounded-xl bg-white/15 px-3 py-2 text-sm text-white outline-none"><option className="text-foreground" value="7">7 dias</option><option className="text-foreground" value="30">30 dias</option><option className="text-foreground" value="60">60 dias</option><option className="text-foreground" value="90">90 dias</option></select>
      </div>
    </header>

    <section className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
      {[
        ['Energia média', metric('averageEnergy'), Zap],
        ['Sono médio', metric('averageSleep'), Moon],
        ['Estresse médio', metric('averageStress'), Activity],
        ['Alertas', String(data?.riskCount ?? alerts.length), ShieldAlert],
      ].map(([label, value, Icon]) => { const I = Icon as typeof Activity; return <div key={String(label)} className="rounded-2xl border border-border bg-card p-4 shadow-soft"><div className="flex items-center justify-between"><span className="text-xs text-muted-foreground">{String(label)}</span><I className="h-4 w-4 text-emerald-600"/></div><p className="mt-2 text-2xl font-bold">{String(value)}</p></div> })}
    </section>

    <section className="grid gap-4 lg:grid-cols-[1fr_360px]">
      <div className="rounded-2xl border border-border bg-card p-5 shadow-soft">
        <div className="flex items-center gap-2"><Activity className="h-5 w-5 text-emerald-600"/><h2 className="font-bold">Sinais recentes</h2></div>
        {loading ? <div className="mt-4 h-40 animate-pulse rounded-xl bg-muted"/> : checkins.length ? <div className="mt-4 space-y-2">{checkins.slice(0,12).map((item,i)=><div key={String(item.id ?? i)} className="rounded-xl border p-3"><div className="flex justify-between gap-3"><strong className="text-sm">{String(item.clientName ?? item.client_name ?? 'Aluno')}</strong><span className="text-xs text-muted-foreground">{String(item.checkinDate ?? item.checkin_date ?? '')}</span></div><p className="mt-1 text-xs text-muted-foreground">Energia {String(item.energy ?? '—')} · Sono {String(item.sleep ?? '—')} · Estresse {String(item.stress ?? '—')} · Dor/fadiga {String(item.soreness ?? '—')}</p></div>)}</div> : <p className="mt-4 text-sm text-muted-foreground">Nenhum check-in no período.</p>}
      </div>
      <div className="rounded-2xl border border-border bg-card p-5 shadow-soft">
        <div className="flex items-center gap-2"><AlertTriangle className="h-5 w-5 text-amber-600"/><h2 className="font-bold">Alertas de retenção</h2></div>
        <div className="mt-4 space-y-2">{alerts.length ? alerts.map((item,i)=><div key={String(item.id ?? i)} className="rounded-xl border border-amber-200 bg-amber-50/60 p-3"><p className="text-sm font-semibold">{String(item.clientName ?? item.client_name ?? 'Aluno')}</p><p className="mt-1 text-xs text-muted-foreground">{String(item.alertType ?? item.alert_type ?? 'CHECKIN_RISK')} · risco {String(item.score ?? '—')}</p>{Boolean(item.id) && <button onClick={()=>void resolve(String(item.id))} className="mt-2 inline-flex items-center gap-1 text-xs font-semibold text-emerald-700"><CheckCircle2 className="h-3.5 w-3.5"/>Resolver</button>}</div>) : <p className="text-sm text-muted-foreground">Nenhum alerta aberto.</p>}</div>
      </div>
    </section>

    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex items-center gap-2"><Sparkles className="h-5 w-5 text-emerald-600"/><h2 className="font-bold">Registrar check-in</h2></div>
      <div className="mt-4 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {([['energy','Energia'],['sleep','Sono'],['stress','Estresse'],['soreness','Dor/fadiga']] as const).map(([key,label])=><label key={key} className="text-sm font-medium">{label}<input type="range" min="1" max="5" value={form[key]} onChange={e=>setForm({...form,[key]:Number(e.target.value)})} className="mt-2 w-full"/><span className="text-xs text-muted-foreground">{String(form[key])}/5</span></label>)}
      </div>
      <textarea value={form.notes} onChange={e=>setForm({...form,notes:e.target.value})} placeholder="Observação opcional" className="mt-4 min-h-20 w-full rounded-xl border border-border bg-background p-3 text-sm"/>
      <button disabled={saving} onClick={()=>void submit()} className="mt-3 inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50"><Send className="h-4 w-4"/>{saving?'Registrando...':'Registrar check-in'}</button>
    </section>
  </div>
}
