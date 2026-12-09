import { useEffect, useMemo, useState } from 'react'
import { Plus, RefreshCw, Save, Trash2 } from 'lucide-react'
import { getMyPlans, getWorkoutPlanById, type WorkoutPlanExerciseResponse, type WorkoutPlanResponse } from '../services/workout.service'
import { deleteWorkoutProgressionRule, getWorkoutProgressionRules, upsertWorkoutProgressionRule, type WorkoutProgressionRule } from '../services/workout-progression.service'
import type { ProgressionStrategy } from '../types/workout.types'
import toast from '../utils/toast'
import { getApiErrorMessage } from '../utils/errorHandler'

const strategies: Array<{ value: ProgressionStrategy; label: string }> = [
  { value: 'NONE', label: 'Sem estratégia' },
  { value: 'ADD_LOAD', label: 'Aumentar carga' },
  { value: 'ADD_REPS', label: 'Aumentar repetições' },
  { value: 'DOUBLE_PROGRESSION', label: 'Dupla progressão' },
  { value: 'PERCENT_LOAD', label: 'Percentual de carga' },
  { value: 'RPE_AUTOREGULATION', label: 'Autoregulação por RPE' },
]

const emptyRule = (weekNumber: number): WorkoutProgressionRule => ({ id: '', workoutPlanExerciseId: '', weekNumber, targetLoadKg: null, minReps: null, maxReps: null, targetRpe: null, targetRir: null, progressionValue: null, progressionStrategy: 'NONE', notes: null })

export default function ProgressionPlanner() {
  const [plans, setPlans] = useState<WorkoutPlanResponse[]>([])
  const [planId, setPlanId] = useState('')
  const [plan, setPlan] = useState<WorkoutPlanResponse | null>(null)
  const [exerciseId, setExerciseId] = useState('')
  const [rules, setRules] = useState<WorkoutProgressionRule[]>([])
  const [loading, setLoading] = useState(true)
  const [working, setWorking] = useState(false)

  const exercise = useMemo<WorkoutPlanExerciseResponse | null>(() => plan?.exercises.find(item => item.id === exerciseId) ?? null, [plan, exerciseId])
  const durationWeeks = Math.max(1, plan?.durationWeeks ?? 1)
  const ruleByWeek = useMemo(() => new Map(rules.map(rule => [rule.weekNumber, rule])), [rules])

  const loadPlans = async () => {
    setLoading(true)
    try {
      const response = await getMyPlans(0, 100)
      setPlans(response.content)
      setPlanId(current => current || response.content[0]?.id || '')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível carregar os programas.')) }
    finally { setLoading(false) }
  }

  const loadPlan = async (id: string) => {
    if (!id) return
    setLoading(true)
    try {
      const loaded = await getWorkoutPlanById(id)
      setPlan(loaded)
      setExerciseId(current => loaded.exercises.some(item => item.id === current) ? current : loaded.exercises[0]?.id || '')
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível carregar o programa.')) }
    finally { setLoading(false) }
  }

  const loadRules = async (id: string) => {
    if (!id) { setRules([]); return }
    try { setRules(await getWorkoutProgressionRules(id)) }
    catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível carregar a progressão planejada.')) }
  }

  useEffect(() => { void loadPlans() }, [])
  useEffect(() => { void loadPlan(planId) }, [planId])
  useEffect(() => { void loadRules(exerciseId) }, [exerciseId])

  const saveRule = async (weekNumber: number) => {
    if (!exercise) return
    const current = ruleByWeek.get(weekNumber) ?? emptyRule(weekNumber)
    if (current.minReps != null && current.maxReps != null && current.minReps > current.maxReps) return toast.error('A repetição mínima não pode ser maior que a máxima.')
    setWorking(true)
    try {
      const saved = await upsertWorkoutProgressionRule(exercise.id, { weekNumber, targetLoadKg: current.targetLoadKg ?? undefined, minReps: current.minReps ?? undefined, maxReps: current.maxReps ?? undefined, targetRpe: current.targetRpe ?? undefined, targetRir: current.targetRir ?? undefined, progressionValue: current.progressionValue ?? undefined, progressionStrategy: current.progressionStrategy, notes: current.notes ?? undefined })
      setRules(currentRules => [...currentRules.filter(item => item.weekNumber !== weekNumber), saved].sort((a, b) => a.weekNumber - b.weekNumber))
      toast.success(`Semana ${weekNumber} salva.`)
    } catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível salvar a semana.')) }
    finally { setWorking(false) }
  }

  const updateRule = (weekNumber: number, patch: Partial<WorkoutProgressionRule>) => {
    setRules(current => {
      const existing = current.find(item => item.weekNumber === weekNumber) ?? emptyRule(weekNumber)
      const next = { ...existing, ...patch, weekNumber, workoutPlanExerciseId: exerciseId }
      return [...current.filter(item => item.weekNumber !== weekNumber), next].sort((a, b) => a.weekNumber - b.weekNumber)
    })
  }

  const removeRule = async (weekNumber: number) => {
    if (!exerciseId || !ruleByWeek.has(weekNumber)) return
    setWorking(true)
    try { await deleteWorkoutProgressionRule(exerciseId, weekNumber); setRules(current => current.filter(item => item.weekNumber !== weekNumber)); toast.success(`Progressão da semana ${weekNumber} removida.`) }
    catch (error) { toast.error(getApiErrorMessage(error, 'Não foi possível remover a progressão.')) }
    finally { setWorking(false) }
  }

  return <div className="space-y-6">
    <header className="rounded-3xl bg-gradient-to-br from-emerald-600 to-emerald-700 p-6 text-white shadow-lg md:p-8"><p className="text-xs font-bold uppercase tracking-[0.18em] text-emerald-100">KOVIAN Fitness • Prescrição 2.0</p><h1 className="mt-2 text-2xl font-bold md:text-3xl">Progressão planejada</h1><p className="mt-2 max-w-3xl text-sm text-emerald-50">Defina como a prescrição evolui semana a semana sem alterar o histórico de execução.</p></header>
    <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="grid gap-3 md:grid-cols-2"><label className="text-sm font-medium">Programa<select value={planId} onChange={event => setPlanId(event.target.value)} disabled={loading} className="mt-1 h-11 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="">Selecione um programa</option>{plans.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label><label className="text-sm font-medium">Exercício<select value={exerciseId} onChange={event => setExerciseId(event.target.value)} disabled={!plan || loading} className="mt-1 h-11 w-full rounded-xl border border-border bg-background px-3 text-sm"><option value="">Selecione um exercício</option>{plan?.exercises.map(item => <option key={item.id} value={item.id}>{item.exercise.name}</option>)}</select></label></div><button type="button" onClick={() => void Promise.all([loadPlans(), loadPlan(planId), loadRules(exerciseId)])} disabled={loading || working} className="mt-3 inline-flex h-10 items-center gap-2 rounded-xl border border-border px-3 text-sm font-semibold hover:bg-muted disabled:opacity-50"><RefreshCw className="h-4 w-4"/>Atualizar</button></section>
    {exercise && <section className="rounded-2xl border border-border bg-card p-5 shadow-soft"><div className="flex flex-col gap-1 md:flex-row md:items-end md:justify-between"><div><p className="text-xs font-bold uppercase tracking-wider text-emerald-600">Prescrição base</p><h2 className="text-lg font-bold">{exercise.exercise.name}</h2><p className="text-xs text-muted-foreground">{exercise.targetLoadKg ?? '—'} kg • {exercise.minReps != null && exercise.maxReps != null ? `${exercise.minReps}–${exercise.maxReps}` : exercise.reps ?? '—'} reps</p></div><span className="text-xs text-muted-foreground">{durationWeeks} semanas</span></div><div className="mt-5 space-y-3">{Array.from({ length: durationWeeks }, (_, index) => index + 1).map(week => { const rule = ruleByWeek.get(week) ?? emptyRule(week); return <div key={week} className="rounded-2xl border border-border p-4"><div className="mb-3 flex items-center justify-between gap-3"><div className="flex items-center gap-2"><span className="flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-50 text-xs font-bold text-emerald-700">{week}</span><div><p className="font-semibold">Semana {week}</p><p className="text-[11px] text-muted-foreground">Override opcional da prescrição base</p></div></div><div className="flex gap-1">{rule.id && <button type="button" onClick={() => void removeRule(week)} disabled={working} className="rounded-lg p-2 text-muted-foreground hover:bg-destructive/10 hover:text-destructive disabled:opacity-50" title="Remover"><Trash2 className="h-4 w-4"/></button>}<button type="button" onClick={() => void saveRule(week)} disabled={working} className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-2 text-xs font-semibold text-white disabled:opacity-50"><Save className="h-3.5 w-3.5"/>Salvar</button></div></div><div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4"><label className="text-xs font-medium">Carga (kg)<input type="number" min="0" step="0.5" value={rule.targetLoadKg ?? ''} onChange={event => updateRule(week, { targetLoadKg: event.target.value === '' ? null : Number(event.target.value) })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label><label className="text-xs font-medium">Reps mín.<input type="number" min="1" value={rule.minReps ?? ''} onChange={event => updateRule(week, { minReps: event.target.value === '' ? null : Number(event.target.value) })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label><label className="text-xs font-medium">Reps máx.<input type="number" min="1" value={rule.maxReps ?? ''} onChange={event => updateRule(week, { maxReps: event.target.value === '' ? null : Number(event.target.value) })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label><label className="text-xs font-medium">Estratégia<select value={rule.progressionStrategy} onChange={event => updateRule(week, { progressionStrategy: event.target.value as ProgressionStrategy })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2">{strategies.map(item => <option key={item.value} value={item.value}>{item.label}</option>)}</select></label><label className="text-xs font-medium">RPE<input type="number" min="0" max="10" step="0.5" value={rule.targetRpe ?? ''} onChange={event => updateRule(week, { targetRpe: event.target.value === '' ? null : Number(event.target.value) })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label><label className="text-xs font-medium">RIR<input type="number" min="0" value={rule.targetRir ?? ''} onChange={event => updateRule(week, { targetRir: event.target.value === '' ? null : Number(event.target.value) })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label><label className="text-xs font-medium">Valor progressão<input type="number" min="0" step="0.5" value={rule.progressionValue ?? ''} onChange={event => updateRule(week, { progressionValue: event.target.value === '' ? null : Number(event.target.value) })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label><label className="text-xs font-medium sm:col-span-2 lg:col-span-1">Observações<input maxLength={2000} value={rule.notes ?? ''} onChange={event => updateRule(week, { notes: event.target.value || null })} className="mt-1 h-9 w-full rounded-lg border border-border bg-background px-2"/></label></div></div>})}</div></section>}
    {!loading && !exercise && <div className="rounded-2xl border border-dashed border-border p-10 text-center text-sm text-muted-foreground"><Plus className="mx-auto mb-2 h-5 w-5"/>Crie um programa e adicione exercícios para configurar a progressão.</div>}
  </div>
}
