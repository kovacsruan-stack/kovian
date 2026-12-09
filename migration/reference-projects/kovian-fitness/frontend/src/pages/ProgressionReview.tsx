import { useEffect, useMemo, useState } from 'react'
import { Activity, ArrowDown, ArrowUp, Check, RefreshCw, Sparkles, X } from 'lucide-react'
import {
  CartesianGrid,
  Line,
  LineChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { analyzeAndCreateProgressionSuggestion, analyzeProgression, applyProgressionSuggestion, getAssignedPlans, getProgressionSuggestionsByAssignment, getWorkoutPerformanceHistory, getExercisePerformance, getWorkoutPlanById, reviewProgressionSuggestion, type ClientWorkoutPlanResponse, type ProgressionAnalysisResponse, type ProgressionSuggestionResponse, type WorkoutPerformanceHistoryResponse, type WorkoutPlanExerciseResponse, type WorkoutPlanResponse } from '../services/workout.service'
import toast from '../utils/toast'
import { ExercisePerformanceDetailPanel } from '../components/workouts/ExercisePerformanceDetailPanel'
import { getApiErrorMessage } from '../utils/errorHandler'

const statusLabel: Record<ProgressionSuggestionResponse['status'], string> = {
  PENDING: 'Pendente', APPROVED: 'Aprovada', REJECTED: 'Rejeitada', APPLIED: 'Aplicada', EXPIRED: 'Expirada'
}
const strategyLabel: Record<string, string> = {
  NONE: 'Sem estratégia', ADD_LOAD: 'Aumentar carga', ADD_REPS: 'Aumentar reps', DOUBLE_PROGRESSION: 'Dupla progressão', PERCENT_LOAD: 'Percentual de carga', RPE_AUTOREGULATION: 'Autoregulação por RPE'
}
const formatNumber = (value: number | null | undefined) => value == null ? '—' : Number(value).toFixed(1).replace('.0', '')

export default function ProgressionReview() {
  const [assignments, setAssignments] = useState<ClientWorkoutPlanResponse[]>([])
  const [assignmentId, setAssignmentId] = useState('')
  const [plan, setPlan] = useState<WorkoutPlanResponse | null>(null)
  const [exerciseId, setExerciseId] = useState('')
  const [suggestions, setSuggestions] = useState<ProgressionSuggestionResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [working, setWorking] = useState(false)
  const [reviewNote, setReviewNote] = useState('')
  const [analysis, setAnalysis] = useState<ProgressionAnalysisResponse | null>(null)
  const [performanceHistory, setPerformanceHistory] = useState<WorkoutPerformanceHistoryResponse[]>([])
  const [performance, setPerformance] = useState<import('../types/workout.types').ExercisePerformanceResponse | null>(null)
  const [historyLoading, setHistoryLoading] = useState(false)
  const [cycleComparisons, setCycleComparisons] = useState<Array<{ assignmentId: string; name: string; startDate: string; sessions: number; averageLoadKg: number | null; volumeKg: number | null }>>([])
  const [cycleLoading, setCycleLoading] = useState(false)
  const [weeklyView, setWeeklyView] = useState(false)

  const selectedExercise = useMemo(() => plan?.exercises.find(exercise => exercise.id === exerciseId) ?? null, [plan, exerciseId])
  const latestSuggestion = useMemo(() => suggestions.find(item => item.workoutPlanExerciseId === exerciseId) ?? null, [suggestions, exerciseId])

  const loadAssignments = async () => {
    setLoading(true)
    try {
      const response = await getAssignedPlans(0, 100)
      setAssignments(response.content)
      setAssignmentId(current => current || response.content[0]?.id || '')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar os programas atribuídos.'))
    } finally { setLoading(false) }
  }

  const loadAssignmentContext = async (id: string) => {
    if (!id) { setPlan(null); setSuggestions([]); return }
    setLoading(true)
    try {
      const assignment = assignments.find(item => item.id === id)
      if (!assignment) return
      const [loadedPlan, loadedSuggestions] = await Promise.all([
        getWorkoutPlanById(assignment.workoutPlan.id),
        getProgressionSuggestionsByAssignment(id)
      ])
      setPlan(loadedPlan)
      setSuggestions(loadedSuggestions)
      setAnalysis(null)
      setPerformanceHistory([])
      setExerciseId(current => loadedPlan.exercises.some(item => item.id === current) ? current : loadedPlan.exercises[0]?.id || '')
    } catch (error) {
      toast.error(getApiErrorMessage(error, 'Não foi possível carregar o contexto de progressão.'))
    } finally { setLoading(false) }
  }

  useEffect(() => { void loadAssignments() }, [])
  useEffect(() => { if (assignmentId) void loadAssignmentContext(assignmentId) }, [assignmentId, assignments])

  useEffect(() => {
    if (!assignmentId || !selectedExercise) {
      setPerformanceHistory([])
      setPerformance(null)
      return
    }
    let cancelled = false
    setHistoryLoading(true)
    void Promise.all([
      getWorkoutPerformanceHistory(assignmentId, selectedExercise.exercise.exerciseId, 8),
      getExercisePerformance(assignmentId, selectedExercise.exercise.exerciseId, 12),
    ])
      .then(([history, summary]) => { if (!cancelled) { setPerformanceHistory(history); setPerformance(summary) } })
      .catch(() => { if (!cancelled) setPerformanceHistory([]) })
      .finally(() => { if (!cancelled) setHistoryLoading(false) })
    return () => { cancelled = true }
  }, [assignmentId, selectedExercise])

  const chartData = useMemo<Array<{ date: string; session: string | number; load: number | null; volume: number | null }>>(() => {
    const sessions = (performance?.sessions ?? []).map((item, index) => ({
      date: item.date,
      session: index + 1,
      load: item.averageLoadKg,
      volume: item.volumeKg,
    }))
    if (!weeklyView) return sessions
    const weeks = new Map<string, { session: string; loadValues: number[]; volume: number }>()
    sessions.forEach(item => {
      const date = new Date(item.date)
      const day = date.getDay()
      date.setDate(date.getDate() - (day === 0 ? 6 : day - 1))
      const key = date.toISOString().slice(0, 10)
      const current = weeks.get(key) ?? { session: key, loadValues: [], volume: 0 }
      if (item.load != null) current.loadValues.push(item.load)
      current.volume += item.volume ?? 0
      weeks.set(key, current)
    })
    return [...weeks.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([key, item]) => ({
      date: key,
      session: new Date(key).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' }),
      load: item.loadValues.length ? item.loadValues.reduce((a, b) => a + b, 0) / item.loadValues.length : null,
      volume: item.volume || null,
    }))
  }, [performanceHistory, weeklyView])

  useEffect(() => {
    if (!assignmentId || !selectedExercise) { setCycleComparisons([]); return }
    let cancelled = false
    const loadCycles = async () => {
      setCycleLoading(true)
      try {
        const candidates = assignments.filter(item => item.id !== assignmentId).slice(0, 5)
        const comparisons = await Promise.all(candidates.map(async assignment => {
          try {
            const candidatePlan = await getWorkoutPlanById(assignment.workoutPlan.id)
            if (!candidatePlan.exercises.some(item => item.exercise.exerciseId === selectedExercise.exercise.exerciseId)) return null
            const history = await getWorkoutPerformanceHistory(assignment.id, selectedExercise.exercise.exerciseId, 8)
            const weightedSets = history.flatMap(item => item.sets).filter(set => set.weightUsed != null && set.repsCompleted != null)
            const averageLoad = weightedSets.length ? weightedSets.reduce((sum, set) => sum + Number(set.weightUsed), 0) / weightedSets.length : null
            const volume = weightedSets.reduce((sum, set) => sum + Number(set.weightUsed) * Number(set.repsCompleted), 0)
            return { assignmentId: assignment.id, name: assignment.workoutPlan.name, startDate: assignment.startDate ?? assignment.assignedDate, sessions: history.length, averageLoadKg: averageLoad, volumeKg: volume || null }
          } catch { return null }
        }))
        if (!cancelled) setCycleComparisons(comparisons.filter((item): item is NonNullable<typeof item> => item != null))
      } finally {
        if (!cancelled) setCycleLoading(false)
      }
    }
    void loadCycles()
    return () => { cancelled = true }
  }, [assignmentId, assignments, selectedExercise])

  const analyze = async () => {
    if (!assignmentId || !selectedExercise) return
    setWorking(true)
    try {
      const request = { workoutPlanExerciseId: selectedExercise.id, assignmentId, sessionsLimit: 5 }
      const suggestion = await analyzeAndCreateProgressionSuggestion(request)
      const analysisResult = await analyzeProgression(request)
      setAnalysis(analysisResult)
      setSuggestions(current => [suggestion, ...current.filter(item => item.id !== suggestion.id)])
      toast.success('Análise concluída e sugestão registrada para revisão.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível analisar a progressão.')) }
    finally { setWorking(false) }
  }

  const review = async (approve: boolean) => {
    if (!latestSuggestion) return
    setWorking(true)
    try {
      const updated = await reviewProgressionSuggestion(latestSuggestion.id, { approve, note: reviewNote.trim() || undefined })
      setSuggestions(current => current.map(item => item.id === updated.id ? updated : item))
      toast.success(approve ? 'Sugestão aprovada.' : 'Sugestão rejeitada.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível revisar a sugestão.')) }
    finally { setWorking(false) }
  }

  const apply = async () => {
    if (!latestSuggestion || latestSuggestion.status !== 'APPROVED') return
    setWorking(true)
    try {
      const updated = await applyProgressionSuggestion(latestSuggestion.id)
      setSuggestions(current => current.map(item => item.id === updated.id ? updated : item))
      if (plan) setPlan(await getWorkoutPlanById(plan.id))
      toast.success('Progressão aplicada à prescrição.')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível aplicar a progressão.')) }
    finally { setWorking(false) }
  }

  const refresh = async () => {
    await loadAssignments()
    if (assignmentId) await loadAssignmentContext(assignmentId)
  }

  return <div className="space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8">
      <p className="text-xs font-bold uppercase tracking-[0.18em] text-emerald-100">KOVIAN Fitness • Prescrição 2.0</p>
      <h1 className="mt-2 text-2xl font-bold md:text-3xl">Revisão de progressão</h1>
      <p className="mt-2 max-w-3xl text-sm text-emerald-50">Histórico de execução → análise → sugestão → revisão humana → aplicação na prescrição.</p>
    </header>

    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
      <div className="flex flex-col gap-3 md:flex-row md:items-end">
        <label className="flex-1 text-sm font-medium">Programa atribuído
          <select value={assignmentId} onChange={event => setAssignmentId(event.target.value)} disabled={loading} className="mt-1 h-11 w-full rounded-xl border border-border bg-background px-3 text-sm">
            {assignments.length === 0 ? <option value="">Nenhum programa atribuído</option> : assignments.map(item => <option key={item.id} value={item.id}>{item.workoutPlan.name} • {item.status} • {new Date(item.startDate ?? item.assignedDate).toLocaleDateString('pt-BR')}</option>)}
          </select>
        </label>
        <button type="button" onClick={() => void refresh()} disabled={loading || working} className="inline-flex h-11 items-center justify-center gap-2 rounded-xl border border-border px-4 text-sm font-semibold hover:bg-muted disabled:opacity-50"><RefreshCw className="h-4 w-4"/>Atualizar</button>
      </div>
    </section>

    {plan && <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_420px]">
      <section className="rounded-2xl border border-border bg-card p-5 shadow-soft">
        <div className="mb-4 flex items-center gap-3"><div className="rounded-xl bg-emerald-50 p-2 text-emerald-600"><Activity className="h-5 w-5"/></div><div><h2 className="font-bold">Exercícios</h2><p className="text-xs text-muted-foreground">Selecione um exercício para analisar as últimas execuções.</p></div></div>
        <div className="space-y-2">
          {plan.exercises.slice().sort((a,b) => a.orderIndex - b.orderIndex).map((exercise: WorkoutPlanExerciseResponse) => <button key={exercise.id} type="button" onClick={() => setExerciseId(exercise.id)} className={`w-full rounded-xl border p-3 text-left transition ${exercise.id === exerciseId ? 'border-emerald-500 bg-emerald-50/60' : 'border-border hover:bg-muted/50'}`}><div className="flex items-center justify-between gap-3"><div className="min-w-0"><p className="font-semibold text-sm">{exercise.orderIndex + 1}. {exercise.exercise.name}</p><p className="mt-1 text-xs text-muted-foreground">{exercise.sets ?? '—'} séries • {exercise.minReps != null && exercise.maxReps != null ? `${exercise.minReps}–${exercise.maxReps}` : exercise.reps ?? '—'} reps{exercise.targetLoadKg != null ? ` • ${formatNumber(exercise.targetLoadKg)} kg` : ''}{exercise.targetRpe != null ? ` • RPE ${formatNumber(exercise.targetRpe)}` : ''}</p></div>{suggestions.some(item => item.workoutPlanExerciseId === exercise.id) && <span className="rounded-full bg-emerald-100 px-2 py-1 text-[10px] font-bold text-emerald-700">Analisado</span>}</div></button>)}
        </div>
      </section>

      <section className="rounded-2xl border border-emerald-200 bg-card p-5 shadow-soft">
        <div className="flex items-start justify-between gap-3"><div><p className="text-xs font-bold uppercase tracking-wider text-emerald-600">Análise assistida</p><h2 className="mt-1 font-bold">{selectedExercise?.exercise.name ?? 'Selecione um exercício'}</h2></div><Sparkles className="h-5 w-5 text-emerald-600"/></div>
        {selectedExercise && <><div className="mt-4 rounded-xl bg-muted/40 p-3 text-xs"><p><strong>Prescrito:</strong> {selectedExercise.targetLoadKg != null ? `${formatNumber(selectedExercise.targetLoadKg)} kg` : 'carga não definida'} • {selectedExercise.minReps != null && selectedExercise.maxReps != null ? `${selectedExercise.minReps}–${selectedExercise.maxReps} reps` : selectedExercise.reps != null ? `${selectedExercise.reps} reps` : 'faixa não definida'}</p><p className="mt-1"><strong>Estratégia:</strong> {strategyLabel[selectedExercise.progressionStrategy] ?? selectedExercise.progressionStrategy}</p></div><button type="button" onClick={() => void analyze()} disabled={working} className="mt-4 inline-flex h-10 w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 text-sm font-semibold text-white disabled:opacity-50"><Sparkles className="h-4 w-4"/>{working ? 'Analisando...' : 'Analisar progressão'}</button></>}

        {performance && (
          <div className="mt-4 grid grid-cols-2 gap-2 md:grid-cols-4">
            <Metric label="Melhor carga" value={performance.bestLoadKg != null ? formatNumber(performance.bestLoadKg) + ' kg' : '—'} />
            <Metric label="Maior volume" value={performance.bestVolumeKg != null ? formatNumber(performance.bestVolumeKg) + ' kg' : '—'} />
            <Metric label="1RM estimado" value={performance.bestEstimatedOneRepMaxKg != null ? formatNumber(performance.bestEstimatedOneRepMaxKg) + ' kg' : '—'} />
            <Metric label="Tendência" value={performance.performanceTrend === 'UP' ? 'Em evolução' : performance.performanceTrend === 'DOWN' ? 'Em queda' : performance.performanceTrend === 'STABLE' ? 'Estável' : 'Dados insuficientes'} />
          </div>
        )}

        <div className="mt-4 rounded-xl border border-border bg-background p-4">
          <div className="flex items-center justify-between gap-3">
            <div>
              <p className="text-xs font-bold uppercase tracking-wider text-muted-foreground">Evolução</p>
              <p className="mt-1 text-xs text-muted-foreground">Carga média e volume das últimas 8 sessões.</p>
            </div>
            <div className="flex items-center gap-2">
              <button type="button" onClick={() => setWeeklyView(false)} className={`rounded-lg px-2 py-1 text-[10px] font-semibold ${!weeklyView ? 'bg-primary text-primary-foreground' : 'border border-border'}`}>Sessões</button>
              <button type="button" onClick={() => setWeeklyView(true)} className={`rounded-lg px-2 py-1 text-[10px] font-semibold ${weeklyView ? 'bg-primary text-primary-foreground' : 'border border-border'}`}>Semanas</button>
              {historyLoading && <span className="text-[10px] font-semibold text-muted-foreground">Carregando...</span>}
            </div>
          </div>
          {chartData.length >= 2 ? (
            <div className="mt-4 h-56 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <LineChart data={chartData} margin={{ top: 5, right: 8, bottom: 0, left: -18 }}>
                  <CartesianGrid strokeDasharray="3 3" />
                  <XAxis dataKey="session" fontSize={11} tickLine={false} axisLine={false} />
                  <YAxis fontSize={11} tickLine={false} axisLine={false} width={42} />
                  <Tooltip />
                  <Line type="monotone" dataKey="load" name="Carga média (kg)" stroke="#10b981" strokeWidth={2} dot={{ r: 3 }} connectNulls />
                  <Line type="monotone" dataKey="volume" name="Volume (kg)" stroke="#0f766e" strokeWidth={2} dot={{ r: 3 }} connectNulls />
                </LineChart>
              </ResponsiveContainer>
            </div>
          ) : (
            <p className="mt-4 rounded-lg bg-muted/40 p-4 text-xs text-muted-foreground">Ainda são necessárias pelo menos duas sessões detalhadas para exibir a tendência.</p>
          )}
        </div>

        <div className="mt-4 rounded-xl border border-border bg-background p-4">
          <div className="flex items-center justify-between gap-3">
            <div>
              <p className="text-xs font-bold uppercase tracking-wider text-muted-foreground">Comparação de ciclos</p>
              <p className="mt-1 text-xs text-muted-foreground">Mesmo exercício em outras fichas atribuídas ao aluno.</p>
            </div>
            {cycleLoading && <span className="text-[10px] font-semibold text-muted-foreground">Comparando...</span>}
          </div>
          {cycleComparisons.length > 0 ? (
            <div className="mt-3 space-y-2">
              {cycleComparisons.map(item => (
                <div key={item.assignmentId} className="rounded-lg bg-muted/40 p-3 text-xs">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold">{item.name}</span>
                    <span className="text-muted-foreground">{new Date(item.startDate).toLocaleDateString('pt-BR')}</span>
                  </div>
                  <div className="mt-2 grid grid-cols-3 gap-2">
                    <Metric label="Sessões" value={String(item.sessions)} />
                    <Metric label="Carga média" value={item.averageLoadKg == null ? '—' : formatNumber(item.averageLoadKg) + ' kg'} />
                    <Metric label="Volume" value={item.volumeKg == null ? '—' : formatNumber(item.volumeKg) + ' kg'} />
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="mt-3 rounded-lg bg-muted/40 p-3 text-xs text-muted-foreground">Nenhum ciclo anterior com este exercício e histórico detalhado foi encontrado.</p>
          )}
        </div>

        {assignmentId && selectedExercise && <ExercisePerformanceDetailPanel assignmentId={assignmentId} exerciseId={selectedExercise.exercise.exerciseId} />}

        {analysis && <div className="mt-4 rounded-xl border border-border bg-background p-4">
          <div className="flex items-center justify-between gap-3">
            <div>
              <p className="text-xs font-bold uppercase tracking-wider text-muted-foreground">Desempenho recente</p>
              <p className="mt-1 text-xs text-muted-foreground">{analysis.sessionsAnalyzed} sessões • {analysis.setsAnalyzed} séries analisadas</p>
            </div>
            <span className="inline-flex items-center gap-1 rounded-full bg-muted px-2 py-1 text-[10px] font-bold uppercase">
              {analysis.performanceTrend === 'UP' ? <ArrowUp className="h-3 w-3" /> : analysis.performanceTrend === 'DOWN' ? <ArrowDown className="h-3 w-3" /> : null}
              {analysis.performanceTrend}
            </span>
          </div>
          <div className="mt-3 grid grid-cols-2 gap-2">
            <Metric label="Carga média atual" value={analysis.latestAverageLoadKg != null ? `${formatNumber(analysis.latestAverageLoadKg)} kg` : '—'} />
            <Metric label="Reps médias atuais" value={formatNumber(analysis.latestAverageReps)} />
            <Metric label="Volume atual" value={analysis.latestVolumeKg != null ? `${formatNumber(analysis.latestVolumeKg)} kg` : '—'} />
            <Metric label="Variação de volume" value={analysis.volumeChangePercent != null ? `${analysis.volumeChangePercent > 0 ? '+' : ''}${formatNumber(analysis.volumeChangePercent)}%` : '—'} />
            <Metric label="RPE médio" value={formatNumber(analysis.latestAverageRpe)} />
            <Metric label="RIR médio" value={formatNumber(analysis.latestAverageRir)} />
          </div>
        </div>}

        {latestSuggestion && <div className="mt-4 rounded-xl border border-border p-4">
          <div className="flex items-center justify-between gap-2"><span className="rounded-full bg-muted px-2 py-1 text-[10px] font-bold uppercase">{statusLabel[latestSuggestion.status]}</span><span className="text-xs text-muted-foreground">{strategyLabel[latestSuggestion.strategy] ?? latestSuggestion.strategy}</span></div>
          <div className="mt-3 grid grid-cols-2 gap-2 text-xs"><div className="rounded-lg bg-muted/40 p-2"><span className="text-muted-foreground">Sugestão de carga</span><p className="mt-1 font-bold">{latestSuggestion.suggestedLoadKg != null ? `${formatNumber(latestSuggestion.suggestedLoadKg)} kg` : 'Manter'}</p></div><div className="rounded-lg bg-muted/40 p-2"><span className="text-muted-foreground">Sugestão de reps</span><p className="mt-1 font-bold">{latestSuggestion.suggestedReps ?? 'Manter'}</p></div></div>
          <div className="mt-3 rounded-lg border border-border p-3 text-xs"><p className="font-semibold">Ação</p><p className="mt-1">{latestSuggestion.action}</p><p className="mt-3 font-semibold">Motivo</p><p className="mt-1 text-muted-foreground">{latestSuggestion.reason}</p>{latestSuggestion.reviewNote && <><p className="mt-3 font-semibold">Observação da revisão</p><p className="mt-1 text-muted-foreground">{latestSuggestion.reviewNote}</p></>}</div>
          {latestSuggestion.status === 'PENDING' && <><textarea value={reviewNote} onChange={event => setReviewNote(event.target.value)} maxLength={1000} placeholder="Observação da revisão (opcional)" className="mt-3 min-h-20 w-full rounded-xl border border-border bg-background p-3 text-xs" /><div className="mt-3 grid grid-cols-2 gap-2"><button type="button" onClick={() => void review(true)} disabled={working} className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-emerald-600 px-3 text-xs font-semibold text-white disabled:opacity-50"><Check className="h-4 w-4"/>Aprovar</button><button type="button" onClick={() => void review(false)} disabled={working} className="inline-flex h-10 items-center justify-center gap-2 rounded-xl border border-border px-3 text-xs font-semibold hover:bg-muted disabled:opacity-50"><X className="h-4 w-4"/>Rejeitar</button></div></>}
          {latestSuggestion.status === 'APPROVED' && <button type="button" onClick={() => void apply()} disabled={working} className="mt-3 inline-flex h-10 w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-3 text-xs font-semibold text-white disabled:opacity-50"><Check className="h-4 w-4"/>Aplicar na prescrição</button>}
        </div>}
        {!latestSuggestion && selectedExercise && <div className="mt-4 rounded-xl border border-dashed border-border p-5 text-center text-xs text-muted-foreground">Nenhuma sugestão para este exercício. Execute a análise para gerar uma recomendação.</div>}
      </section>
    </div>}
  </div>
}


const Metric = ({ label, value }: { label: string; value: string }) => (
  <div className="rounded-lg bg-muted/40 p-2">
    <span className="text-[11px] text-muted-foreground">{label}</span>
    <p className="mt-1 text-sm font-bold text-foreground">{value}</p>
  </div>
)
