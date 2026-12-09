import { useEffect, useState } from 'react'
import { CalendarDays, CheckCircle2, Cloud, RefreshCw, Unplug } from 'lucide-react'
import { toast } from 'sonner'
import { connectCalendar, disconnectCalendar, getCalendarIntegrations, syncCalendar, type CalendarIntegrationResponse, type CalendarProvider } from '../services/calendar.service'

const providers: Array<{ id: CalendarProvider; name: string; description: string }> = [
  { id: 'GOOGLE', name: 'Google Calendar', description: 'Sincronize suas sessões com seu calendário Google.' },
  { id: 'OUTLOOK', name: 'Outlook Calendar', description: 'Sincronize suas sessões com o calendário Microsoft.' },
]

export default function CalendarIntegrations() {
  const [integrations, setIntegrations] = useState<CalendarIntegrationResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState<CalendarProvider | null>(null)

  const load = async () => {
    try { setIntegrations(await getCalendarIntegrations()) }
    catch { toast.error('Não foi possível carregar as integrações.') }
    finally { setLoading(false) }
  }
  useEffect(() => { void load() }, [])

  const integrationFor = (provider: CalendarProvider) => integrations.find((item) => item.provider === provider)
  const sync = async (provider: CalendarProvider) => {
    setBusy(provider)
    try { const result = await syncCalendar(provider); toast.success(`${result.changed} evento(s) sincronizado(s).`); await load() }
    catch { toast.error('Não foi possível sincronizar o calendário.') }
    finally { setBusy(null) }
  }
  const disconnect = async (provider: CalendarProvider) => {
    setBusy(provider)
    try { await disconnectCalendar(provider); toast.success('Calendário desconectado.'); await load() }
    catch { toast.error('Não foi possível desconectar o calendário.') }
    finally { setBusy(null) }
  }

  return (
    <section className="mx-auto max-w-4xl space-y-6">
      <header>
        <div className="flex items-center gap-3"><CalendarDays className="h-7 w-7 text-emerald-600" /><div><h1 className="text-2xl font-bold">Calendários</h1><p className="text-sm text-muted-foreground">Conecte um calendário externo e mantenha suas sessões sincronizadas.</p></div></div>
      </header>
      <div className="rounded-2xl border border-emerald-100 bg-emerald-50/50 p-4 text-sm text-muted-foreground">O FitHub continua sendo a fonte oficial das sessões. A sincronização cria, atualiza e remove apenas os eventos que pertencem ao FitHub.</div>
      <div className="grid gap-4 md:grid-cols-2">
        {providers.map((provider) => {
          const integration = integrationFor(provider.id)
          const isBusy = busy === provider.id
          return <article key={provider.id} className="rounded-2xl border bg-card p-5 shadow-sm">
            <div className="flex items-start justify-between gap-4"><div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700"><Cloud className="h-5 w-5" /></div>{integration?.enabled && <CheckCircle2 className="h-5 w-5 text-emerald-600" />}</div>
            <h2 className="mt-4 font-semibold">{provider.name}</h2><p className="mt-1 text-sm text-muted-foreground">{provider.description}</p>
            {integration?.accountEmail && <p className="mt-3 text-xs text-muted-foreground">Conta: {integration.accountEmail}</p>}
            {integration?.lastSyncedAt && <p className="mt-1 text-xs text-muted-foreground">Última sincronização: {new Date(integration.lastSyncedAt).toLocaleString('pt-BR')}</p>}
            <div className="mt-5 flex flex-wrap gap-2">
              {!integration?.enabled ? <button type="button" onClick={() => connectCalendar(provider.id)} className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Conectar</button> : <><button type="button" disabled={isBusy} onClick={() => void sync(provider.id)} className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"><RefreshCw className="h-4 w-4" />Sincronizar</button><button type="button" disabled={isBusy} onClick={() => void disconnect(provider.id)} className="inline-flex items-center gap-2 rounded-xl border px-4 py-2 text-sm font-semibold disabled:opacity-50"><Unplug className="h-4 w-4" />Desconectar</button></>}
            </div>
          </article>
        })}
      </div>
      {loading && <p className="text-sm text-muted-foreground">Carregando integrações...</p>}
    </section>
  )
}
