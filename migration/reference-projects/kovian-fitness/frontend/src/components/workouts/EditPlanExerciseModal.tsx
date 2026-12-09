import { useEffect, useState, type FormEvent } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { X } from 'lucide-react'
import { Input } from '../ui/input'
import { Button } from '../ui/button'
import { updatePlanExercise, type ProgressionStrategy, type TrainingTechnique, type WorkoutPlanExerciseResponse } from '../../services/workout.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

type Props = {
  isOpen: boolean
  onClose: () => void
  planId: string
  exercise: WorkoutPlanExerciseResponse
  onSaved: () => Promise<void>
}

type FormState = {
  sets: string
  reps: string
  minReps: string
  maxReps: string
  durationSeconds: string
  restSeconds: string
  targetLoadKg: string
  targetRpe: string
  targetRir: string
  progressionValue: string
  progressionStrategy: ProgressionStrategy
  tempo: string
  technique: TrainingTechnique
  notes: string
}

const TECHNIQUES: TrainingTechnique[] = ['NONE','DROP_SET','REST_PAUSE','CLUSTER','SUPERSET','TRI_SET','GIANT_SET','MYO_REPS','AMRAP','EMOM','CIRCUIT','TEMPO','ISOMETRIC']
const PROGRESSIONS: ProgressionStrategy[] = ['NONE','ADD_LOAD','ADD_REPS','DOUBLE_PROGRESSION','PERCENT_LOAD','RPE_AUTOREGULATION']

const value = (v: number | null | undefined) => v == null ? '' : String(v)

export const EditPlanExerciseModal = ({ isOpen, onClose, planId, exercise, onSaved }: Props) => {
  const [form, setForm] = useState<FormState>({
    sets: value(exercise.sets), reps: value(exercise.reps), minReps: value(exercise.minReps), maxReps: value(exercise.maxReps),
    durationSeconds: value(exercise.durationSeconds), restSeconds: value(exercise.restSeconds), targetLoadKg: value(exercise.targetLoadKg),
    targetRpe: value(exercise.targetRpe), targetRir: value(exercise.targetRir), progressionValue: value(exercise.progressionValue),
    progressionStrategy: exercise.progressionStrategy ?? 'NONE', tempo: exercise.tempo ?? '', technique: exercise.technique ?? 'NONE', notes: exercise.notes ?? '',
  })
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!isOpen) return
    setForm({
      sets: value(exercise.sets), reps: value(exercise.reps), minReps: value(exercise.minReps), maxReps: value(exercise.maxReps),
      durationSeconds: value(exercise.durationSeconds), restSeconds: value(exercise.restSeconds), targetLoadKg: value(exercise.targetLoadKg),
      targetRpe: value(exercise.targetRpe), targetRir: value(exercise.targetRir), progressionValue: value(exercise.progressionValue),
      progressionStrategy: exercise.progressionStrategy ?? 'NONE', tempo: exercise.tempo ?? '', technique: exercise.technique ?? 'NONE', notes: exercise.notes ?? '',
    })
    setError('')
  }, [isOpen, exercise])

  const setField = <K extends keyof FormState>(field: K, next: FormState[K]) => setForm(current => ({ ...current, [field]: next }))

  const submit = async (event: FormEvent) => {
    event.preventDefault()
    const min = form.minReps ? Number(form.minReps) : undefined
    const max = form.maxReps ? Number(form.maxReps) : undefined
    if (min !== undefined && max !== undefined && min > max) {
      setError('A repetição mínima não pode ser maior que a máxima.')
      return
    }
    if (form.targetRpe && (Number(form.targetRpe) < 0 || Number(form.targetRpe) > 10)) {
      setError('O RPE deve estar entre 0 e 10.')
      return
    }
    setError('')
    setSaving(true)
    try {
      await updatePlanExercise(planId, exercise.id, {
        sets: form.sets ? Number(form.sets) : undefined,
        reps: form.reps ? Number(form.reps) : undefined,
        minReps: min,
        maxReps: max,
        durationSeconds: form.durationSeconds ? Number(form.durationSeconds) : undefined,
        restSeconds: form.restSeconds ? Number(form.restSeconds) : undefined,
        targetLoadKg: form.targetLoadKg ? Number(form.targetLoadKg) : undefined,
        targetRpe: form.targetRpe ? Number(form.targetRpe) : undefined,
        targetRir: form.targetRir ? Number(form.targetRir) : undefined,
        progressionValue: form.progressionValue ? Number(form.progressionValue) : undefined,
        progressionStrategy: form.progressionStrategy,
        tempo: form.tempo.trim() || undefined,
        technique: form.technique,
        notes: form.notes.trim() || undefined,
      })
      toast.success('Prescrição atualizada.')
      await onSaved()
      onClose()
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Não foi possível atualizar a prescrição.'))
    } finally {
      setSaving(false)
    }
  }

  return <AnimatePresence>{isOpen && <div className="fixed inset-0 z-50 flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm">
    <motion.div initial={{ opacity: 0, y: 20, scale: .96 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: 10, scale: .98 }} className="max-h-[calc(100vh-3rem)] w-full max-w-3xl overflow-y-auto rounded-2xl border border-border bg-card p-6 shadow-soft-lg">
      <div className="mb-5 flex items-center justify-between">
        <div><p className="text-xs font-semibold uppercase tracking-wider text-emerald-600">Prescrição 2.0</p><h2 className="mt-1 text-xl font-bold">Editar exercício</h2><p className="mt-1 text-sm text-muted-foreground">{exercise.exercise.name}</p></div>
        <button type="button" onClick={onClose} disabled={saving} className="flex h-8 w-8 items-center justify-center rounded-full border border-border bg-background text-muted-foreground hover:bg-emerald-50 hover:text-emerald-600"><X className="h-4 w-4" /></button>
      </div>
      <form onSubmit={submit} className="space-y-4">
        <div className="rounded-2xl border border-border bg-muted/40 p-4">
          <p className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">Prescrição</p>
          <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
            <label className="space-y-1.5"><span className="text-xs">Séries</span><Input type="number" min={1} value={form.sets} onChange={e => setField('sets', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Reps</span><Input type="number" min={1} value={form.reps} onChange={e => setField('reps', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Reps mín.</span><Input type="number" min={1} value={form.minReps} onChange={e => setField('minReps', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Reps máx.</span><Input type="number" min={1} value={form.maxReps} onChange={e => setField('maxReps', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Carga (kg)</span><Input type="number" min={0} step="0.01" value={form.targetLoadKg} onChange={e => setField('targetLoadKg', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">RPE</span><Input type="number" min={0} max={10} step="0.5" value={form.targetRpe} onChange={e => setField('targetRpe', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">RIR</span><Input type="number" min={0} value={form.targetRir} onChange={e => setField('targetRir', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Descanso (s)</span><Input type="number" min={0} value={form.restSeconds} onChange={e => setField('restSeconds', e.target.value)} /></label>
          </div>
          <div className="mt-3 grid grid-cols-2 gap-3 md:grid-cols-3">
            <label className="space-y-1.5"><span className="text-xs">Duração (s)</span><Input type="number" min={0} value={form.durationSeconds} onChange={e => setField('durationSeconds', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Tempo</span><Input maxLength={20} value={form.tempo} onChange={e => setField('tempo', e.target.value)} /></label>
            <label className="space-y-1.5"><span className="text-xs">Técnica</span><select value={form.technique} onChange={e => setField('technique', e.target.value as TrainingTechnique)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{TECHNIQUES.map(item => <option key={item} value={item}>{item.replaceAll('_', ' ')}</option>)}</select></label>
          </div>
        </div>
        <div className="rounded-2xl border border-border bg-muted/40 p-4">
          <p className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">Progressão</p>
          <div className="grid grid-cols-2 gap-3">
            <label className="space-y-1.5"><span className="text-xs">Estratégia</span><select value={form.progressionStrategy} onChange={e => setField('progressionStrategy', e.target.value as ProgressionStrategy)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">{PROGRESSIONS.map(item => <option key={item} value={item}>{item.replaceAll('_', ' ')}</option>)}</select></label>
            <label className="space-y-1.5"><span className="text-xs">Valor</span><Input type="number" min={0} step="0.01" value={form.progressionValue} onChange={e => setField('progressionValue', e.target.value)} /></label>
          </div>
        </div>
        <label className="block space-y-1.5"><span className="text-xs">Observações</span><textarea className="min-h-[80px] w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" value={form.notes} onChange={e => setField('notes', e.target.value)} /></label>
        {error && <p className="rounded-xl bg-destructive/10 px-3 py-2 text-xs text-destructive">{error}</p>}
        <div className="flex justify-end gap-2"><Button type="button" variant="ghost" size="sm" onClick={onClose} disabled={saving}>Cancelar</Button><Button type="submit" size="sm" className="rounded-xl bg-gradient-to-r from-emerald-500 to-emerald-600 text-white" disabled={saving}>{saving ? 'Salvando...' : 'Salvar prescrição'}</Button></div>
      </form>
    </motion.div>
  </div>}</AnimatePresence>
}
