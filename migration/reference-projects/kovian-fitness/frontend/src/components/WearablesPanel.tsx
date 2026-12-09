import { useEffect, useState } from "react"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import toast from '@/utils/toast'
import { getApiErrorMessage } from '@/utils/errorHandler'
import { connectWearable, disconnectWearable, getWearableConnections, getWearableSummary, getClientWearableConnections, getClientWearableSummary, syncWearable, type WearableConnection, type WearableProvider, type WearableSummary } from "@/services/wearable.service"

const providers: Array<{ id: WearableProvider; label: string; local: boolean }> = [
  { id: "APPLE_HEALTH", label: "Apple Health", local: true },
  { id: "HEALTH_CONNECT", label: "Google Health Connect", local: true },
  { id: "GARMIN", label: "Garmin", local: false },
  { id: "FITBIT", label: "Fitbit", local: false },
  { id: "POLAR", label: "Polar", local: false },
  { id: "STRAVA", label: "Strava", local: false },
]

export default function WearablesPanel({ clientId }: { clientId?: string }) {
  const [connections, setConnections] = useState<WearableConnection[]>([])
  const [summary, setSummary] = useState<WearableSummary | null>(null)
  const [busy, setBusy] = useState<string | null>(null)

  const load = async () => {
    try {
      const [c, s] = await Promise.all(clientId ? [getClientWearableConnections(clientId), getClientWearableSummary(clientId, 30)] : [getWearableConnections(), getWearableSummary(30)])
      setConnections(c); setSummary(s)
    } catch (e: unknown) {
      toast.error(getApiErrorMessage(e, "Não foi possível carregar as integrações."))
    }
  }

  useEffect(() => { void load() }, [clientId])

  const run = async (provider: WearableProvider) => {
    setBusy(provider)
    try {
      const existing = connections.find(c => c.provider === provider)
      if (existing?.status === "CONNECTED") await syncWearable(provider)
      else await connectWearable(provider, true)
      await load()
      toast.success(existing?.status === "CONNECTED" ? "Sincronização solicitada." : "Consentimento registrado. A integração está pronta para receber/sincronizar dados.")
    } catch (e: unknown) {
      toast.error(getApiErrorMessage(e, "Não foi possível concluir a ação."))
    } finally { setBusy(null) }
  }

  const disconnect = async (provider: WearableProvider) => {
    setBusy(provider)
    try { await disconnectWearable(provider); await load() }
    catch (e: unknown) { toast.error(getApiErrorMessage(e, "Não foi possível revogar o consentimento.")) }
    finally { setBusy(null) }
  }

  return (
    <Card>
      <CardHeader><CardTitle>Integrações de saúde e atividade</CardTitle></CardHeader>
      <CardContent className="space-y-4">
        <p className="text-sm text-muted-foreground">Dados externos entram como contexto e sinais. Eles não substituem silenciosamente os registros operacionais do KOVIAN Fitness.</p>
        <div className="grid gap-3 md:grid-cols-2">
          {providers.map(p => {
            const c = connections.find(x => x.provider === p.id)
            return <div key={p.id} className="flex items-center justify-between rounded-lg border p-3">
              <div><div className="font-medium">{p.label}</div><div className="text-xs text-muted-foreground">{p.local ? "Fonte do dispositivo" : "Integração externa"}</div></div>
              <div className="flex items-center gap-2">
                <span className="rounded-full bg-muted px-2 py-1 text-xs font-medium" >{c?.status ?? "DISCONNECTED"}</span>
                {c?.status === "CONNECTED" ? <Button size="sm" variant="outline" disabled={busy===p.id} onClick={() => disconnect(p.id)}>Revogar</Button> : <Button size="sm" disabled={busy===p.id} onClick={() => run(p.id)}>{busy===p.id ? "..." : "Conectar"}</Button>}
              </div>
            </div>
          })}
        </div>
        {summary && <div className="grid gap-3 md:grid-cols-3">{summary.metrics.slice(0,6).map(m => <div key={m.metricType+m.unit} className="rounded-lg border p-3"><div className="text-xs text-muted-foreground">{m.metricType}</div><div className="text-lg font-semibold">{m.averageValue == null ? "—" : Number(m.averageValue).toFixed(1)} {m.unit ?? ""}</div><div className="text-xs text-muted-foreground">{m.samples} registros</div></div>)}</div>}
      </CardContent>
    </Card>
  )
}
