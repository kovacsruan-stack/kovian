import { useEffect, useState } from 'react'
import { CheckCircle2, Clock3, RotateCcw, ShieldCheck, TriangleAlert, Play } from 'lucide-react'
import {
  executeStudentAIActionRegistry,
  getStudentAIActionAudit,
  getStudentAIActionsRegistry,
  rollbackStudentAIAction,
  type AIActionAuditSnapshot,
  type AIActionRegistryItem,
} from '../../services/ai.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

const STATUS_LABEL: Record<string, string> = {
  PREVIEW: 'Pronta para executar',
  EXECUTING: 'Executando',
  EXECUTED: 'Executada',
  ROLLED_BACK: 'Revertida',
  FAILED: 'Falhou',
}

const STATUS_CLASS: Record<string, string> = {
  PREVIEW: 'bg-amber-500/10 text-amber-700',
  EXECUTING: 'bg-blue-500/10 text-blue-700',
  EXECUTED: 'bg-emerald-500/10 text-emerald-700',
  ROLLED_BACK: 'bg-muted text-muted-foreground',
  FAILED: 'bg-red-500/10 text-red-700',
}

export function AIActionAuditPanel({ clientId }: { clientId: string }) {
  const [items, setItems] = useState<AIActionRegistryItem[]>([])
  const [audit, setAudit] = useState<Record<string, AIActionAuditSnapshot[]>>({})
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState<string | null>(null)
  const [confirming, setConfirming] = useState<string | null>(null)

  const load = async () => {
    try {
      const list = await getStudentAIActionsRegistry(clientId)
      setItems(list)
      const rows = await Promise.all(
        list.slice(0, 8).map(async action => [action.id, await getStudentAIActionAudit(clientId, action.id)] as const),
      )
      setAudit(Object.fromEntries(rows))
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar a auditoria das ações.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    setLoading(true)
    void load()
  }, [clientId])

  const execute = async (id: string) => {
    setBusy(id)
    setConfirming(null)
    try {
      await executeStudentAIActionRegistry(clientId, id)
      await load()
      toast.success('Ação executada e registrada na auditoria.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível executar a ação. Nenhuma alteração foi confirmada.'))
    } finally {
      setBusy(null)
    }
  }

  const rollback = async (id: string) => {
    setBusy(id)
    setConfirming(null)
    try {
      await rollbackStudentAIAction(clientId, id)
      await load()
      toast.success('Ação revertida com segurança.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível reverter a ação. O estado atual não foi sobrescrito.'))
    } finally {
      setBusy(null)
    }
  }

  if (loading) {
    return <section className="rounded-2xl border border-border bg-card p-5"><div className="h-24 animate-pulse rounded-xl bg-muted" /></section>
  }

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex items-center gap-2">
        <ShieldCheck className="h-5 w-5 text-primary" />
        <div>
          <h2 className="font-semibold">Ações IA controladas</h2>
          <p className="text-sm text-muted-foreground">Execução e reversão passam pelo Action Registry e ficam registradas antes/depois.</p>
        </div>
      </div>

      {items.length === 0 ? (
        <p className="mt-4 text-sm text-muted-foreground">Nenhuma ação controlada registrada para este aluno.</p>
      ) : (
        <div className="mt-4 space-y-3">
          {items.slice(0, 8).map(item => {
            const status = item.status.toUpperCase()
            const isBusy = busy === item.id
            const isConfirming = confirming === item.id
            return (
              <article key={item.id} className="rounded-xl border border-border p-4">
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="min-w-0">
                    <p className="font-medium text-foreground">{formatActionType(item.actionType)}</p>
                    <p className="mt-1 text-xs text-muted-foreground">
                      Criada em {new Date(item.createdDate).toLocaleString('pt-BR')}
                    </p>
                  </div>
                  <span className={`shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold ${STATUS_CLASS[status] ?? 'bg-muted text-muted-foreground'}`}>
                    {STATUS_LABEL[status] ?? status}
                  </span>
                </div>

                {item.preview && (
                  <div className="mt-3 rounded-lg bg-muted/50 p-3 text-sm text-foreground">
                    {renderPreview(item.preview)}
                  </div>
                )}

                {item.errorMessage && (
                  <div className="mt-3 rounded-lg border border-red-500/20 bg-red-500/5 p-3 text-sm text-red-700">
                    <div className="flex items-start gap-2">
                      <TriangleAlert className="mt-0.5 h-4 w-4 shrink-0" />
                      <div>
                        <p className="font-semibold">Falha registrada</p>
                        <p className="mt-1">{item.errorMessage}</p>
                      </div>
                    </div>
                  </div>
                )}

                {audit[item.id]?.map(snapshot => (
                  <details key={snapshot.id} className="mt-3 rounded-lg border border-border bg-muted/30 p-3">
                    <summary className="cursor-pointer text-xs font-semibold">
                      {snapshot.phase === 'ROLLBACK' ? 'Reversão registrada' : 'Execução registrada'} · {formatActionType(snapshot.entityType)}
                    </summary>
                    <div className="mt-2 grid gap-3 md:grid-cols-2">
                      <pre className="max-h-40 overflow-auto whitespace-pre-wrap text-[11px] text-muted-foreground">Antes{String.fromCharCode(10)}{snapshot.beforeState || 'Sem snapshot'}</pre>
                      <pre className="max-h-40 overflow-auto whitespace-pre-wrap text-[11px] text-muted-foreground">Depois{String.fromCharCode(10)}{snapshot.afterState || 'Sem snapshot'}</pre>
                    </div>
                  </details>
                ))}

                {isConfirming ? (
                  <div className="mt-3 rounded-xl border border-amber-500/30 bg-amber-500/5 p-3">
                    <div className="flex items-start gap-2">
                      <TriangleAlert className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
                      <div className="text-sm">
                        <p className="font-semibold text-foreground">{status === 'PREVIEW' ? 'Confirmar execução?' : 'Confirmar reversão?'}</p>
                        <p className="mt-1 text-muted-foreground">
                          {status === 'PREVIEW'
                            ? 'A alteração será aplicada pela ação tipada e registrada na auditoria.'
                            : 'A reversão só será aplicada se o estado atual ainda corresponder ao estado produzido pela ação.'}
                        </p>
                      </div>
                    </div>
                    <div className="mt-3 flex flex-wrap gap-2">
                      <button type="button" disabled={isBusy} onClick={() => void (status === 'PREVIEW' ? execute(item.id) : rollback(item.id))} className="inline-flex items-center gap-2 rounded-lg bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-60">
                        {isBusy ? 'Processando...' : status === 'PREVIEW' ? 'Confirmar execução' : 'Confirmar reversão'}
                      </button>
                      <button type="button" disabled={isBusy} onClick={() => setConfirming(null)} className="rounded-lg border border-border px-3 py-2 text-xs font-semibold hover:bg-muted disabled:opacity-60">Cancelar</button>
                    </div>
                  </div>
                ) : status === 'PREVIEW' ? (
                  <button type="button" disabled={isBusy} onClick={() => setConfirming(item.id)} className="mt-3 inline-flex items-center gap-2 rounded-lg bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:cursor-not-allowed disabled:opacity-60">
                    <Play className="h-4 w-4" />{isBusy ? 'Executando...' : 'Executar ação'}
                  </button>
                ) : status === 'EXECUTING' ? (
                  <div className="mt-3 inline-flex items-center gap-2 text-xs font-semibold text-blue-700"><Clock3 className="h-4 w-4" />Processando ação...</div>
                ) : status === 'EXECUTED' ? (
                  <button type="button" disabled={isBusy} onClick={() => setConfirming(item.id)} className="mt-3 inline-flex items-center gap-2 rounded-lg border border-border px-3 py-2 text-xs font-semibold hover:bg-muted disabled:cursor-not-allowed disabled:opacity-60">
                    <RotateCcw className="h-4 w-4" />{isBusy ? 'Revertendo...' : 'Reverter ação'}
                  </button>
                ) : status === 'FAILED' ? (
                  <div className="mt-3 inline-flex items-center gap-2 text-xs font-semibold text-red-700"><TriangleAlert className="h-4 w-4" />Ação encerrada com falha. Crie um novo preview após corrigir a condição.</div>
                ) : (
                  <div className="mt-3 inline-flex items-center gap-2 text-xs font-semibold text-muted-foreground"><CheckCircle2 className="h-4 w-4" />Ciclo encerrado</div>
                )}
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}

function formatActionType(value: string) {
  return value
    .replaceAll('_', ' ')
    .toLowerCase()
    .replace(/(^|\s)\S/g, char => char.toUpperCase())
}

function renderPreview(value: string) {
  try {
    const parsed = JSON.parse(value) as Record<string, unknown>
    return <pre className="whitespace-pre-wrap text-xs">{JSON.stringify(parsed, null, 2)}</pre>
  } catch {
    return <p>{value}</p>
  }
}
