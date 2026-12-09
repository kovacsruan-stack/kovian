import { useState } from 'react'
import { Brain, Loader2, Sparkles } from 'lucide-react'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card'
import { generateAIWorkout, generateStudentAIMessageDraft, getDailyAISummary, getStudentAIInsight, getStudentAIPerformanceSummary, getStudentAIRecommendationSignals, generateStudentAIRecommendations, reviewStudentAIRecommendation, publishAIProgram, type AIInsightResponse } from '../services/ai.service'

const InternalAI = () => {
  const [clientId, setClientId] = useState('')
  const [purpose, setPurpose] = useState('Retomar contato e incentivar a continuidade dos treinos')
  const [tone, setTone] = useState('amigável e profissional')
  const [result, setResult] = useState<AIInsightResponse | null>(null)
  const [loading, setLoading] = useState<'daily' | 'student' | 'message' | 'workout' | 'performance' | null>(null)
  const [workoutGoal, setWorkoutGoal] = useState('Hipertrofia e desenvolvimento geral')
  const [workoutLevel, setWorkoutLevel] = useState('INTERMEDIARIO')
  const [workoutDays, setWorkoutDays] = useState(4)
  const [workoutWeeks, setWorkoutWeeks] = useState(8)
  const [workoutConstraints, setWorkoutConstraints] = useState('')
  const [workoutEquipment, setWorkoutEquipment] = useState('')
  const [workoutPreferences, setWorkoutPreferences] = useState('')
  const [signals, setSignals] = useState<Array<{type:string;title:string;reason:string;requiresHumanReview:boolean}>>([])

  const runDaily = async () => { setLoading('daily'); try { setResult(await getDailyAISummary()) } finally { setLoading(null) } }
  const runStudent = async () => { if (!clientId.trim()) return; setLoading('student'); try { setResult(await getStudentAIInsight(clientId.trim())) } finally { setLoading(null) } }
  const runPerformance = async () => { if (!clientId.trim()) return; setLoading('performance'); try { setResult(await getStudentAIPerformanceSummary(clientId.trim())); setSignals(await getStudentAIRecommendationSignals(clientId.trim())) } finally { setLoading(null) } }
  const runRecommendations = async () => { if (!clientId.trim()) return; setLoading('student'); try { setSignals(await getStudentAIRecommendationSignals(clientId.trim())); setResult(await generateStudentAIRecommendations(clientId.trim(), 'ações práticas para o acompanhamento atual')) } finally { setLoading(null) } }
  const runWorkout = async () => {
    setLoading('workout')
    try {
      setResult(await generateAIWorkout({
        clientId: clientId.trim() || undefined,
        goal: workoutGoal,
        level: workoutLevel,
        sessionsPerWeek: workoutDays,
        durationWeeks: workoutWeeks,
        equipment: workoutEquipment || undefined,
        constraints: workoutConstraints || undefined,
        preferences: workoutPreferences || undefined,
      }))
    } finally { setLoading(null) }
  }
  const approveProgram = async () => {
    if (!result?.reviewId || !clientId.trim()) return
    setLoading('workout')
    try {
      const review = await reviewStudentAIRecommendation(clientId.trim(), result.reviewId, 'APPROVED')
      setResult({ ...result, reviewStatus: review.status })
    } finally { setLoading(null) }
  }

  const publishApprovedProgram = async () => {
    if (!result?.reviewId) return
    setLoading('workout')
    try {
      const publication = await publishAIProgram(result.reviewId)
      setResult({
        ...result,
        reviewStatus: 'APPROVED',
        content: result.content + "\n\nPLANO CRIADO: " + publication.workoutPlanId + "\nStatus: rascunho/inativo para revisão final.",
      })
    } finally { setLoading(null) }
  }

  const runMessageDraft = async () => { if (!clientId.trim()) return; setLoading('message'); try { setResult(await generateStudentAIMessageDraft(clientId.trim(), { purpose, tone })) } finally { setLoading(null) } }

  return (
    <div className="space-y-6">
      <div className="rounded-2xl bg-gradient-to-r from-violet-600 to-indigo-600 p-6 text-white md:p-8"><div className="flex items-center gap-3"><div className="rounded-xl bg-white/15 p-3"><Brain className="h-7 w-7" /></div><div><h1 className="text-2xl font-bold md:text-3xl">IA interna</h1><p className="mt-1 text-indigo-100">Insights e apoio operacional para TRAINER e ADMIN.</p></div></div></div>
      <div className="grid gap-4 md:grid-cols-3">
        <Card><CardHeader><CardTitle>Resumo diário</CardTitle><CardDescription>Indicadores operacionais atuais.</CardDescription></CardHeader><CardContent><button type="button" onClick={() => void runDaily()} disabled={loading !== null} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60">{loading === 'daily' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}Gerar resumo</button></CardContent></Card>
        <Card><CardHeader><CardTitle>Insight de aluno</CardTitle><CardDescription>Dados operacionais autorizados do Aluno 360°.</CardDescription></CardHeader><CardContent className="space-y-3"><input value={clientId} onChange={(e) => setClientId(e.target.value)} placeholder="ID do aluno (opcional para programa)" className="w-full rounded-xl border bg-background px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-primary" /><button type="button" onClick={() => void runStudent()} disabled={loading !== null || !clientId.trim()} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60">{loading === 'student' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}Gerar insight</button></CardContent></Card>
        <Card><CardHeader><CardTitle>Mensagem para aluno</CardTitle><CardDescription>Gera apenas um rascunho. O treinador revisa e envia.</CardDescription></CardHeader><CardContent className="space-y-3"><input value={purpose} onChange={(e) => setPurpose(e.target.value)} placeholder="Objetivo da mensagem" className="w-full rounded-xl border bg-background px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-primary" maxLength={500} /><input value={tone} onChange={(e) => setTone(e.target.value)} placeholder="Tom" className="w-full rounded-xl border bg-background px-3 py-2 text-sm outline-none focus:ring-2 focus:ring-primary" maxLength={100} /><button type="button" onClick={() => void runMessageDraft()} disabled={loading !== null || !clientId.trim()} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60">{loading === 'message' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}Gerar rascunho</button></CardContent></Card>
      </div>
      <Card><CardHeader><CardTitle>Performance 360°</CardTitle><CardDescription>Conecta check-ins, corrida e wearables dos últimos 30 dias para gerar uma leitura operacional do aluno.</CardDescription></CardHeader><CardContent><button type="button" onClick={() => void runPerformance()} disabled={loading !== null || !clientId.trim()} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60">{loading === 'performance' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}Analisar Performance 360°</button></CardContent></Card>
      <Card><CardHeader><CardTitle>Recomendações 360°</CardTitle><CardDescription>Combina sinais determinísticos com IA. Nenhuma recomendação altera dados automaticamente.</CardDescription></CardHeader><CardContent className="space-y-3"><button type="button" onClick={() => void runRecommendations()} disabled={loading !== null || !clientId.trim()} className="inline-flex items-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60">{loading === 'student' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}Gerar recomendações</button>{signals.length > 0 && <div className="space-y-2">{signals.map((s,i)=><div key={i} className="rounded-xl border p-3"><p className="font-medium text-sm">{s.title}</p><p className="text-xs text-muted-foreground mt-1">{s.reason}</p></div>)}</div>}</CardContent></Card>
      <Card><CardHeader><CardTitle>Gerar programa contextual</CardTitle><CardDescription>Com ID do aluno, a IA recebe apenas o contexto operacional que o treinador pode acessar. A saída continua sendo sugestão para revisão humana.</CardDescription></CardHeader><CardContent className="grid gap-3 md:grid-cols-2"><input value={workoutGoal} onChange={e => setWorkoutGoal(e.target.value)} className="rounded-xl border bg-background px-3 py-2 text-sm" placeholder="Objetivo" maxLength={500}/><input value={workoutLevel} onChange={e => setWorkoutLevel(e.target.value)} className="rounded-xl border bg-background px-3 py-2 text-sm" placeholder="Nível" maxLength={40}/><input type="number" min="1" max="7" value={workoutDays} onChange={e => setWorkoutDays(Number(e.target.value))} className="rounded-xl border bg-background px-3 py-2 text-sm" aria-label="Sessões por semana"/><input type="number" min="1" max="52" value={workoutWeeks} onChange={e => setWorkoutWeeks(Number(e.target.value))} className="rounded-xl border bg-background px-3 py-2 text-sm" aria-label="Duração em semanas"/><input value={workoutEquipment} onChange={e => setWorkoutEquipment(e.target.value)} className="rounded-xl border bg-background px-3 py-2 text-sm" placeholder="Equipamentos disponíveis" maxLength={1000}/><input value={workoutConstraints} onChange={e => setWorkoutConstraints(e.target.value)} className="rounded-xl border bg-background px-3 py-2 text-sm" placeholder="Restrições/observações" maxLength={2000}/><input value={workoutPreferences} onChange={e => setWorkoutPreferences(e.target.value)} className="rounded-xl border bg-background px-3 py-2 text-sm md:col-span-2" placeholder="Preferências" maxLength={1000}/><button type="button" onClick={() => void runWorkout()} disabled={loading !== null} className="inline-flex items-center justify-center gap-2 rounded-xl bg-primary px-4 py-2 text-sm font-semibold text-primary-foreground disabled:opacity-60 md:col-span-2">{loading === 'workout' ? <Loader2 className="h-4 w-4 animate-spin" /> : <Sparkles className="h-4 w-4" />}Gerar sugestão contextual</button></CardContent></Card>
      {result && <Card><CardHeader><div className="flex items-center justify-between gap-3"><div><CardTitle>{result.title}</CardTitle><CardDescription>{result.generatedByAI ? `Gerado por ${result.model}` : 'Modo de configuração'}</CardDescription></div><span className="rounded-full bg-muted px-3 py-1 text-xs font-medium">{result.type}</span></div></CardHeader><CardContent><pre className="max-h-[32rem] overflow-auto whitespace-pre-wrap text-sm leading-7 text-foreground">{result.content}</pre>{result.type === 'student_message_draft' && <p className="mt-4 text-xs text-muted-foreground">Revise o texto antes de enviar ao aluno. Nenhum envio automático é realizado.</p>}{result.type === 'workout_generation' && <div className="mt-4 flex flex-wrap items-center gap-3"><p className="text-xs text-muted-foreground">A sugestão não altera a prescrição. Primeiro o treinador aprova; depois pode publicar o plano como rascunho inativo para conferência final.</p>{result.reviewId && result.reviewStatus === 'PENDING' && clientId.trim() && <button type="button" onClick={() => void approveProgram()} disabled={loading!==null} className="rounded-xl bg-primary px-4 py-2 text-xs font-semibold text-primary-foreground disabled:opacity-60">Aprovar recomendação</button>}{result.reviewId && result.reviewStatus === 'APPROVED' && <button type="button" onClick={() => void publishApprovedProgram()} disabled={loading!==null} className="rounded-xl border border-border px-4 py-2 text-xs font-semibold hover:bg-muted disabled:opacity-60">Publicar como rascunho</button>}</div>}</CardContent></Card>}
    </div>
  )
}
export default InternalAI
