import { useEffect, useState } from 'react'
import { CheckCircle2, ClipboardCheck, Loader2, Send, XCircle } from 'lucide-react'
import {
  generateStudentAIRecommendations,
  getStudentAIRecommendationSignals,
  getStudentAIRecommendationReviews,
  publishAIProgram,
  getAIProgramSafetySnapshot,
  getAIProgramGovernanceTimeline,
  reviewStudentAIRecommendation,
  type AIRecommendationReview,
  type AIProgramSafetyResponse,
} from '../../services/ai.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

type GovernanceEvent={id:string;eventType:string;authorized:boolean;reason?:string;createdDate:string}

export function AIRecommendationReviewPanel({ clientId }: { clientId: string }) {
  const [items, setItems] = useState<AIRecommendationReview[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState<string | null>(null)
  const [notes, setNotes] = useState<Record<string, string>>({})
  const [signals, setSignals] = useState<Array<{type:string;title:string;reason:string;requiresHumanReview:boolean}>>([])
  const [generating, setGenerating] = useState(false)
  const [safety, setSafety] = useState<Record<string, AIProgramSafetyResponse | null>>({})
  const [governance, setGovernance] = useState<Record<string, GovernanceEvent[]>>({})

  const load = async () => {
    try {
      const [reviews, nextSignals] = await Promise.all([getStudentAIRecommendationReviews(clientId), getStudentAIRecommendationSignals(clientId)])
      setItems(reviews)
      setSignals(nextSignals)
      const programReviews = reviews.filter(item => item.recommendationType === 'AI_WORKOUT_PROGRAM')
      const safetyRows = await Promise.all(programReviews.slice(0, 12).map(async item => {
        try { return [item.id, await getAIProgramSafetySnapshot(item.id)] as const } catch { return [item.id, null] as const }
      }))
      setSafety(Object.fromEntries(safetyRows))
      const published = programReviews.filter(item => item.publicationId).slice(0, 12)
      const governanceRows = await Promise.all(published.map(async item => {
        try { return [item.id, await getAIProgramGovernanceTimeline(item.publicationId!)] as const } catch { return [item.id, []] as const }
      }))
      setGovernance(Object.fromEntries(governanceRows))
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar as recomendações.'))
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [clientId])

  const generate = async () => {
    setGenerating(true)
    try {
      await generateStudentAIRecommendations(clientId)
      await load()
      toast.success('Recomendação gerada e enviada para revisão.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível gerar a recomendação.'))
    } finally {
      setGenerating(false)
    }
  }

  const review = async (id: string, status: string) => {
    const note = notes[id]?.trim()
    if (status === 'CHANGES_REQUESTED' && !note) {
      toast.error('Informe o que precisa ser ajustado.')
      return
    }

    setBusy(id)
    try {
      await reviewStudentAIRecommendation(clientId, id, status, note || undefined)
      setNotes((current) => ({ ...current, [id]: '' }))
      await load()
      toast.success('Recomendação atualizada.')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível atualizar a recomendação.'))
    } finally {
      setBusy(null)
    }
  }

  const publish = async (id: string) => {
    setBusy(id)
    try {
      const result = await publishAIProgram(id)
      await load()
      toast.success(result.message)
    } catch (error) {
      const message = getApiErrorMessage(error, 'Não foi possível publicar o programa.')
      if (message.toLowerCase().includes('inválid') || message.toLowerCase().includes('segurança')) {
        toast.error('A publicação foi bloqueada porque o contexto de segurança do aluno mudou ou precisa de nova revisão.')
      } else {
        toast.error(message)
      }
    } finally {
      setBusy(null)
    }
  }

  return (
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex items-center gap-2">
          <ClipboardCheck className="h-5 w-5 text-primary" />
          <div>
            <h2 className="font-semibold text-foreground">Revisão de recomendações</h2>
            <p className="text-sm text-muted-foreground">
              A IA usa o contexto 360 real, evidências recuperadas e sinais operacionais. O profissional decide.
            </p>
          </div>
        </div>
        <button type="button" disabled={generating} onClick={() => void generate()} className="inline-flex items-center gap-2 rounded-lg bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-60">
          {generating ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
          Gerar recomendação
        </button>
      </div>
      {signals.length > 0 && (
        <div className="mt-4 grid gap-2 md:grid-cols-2">
          {signals.map((signal) => (
            <div key={signal.type + signal.title} className="rounded-xl border border-amber-500/20 bg-amber-500/5 p-3">
              <p className="text-xs font-semibold">{signal.title}</p>
              <p className="mt-1 text-xs text-muted-foreground">{signal.reason}</p>
            </div>
          ))}
        </div>
      )}

      {loading ? (
        <div className="mt-4 h-20 animate-pulse rounded-xl bg-muted" />
      ) : items.length === 0 ? (
        <p className="mt-4 text-sm text-muted-foreground">Nenhuma recomendação registrada.</p>
      ) : (
        <div className="mt-4 space-y-3">
          {items.map((item) => {
            const isBusy = busy === item.id
            const canPublish =
              item.status === 'APPROVED' &&
              item.recommendationType === 'AI_WORKOUT_PROGRAM' &&
              !item.publicationId

            return (
              <article key={item.id} className="rounded-xl border border-border p-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h3 className="font-medium text-foreground">{item.title}</h3>
                    <p className="text-xs text-muted-foreground">{item.recommendationType}</p>
                  </div>
                  <span className="rounded-full bg-muted px-2.5 py-1 text-xs font-semibold">
                    {item.publicationId ? 'PUBLICADO COMO RASCUNHO' : item.status}
                  </span>
                </div>

                <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-muted-foreground">
                  {item.content}
                </p>

                {safety[item.id]?.snapshots?.length ? (
                  <details className="mt-3 rounded-lg border border-border bg-muted/20 p-3">
                    <summary className="cursor-pointer text-xs font-semibold">Segurança e autorização</summary>
                    <div className="mt-3 space-y-2">
                      {safety[item.id]?.snapshots.map((snapshot) => (
                        <div key={snapshot.id} className="rounded-lg border border-border bg-background p-3 text-xs">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-semibold">
                              {snapshot.phase === 'APPROVAL' ? 'Aprovação' : 'Publicação'}
                            </span>
                            <span className={snapshot.blocked ? 'font-semibold text-destructive' : 'font-semibold text-primary'}>
                              {snapshot.blocked ? 'BLOQUEADO' : 'AUTORIZADO'}
                            </span>
                          </div>
                          <p className="mt-1 text-muted-foreground">
                            {snapshot.population ?? 'população não informada'} · idade {snapshot.age ?? 'não informada'} · {snapshot.matchedRuleCount} regra(s)
                          </p>
                          <p className="mt-1 text-muted-foreground">
                            {snapshot.criticalOrStop ? 'Revisão crítica/STOP detectada.' : snapshot.referralRequired ? 'Encaminhamento exigido.' : 'Sem bloqueio de segurança.'}
                          </p>
                        </div>
                      ))}
                    </div>
                  </details>
                ) : null}

                {item.publicationId && governance[item.id]?.length > 0 && (
                  <details className="mt-3 rounded-lg border border-border bg-muted/20 p-3">
                    <summary className="cursor-pointer text-xs font-semibold">Linha do tempo de governança</summary>
                    <div className="mt-3 space-y-2">
                      {governance[item.id].map((event) => (
                        <div key={event.id} className="rounded-lg border border-border bg-background p-3 text-xs">
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <span className="font-semibold">{event.eventType}</span>
                            <span className={event.authorized ? 'font-semibold text-primary' : 'font-semibold text-destructive'}>
                              {event.authorized ? 'AUTORIZADO' : 'BLOQUEADO'}
                            </span>
                          </div>
                          {event.reason && <p className="mt-1 text-muted-foreground">{event.reason}</p>}
                          <p className="mt-1 text-muted-foreground">{new Date(event.createdDate).toLocaleString('pt-BR')}</p>
                        </div>
                      ))}
                    </div>
                  </details>
                )}

                {item.evidenceContext && (
                  <details className="mt-3">
                    <summary className="cursor-pointer text-xs font-semibold text-foreground">
                      Ver evidências utilizadas
                    </summary>
                    <pre className="mt-2 max-h-48 overflow-auto whitespace-pre-wrap rounded-lg bg-muted p-3 text-xs text-muted-foreground">
                      {item.evidenceContext}
                    </pre>
                  </details>
                )}

                {item.reviewerNote && (
                  <div className="mt-3 rounded-lg bg-muted p-3 text-xs text-muted-foreground">
                    <strong className="text-foreground">Observação da revisão:</strong> {item.reviewerNote}
                  </div>
                )}

                {item.status === 'PENDING' && (
                  <div className="mt-3 space-y-2">
                    <textarea
                      value={notes[item.id] ?? ''}
                      onChange={(event) =>
                        setNotes((current) => ({ ...current, [item.id]: event.target.value }))
                      }
                      maxLength={1000}
                      rows={2}
                      placeholder="Observação opcional. Obrigatória para solicitar ajustes."
                      className="w-full resize-none rounded-lg border border-border bg-background px-3 py-2 text-xs outline-none focus:ring-2 focus:ring-primary"
                    />
                    <div className="flex flex-wrap gap-2">
                      <button
                        type="button"
                        disabled={isBusy}
                        onClick={() => void review(item.id, 'APPROVED')}
                        className="inline-flex items-center gap-2 rounded-lg bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-60"
                      >
                        {isBusy ? <Loader2 className="h-4 w-4 animate-spin" /> : <CheckCircle2 className="h-4 w-4" />}
                        Aprovar
                      </button>
                      <button
                        type="button"
                        disabled={isBusy}
                        onClick={() => void review(item.id, 'CHANGES_REQUESTED')}
                        className="rounded-lg border border-border px-3 py-2 text-xs font-semibold hover:bg-muted disabled:opacity-60"
                      >
                        Solicitar ajustes
                      </button>
                      <button
                        type="button"
                        disabled={isBusy}
                        onClick={() => void review(item.id, 'REJECTED')}
                        className="inline-flex items-center gap-2 rounded-lg border border-destructive/30 px-3 py-2 text-xs font-semibold text-destructive hover:bg-destructive/5 disabled:opacity-60"
                      >
                        <XCircle className="h-4 w-4" />
                        Rejeitar
                      </button>
                    </div>
                  </div>
                )}

                {canPublish && (
                  <div className="mt-3 rounded-lg border border-primary/20 bg-primary/5 p-3">
                    <p className="text-xs text-muted-foreground">
                      A aprovação não ativa nem atribui o programa. A publicação abaixo cria um plano inativo para conferência final.
                    </p>
                    <button
                      type="button"
                      disabled={isBusy}
                      onClick={() => void publish(item.id)}
                      className="mt-2 inline-flex items-center gap-2 rounded-lg bg-primary px-3 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-60"
                    >
                      {isBusy ? <Loader2 className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />}
                      Publicar como rascunho
                    </button>
                  </div>
                )}

                {item.publicationId && (
                  <p className="mt-3 text-xs text-muted-foreground">
                    Programa criado para revisão final. ID do plano: {item.publicationId}
                  </p>
                )}
              </article>
            )
          })}
        </div>
      )}
    </section>
  )
}
