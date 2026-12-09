import { useEffect, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { AnimatePresence, motion } from 'framer-motion'
import { Sparkles, X } from 'lucide-react'
import { Input } from '../ui/input'
import { Button } from '../ui/button'
import {
  addExerciseToPlan,
  getActiveExercises,
  getMyExercises,
  type AddExerciseToPlanRequest,
  type ExerciseResponse,
  type ProgressionStrategy,
  type TrainingTechnique,
  type WorkoutPlanResponse,
  findExerciseMatches,
} from '../../services/workout.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'

type AddExerciseModalProps = {
  isOpen: boolean
  onClose: () => void
  plan: WorkoutPlanResponse
  onAdded: () => Promise<void>
  structureNodeId?: string
  defaultDayNumber?: number
  defaultOrderIndex?: number
}

type ExerciseForm = {
  exerciseId: string
  dayNumber: string
  orderIndex: string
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

const TECHNIQUES: TrainingTechnique[] = [
  'NONE',
  'DROP_SET',
  'REST_PAUSE',
  'CLUSTER',
  'SUPERSET',
  'TRI_SET',
  'GIANT_SET',
  'MYO_REPS',
  'AMRAP',
  'EMOM',
  'CIRCUIT',
  'TEMPO',
  'ISOMETRIC',
]

const PROGRESSIONS: ProgressionStrategy[] = [
  'NONE',
  'ADD_LOAD',
  'ADD_REPS',
  'DOUBLE_PROGRESSION',
  'PERCENT_LOAD',
  'RPE_AUTOREGULATION',
]

const INITIAL_FORM: ExerciseForm = {
  exerciseId: '',
  dayNumber: '1',
  orderIndex: '0',
  sets: '',
  reps: '',
  minReps: '',
  maxReps: '',
  durationSeconds: '',
  restSeconds: '',
  targetLoadKg: '',
  targetRpe: '',
  targetRir: '',
  progressionValue: '',
  progressionStrategy: 'NONE',
  tempo: '',
  technique: 'NONE',
  notes: '',
}

export const AddExerciseModal = ({
  isOpen,
  onClose,
  plan,
  onAdded,
  structureNodeId,
  defaultDayNumber,
  defaultOrderIndex,
}: AddExerciseModalProps) => {
  const { t } = useTranslation(['workouts', 'common'])
  const [exercises, setExercises] = useState<ExerciseResponse[]>([])
  const [exerciseSource, setExerciseSource] = useState<'ALL' | 'MINE'>('ALL')
  const [isLoadingExercises, setIsLoadingExercises] = useState(false)
  const [form, setForm] = useState<ExerciseForm>(INITIAL_FORM)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [errors, setErrors] = useState<Record<string, string>>({})
  const [exerciseSearch, setExerciseSearch] = useState('')
  const [matches, setMatches] = useState<Awaited<ReturnType<typeof findExerciseMatches>>>([])

  useEffect(() => {
    if (!isOpen) return

    let mounted = true
    const dayNumber = defaultDayNumber ?? (Number(form.dayNumber) || 1)
    const orderIndex = defaultOrderIndex ?? plan.exercises.filter((exercise) => exercise.dayNumber === dayNumber).length

    setForm((previous) => ({
      ...previous,
      dayNumber: String(dayNumber),
      orderIndex: String(orderIndex),
      exerciseId: '',
    }))
    setErrors({})
    setExerciseSearch('')
    setMatches([])
    setIsLoadingExercises(true)

    const loadExerciseOptions = async () => {
      const response = exerciseSource === 'MINE'
        ? await getMyExercises(0, 200)
        : await getActiveExercises(0, 200)

      if (!mounted) return
      setExercises(response.content)
      setForm((previous) => ({
        ...previous,
        exerciseId: response.content[0]?.id ?? '',
      }))
    }

    loadExerciseOptions()
      .catch((error) => {
        if (mounted) {
          toast.error(getApiErrorMessage(error, t('addExercise.loadExercisesFailed')))
        }
      })
      .finally(() => {
        if (mounted) setIsLoadingExercises(false)
      })

    return () => {
      mounted = false
    }
  }, [isOpen, plan.exercises, defaultDayNumber, defaultOrderIndex, exerciseSource, t])

  const updateField = <K extends keyof ExerciseForm>(field: K, value: ExerciseForm[K]) => {
    setForm((previous) => {
      const next = { ...previous, [field]: value }
      if (field === 'dayNumber' && !structureNodeId) {
        next.orderIndex = String(plan.exercises.filter((exercise) => exercise.dayNumber === Number(value)).length)
      }
      return next
    })
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    const nextErrors: Record<string, string> = {}
    const dayNumber = Number(form.dayNumber)
    const orderIndex = Number(form.orderIndex)

    if (!form.exerciseId) nextErrors.exerciseId = t('addExercise.validation.exerciseRequired')
    if (!Number.isInteger(dayNumber) || dayNumber < 1) nextErrors.dayNumber = t('addExercise.validation.day')
    if (!Number.isInteger(orderIndex) || orderIndex < 0) nextErrors.orderIndex = t('addExercise.validation.order')

    const numericFields = [
      'sets',
      'reps',
      'minReps',
      'maxReps',
      'durationSeconds',
      'restSeconds',
      'targetLoadKg',
      'targetRpe',
      'targetRir',
      'progressionValue',
    ] as const

    for (const field of numericFields) {
      if (form[field].trim() && !Number.isFinite(Number(form[field]))) {
        nextErrors[field] = t('addExercise.validation.number')
      }
    }

    if (form.minReps && form.maxReps && Number(form.minReps) > Number(form.maxReps)) {
      nextErrors.maxReps = 'A repetição máxima deve ser maior ou igual à mínima.'
    }

    if (form.targetRpe && (Number(form.targetRpe) < 0 || Number(form.targetRpe) > 10)) {
      nextErrors.targetRpe = t('addExercise.validation.rpe')
    }

    if (form.targetRir && Number(form.targetRir) < 0) {
      nextErrors.targetRir = t('addExercise.validation.rir')
    }

    if (form.targetLoadKg && Number(form.targetLoadKg) < 0) {
      nextErrors.targetLoadKg = t('addExercise.validation.load')
    }

    if (form.progressionValue && Number(form.progressionValue) < 0) {
      nextErrors.progressionValue = t('addExercise.validation.number')
    }

    if (Object.keys(nextErrors).length > 0) {
      setErrors(nextErrors)
      return
    }

    setErrors({})
    setIsSubmitting(true)

    try {
      const payload: AddExerciseToPlanRequest = {
        exerciseId: form.exerciseId,
        structureNodeId,
        dayNumber,
        orderIndex,
        sets: form.sets ? Number(form.sets) : undefined,
        reps: form.reps ? Number(form.reps) : undefined,
        minReps: form.minReps ? Number(form.minReps) : undefined,
        maxReps: form.maxReps ? Number(form.maxReps) : undefined,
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
      }

      await addExerciseToPlan(plan.id, payload)
      toast.success(t('addExercise.toastSuccess'))
      await onAdded()
    } catch (error) {
      toast.error(getApiErrorMessage(error, t('addExercise.toastError')))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <AnimatePresence>
      {isOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-background/70 px-4 py-6 backdrop-blur-sm">
          <motion.div
            initial={{ opacity: 0, y: 20, scale: 0.96 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 10, scale: 0.98 }}
            className="max-h-[calc(100vh-3rem)] w-full max-w-3xl overflow-y-auto rounded-2xl border border-border bg-card p-6 shadow-soft-lg"
          >
            <div className="mb-5 flex items-center justify-between">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">{t('addExercise.badge')}</p>
                <h2 className="mt-1 text-xl font-bold text-foreground">{t('addExercise.title')}</h2>
                <p className="mt-1 text-sm text-muted-foreground">
                  {plan.name}
                  {structureNodeId ? ' • Sessão selecionada' : ''}
                </p>
              </div>
              <button
                type="button"
                onClick={onClose}
                disabled={isSubmitting}
                className="flex h-8 w-8 items-center justify-center rounded-full border border-border bg-background text-muted-foreground hover:bg-emerald-50 hover:text-emerald-600"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="rounded-xl border border-border bg-muted/30 p-3">
                <div className="flex gap-2">
                  <Input value={exerciseSearch} onChange={(event) => setExerciseSearch(event.target.value)} placeholder="Buscar por nome..." />
                  <Button type="button" variant="outline" disabled={!exerciseSearch.trim()} onClick={() => void findExerciseMatches(exerciseSearch.trim()).then(setMatches).catch(error => toast.error(getApiErrorMessage(error)))}>
                    <Sparkles className="h-4 w-4" /> <span className="hidden sm:inline">Encontrar similares</span>
                  </Button>
                </div>
                {matches.length > 0 && (
                  <div className="mt-2 space-y-1">
                    {matches.slice(0, 5).map((match) => (
                      <button type="button" key={match.exercise.id} onClick={() => { updateField('exerciseId', match.exercise.id); setMatches([]) }} className="flex w-full items-center justify-between rounded-lg px-2 py-2 text-left text-xs hover:bg-background">
                        <span className="min-w-0 truncate font-medium">{match.exercise.name}</span>
                        <span className="ml-2 shrink-0 text-muted-foreground">{match.score}%</span>
                      </button>
                    ))}
                  </div>
                )}
              </div>

              <div className="grid gap-3 md:grid-cols-[180px_minmax(0,1fr)]">
                <label className="space-y-1.5">
                  <span className="text-xs text-foreground">Biblioteca</span>
                  <select
                    value={exerciseSource}
                    onChange={(event) => setExerciseSource(event.target.value as 'ALL' | 'MINE')}
                    disabled={isLoadingExercises || isSubmitting}
                    className="flex h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                  >
                    <option value="ALL">Biblioteca geral</option>
                    <option value="MINE">Meus exercícios</option>
                  </select>
                </label>
                <label className="block space-y-1.5">
                  <span className="text-xs text-foreground">{t('addExercise.exercise')} *</span>
                <select
                  value={form.exerciseId}
                  onChange={(event) => updateField('exerciseId', event.target.value)}
                  disabled={isLoadingExercises}
                  className="flex h-10 w-full rounded-xl border border-border bg-background px-3 text-sm"
                  required
                >
                  {isLoadingExercises ? (
                    <option>{t('common:messages.loading')}</option>
                  ) : exercises.length === 0 ? (
                    <option>{t('addExercise.noExercises')}</option>
                  ) : (
                    exercises.map((exercise) => (
                      <option key={exercise.id} value={exercise.id}>
                        {exercise.name} — {t(`common:enums.exerciseCategory.${exercise.category}`)}
                      </option>
                    ))
                  )}
                </select>
                {errors.exerciseId && <p className="text-xs text-destructive">{errors.exerciseId}</p>}
                </label>
              </div>

              {!structureNodeId && (
                <div className="grid grid-cols-2 gap-3">
                  <label className="space-y-1.5">
                    <span className="text-xs">{t('addExercise.dayNumber')} *</span>
                    <Input type="number" min={1} value={form.dayNumber} onChange={(event) => updateField('dayNumber', event.target.value)} required />
                  </label>
                  <label className="space-y-1.5">
                    <span className="text-xs">{t('addExercise.orderIndex')} *</span>
                    <Input type="number" min={0} value={form.orderIndex} onChange={(event) => updateField('orderIndex', event.target.value)} required />
                  </label>
                </div>
              )}

              <div className="rounded-2xl border border-border bg-muted/40 p-4">
                <p className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">{t('addExercise.prescriptionSection')}</p>
                <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.sets')}</span><Input type="number" min={1} value={form.sets} onChange={(event) => updateField('sets', event.target.value)} /></label>
                  <label className="space-y-1.5"><span className="text-xs">Reps</span><Input type="number" min={1} value={form.reps} onChange={(event) => updateField('reps', event.target.value)} /></label>
                  <label className="space-y-1.5"><span className="text-xs">Reps mín.</span><Input type="number" min={1} value={form.minReps} onChange={(event) => updateField('minReps', event.target.value)} /></label>
                  <label className="space-y-1.5"><span className="text-xs">Reps máx.</span><Input type="number" min={1} value={form.maxReps} onChange={(event) => updateField('maxReps', event.target.value)} />{errors.maxReps && <p className="text-xs text-destructive">{errors.maxReps}</p>}</label>
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.loadKg')}</span><Input type="number" min={0} step="0.01" value={form.targetLoadKg} onChange={(event) => updateField('targetLoadKg', event.target.value)} />{errors.targetLoadKg && <p className="text-xs text-destructive">{errors.targetLoadKg}</p>}</label>
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.rpe')}</span><Input type="number" min={0} max={10} step="0.5" value={form.targetRpe} onChange={(event) => updateField('targetRpe', event.target.value)} />{errors.targetRpe && <p className="text-xs text-destructive">{errors.targetRpe}</p>}</label>
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.rir')}</span><Input type="number" min={0} value={form.targetRir} onChange={(event) => updateField('targetRir', event.target.value)} />{errors.targetRir && <p className="text-xs text-destructive">{errors.targetRir}</p>}</label>
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.rest')}</span><Input type="number" min={0} value={form.restSeconds} onChange={(event) => updateField('restSeconds', event.target.value)} /></label>
                </div>

                <div className="mt-3 grid grid-cols-2 gap-3 md:grid-cols-3">
                  <label className="space-y-1.5">
                    <span className="text-xs">Progressão</span>
                    <select value={form.progressionStrategy} onChange={(event) => updateField('progressionStrategy', event.target.value as ProgressionStrategy)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">
                      {PROGRESSIONS.map((strategy) => <option key={strategy} value={strategy}>{strategy.replaceAll('_', ' ')}</option>)}
                    </select>
                  </label>
                  <label className="space-y-1.5">
                    <span className="text-xs">Valor</span>
                    <Input type="number" min={0} step="0.01" value={form.progressionValue} onChange={(event) => updateField('progressionValue', event.target.value)} />
                    {errors.progressionValue && <p className="text-xs text-destructive">{errors.progressionValue}</p>}
                  </label>
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.duration')}</span><Input type="number" min={0} value={form.durationSeconds} onChange={(event) => updateField('durationSeconds', event.target.value)} /></label>
                </div>

                <div className="mt-3 grid grid-cols-2 gap-3">
                  <label className="space-y-1.5"><span className="text-xs">{t('addExercise.tempo')}</span><Input maxLength={20} value={form.tempo} onChange={(event) => updateField('tempo', event.target.value)} /></label>
                  <label className="space-y-1.5">
                    <span className="text-xs">{t('addExercise.technique')}</span>
                    <select value={form.technique} onChange={(event) => updateField('technique', event.target.value as TrainingTechnique)} className="h-10 w-full rounded-xl border border-border bg-background px-3 text-sm">
                      {TECHNIQUES.map((technique) => <option key={technique} value={technique}>{t(`addExercise.techniques.${technique}`)}</option>)}
                    </select>
                  </label>
                </div>
              </div>

              <label className="block space-y-1.5">
                <span className="text-xs">{t('addExercise.notes')}</span>
                <textarea className="min-h-[70px] w-full rounded-xl border border-border bg-background px-3 py-2 text-sm" value={form.notes} onChange={(event) => updateField('notes', event.target.value)} />
              </label>

              <div className="flex justify-end gap-2">
                <Button type="button" variant="ghost" size="sm" onClick={onClose} disabled={isSubmitting}>{t('common:buttons.cancel')}</Button>
                <Button type="submit" size="sm" className="rounded-xl bg-gradient-to-r from-emerald-500 to-emerald-600 text-white" disabled={isSubmitting || !form.exerciseId}>
                  {isSubmitting ? t('addExercise.adding') : t('addExercise.addButton')}
                </Button>
              </div>
            </form>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  )
}
