import { useEffect, useMemo, useRef, useState, type FormEvent } from 'react'
import { useTranslation } from 'react-i18next'
import { AnimatePresence, motion } from 'framer-motion'
import { History, Plus, Trash2, X } from 'lucide-react'
import { Button } from '../ui/button'
import { Input } from '../ui/input'
import type {
  ClientWorkoutPlanResponse,
  CreateWorkoutLogSetRequest,
  LogWorkoutRequest,
  WorkoutLogSetResponse,
  WorkoutPerformanceHistoryResponse,
  WorkoutPlanExerciseResponse,
} from '../../services/workout.service'
import {
  getWorkoutPerformanceHistory,
  logWorkout,
} from '../../services/workout.service'
import { getApiErrorMessage } from '../../utils/errorHandler'
import toast from '../../utils/toast'
import { formatDate } from '../../lib/utils'

type LogWorkoutModalProps = {
  isOpen: boolean
  onClose: () => void
  assignment: ClientWorkoutPlanResponse
  exercises: WorkoutPlanExerciseResponse[]
  onLogged?: () => void | Promise<void>
}

type SetDraft = {
  setNumber: number
  reps: string
  weight: string
  duration: string
  rpe: string
  rir: string
  notes: string
}

type LogForm = {
  exerciseId: string
  difficulty: string
  notes: string
}

export const LogWorkoutModal = ({
  isOpen,
  onClose,
  assignment,
  exercises,
  onLogged,
}: LogWorkoutModalProps) => {
  const { t } = useTranslation(['workouts', 'common'])
  const [form, setForm] = useState<LogForm>(() => createInitialForm(exercises))
  const [sets, setSets] = useState<SetDraft[]>(() => createInitialSets(exercises[0]))
  const [history, setHistory] = useState<WorkoutPerformanceHistoryResponse[]>([])
  const [isHistoryLoading, setIsHistoryLoading] = useState(false)
  const [selectedDayNumber, setSelectedDayNumber] = useState<number>(() => exercises[0]?.dayNumber ?? 1)
  const [error, setError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)
  const prevIsOpen = useRef(isOpen)

  const dayOptions = useMemo(
    () => Array.from(new Set(exercises.map((exercise) => exercise.dayNumber))).sort((a, b) => a - b),
    [exercises],
  )
  const visibleExercises = useMemo(
    () => exercises.filter((exercise) => exercise.dayNumber === selectedDayNumber),
    [exercises, selectedDayNumber],
  )
  const selectedExercise = useMemo(
    () =>
      visibleExercises.find((exercise) => exercise.exercise.exerciseId === form.exerciseId) ??
      visibleExercises[0],
    [visibleExercises, form.exerciseId],
  )

  useEffect(() => {
    if (isOpen && !prevIsOpen.current) {
      const nextDayNumber = exercises[0]?.dayNumber ?? 1
      const nextExercises = exercises.filter((exercise) => exercise.dayNumber === nextDayNumber)
      setSelectedDayNumber(nextDayNumber)
      setForm(createInitialForm(nextExercises))
      setSets(createInitialSets(nextExercises[0]))
      setHistory([])
      setError(null)
    }
    prevIsOpen.current = isOpen
  }, [isOpen, exercises])

  useEffect(() => {
    if (!isOpen || !selectedExercise) return

    setSets(createInitialSets(selectedExercise))
    setError(null)
    setHistory([])
    let cancelled = false

    const loadHistory = async () => {
      setIsHistoryLoading(true)
      try {
        const result = await getWorkoutPerformanceHistory(
          assignment.id,
          selectedExercise.exercise.exerciseId,
          5,
        )
        if (!cancelled) setHistory(result)
      } catch {
        if (!cancelled) setHistory([])
      } finally {
        if (!cancelled) setIsHistoryLoading(false)
      }
    }

    void loadHistory()
    return () => {
      cancelled = true
    }
  }, [assignment.id, isOpen, selectedExercise])

  const updateSet = (index: number, field: keyof Omit<SetDraft, 'setNumber'>, value: string) => {
    setSets((current) =>
      current.map((set, setIndex) =>
        setIndex === index ? { ...set, [field]: value } : set,
      ),
    )
    setError(null)
  }

  const addSet = () => {
    setSets((current) => [...current, createEmptySet(current.length + 1)])
  }

  const removeSet = (index: number) => {
    setSets((current) =>
      current
        .filter((_, setIndex) => setIndex !== index)
        .map((set, setIndex) => ({ ...set, setNumber: setIndex + 1 })),
    )
  }

  const handleDayChange = (dayNumber: number) => {
    setSelectedDayNumber(dayNumber)
    const firstExercise = exercises.find((exercise) => exercise.dayNumber === dayNumber)
    setForm((prev) => ({ ...prev, exerciseId: firstExercise?.exercise.exerciseId ?? '' }))
  }

  const handleExerciseChange = (exerciseId: string) => {
    setForm((prev) => ({ ...prev, exerciseId }))
    const exercise = exercises.find((item) => item.exercise.exerciseId === exerciseId)
    setSets(createInitialSets(exercise))
    setHistory([])
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const validationError = validateExecution(sets, form.difficulty, t)
    setError(validationError)

    if (validationError) {
      toast.error(validationError)
      return
    }

    const detailedSets: CreateWorkoutLogSetRequest[] = sets.map((set) => ({
      setNumber: set.setNumber,
      repsCompleted: toOptionalNumber(set.reps),
      weightUsed: toOptionalNumber(set.weight),
      durationSeconds: toOptionalNumber(set.duration),
      rpe: toOptionalNumber(set.rpe),
      rir: toOptionalNumber(set.rir),
      notes: set.notes.trim() || undefined,
    }))

    const populatedReps = detailedSets.map((set) => set.repsCompleted).filter((value): value is number => value != null)
    const populatedWeights = detailedSets.map((set) => set.weightUsed).filter((value): value is number => value != null)
    const populatedDurations = detailedSets.map((set) => set.durationSeconds).filter((value): value is number => value != null)

    const payload: LogWorkoutRequest = {
      exerciseId: form.exerciseId,
      workoutPlanExerciseId: selectedExercise?.id,
      clientWorkoutPlanId: assignment.id,
      setsCompleted: detailedSets.length,
      repsCompleted: populatedReps.length ? Math.round(average(populatedReps)) : undefined,
      weightUsed: populatedWeights.length ? Number(average(populatedWeights).toFixed(2)) : undefined,
      durationSeconds: populatedDurations.length ? populatedDurations.reduce((sum, value) => sum + value, 0) : undefined,
      difficultRating: toOptionalNumber(form.difficulty),
      notes: form.notes.trim() || undefined,
      sets: detailedSets,
    }

    setIsSubmitting(true)
    try {
      await logWorkout(payload)
      await onLogged?.()
    } catch (err) {
      toast.error(getApiErrorMessage(err, t('logWorkout.logError')))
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
            className="max-h-[calc(100vh-3rem)] w-full max-w-4xl overflow-y-auto rounded-2xl border border-border bg-card p-6 shadow-soft-lg"
          >
            <div className="mb-5 flex items-start justify-between gap-4">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                  {t('logWorkout.badge')}
                </p>
                <h2 className="mt-1 text-xl font-bold text-foreground">
                  {assignment.workoutPlan.name}
                </h2>
                <p className="mt-1 text-sm text-muted-foreground">
                  {t('logWorkout.title')}
                </p>
              </div>
              <button
                type="button"
                aria-label={t('common:buttons.close')}
                onClick={onClose}
                disabled={isSubmitting}
                className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-border bg-background text-muted-foreground transition hover:bg-emerald-50 hover:text-emerald-600 disabled:cursor-not-allowed disabled:opacity-60"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {exercises.length ? (
              <form onSubmit={handleSubmit} className="space-y-5">
                <div className="grid gap-4 lg:grid-cols-[220px,1fr,280px]">
                  <div className="space-y-1.5">
                    <label htmlFor="workoutDay" className="text-xs text-foreground">
                      {t('logWorkout.training')}
                    </label>
                    <select
                      id="workoutDay"
                      value={selectedDayNumber}
                      onChange={(event) => handleDayChange(Number(event.target.value))}
                      className="flex h-10 w-full rounded-xl border border-border bg-background px-3 text-sm text-foreground shadow-soft transition-all focus:border-ring focus:outline-none focus:ring-2 focus:ring-ring"
                    >
                      {dayOptions.map((dayNumber) => (
                        <option key={dayNumber} value={dayNumber}>
                          {t('logWorkout.dayLabel', { n: dayNumber })}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div className="space-y-1.5">
                    <label htmlFor="exerciseId" className="text-xs text-foreground">
                      {t('logWorkout.exercise')}
                    </label>
                    <select
                      id="exerciseId"
                      value={form.exerciseId}
                      onChange={(event) => handleExerciseChange(event.target.value)}
                      className="flex h-10 w-full rounded-xl border border-border bg-background px-3 text-sm text-foreground shadow-soft transition-all focus:border-ring focus:outline-none focus:ring-2 focus:ring-ring"
                    >
                      {visibleExercises.map((exercise) => (
                        <option key={exercise.id} value={exercise.exercise.exerciseId}>
                          {exercise.exercise.name} {t('logWorkout.dayLabel', { n: exercise.dayNumber })}
                        </option>
                      ))}
                    </select>
                  </div>

                  <LogInput
                    label={t('logWorkout.overallDifficulty')}
                    value={form.difficulty}
                    onChange={(value) => setForm((prev) => ({ ...prev, difficulty: value }))}
                    placeholder="3"
                    min="1"
                    max="5"
                  />
                </div>

                {selectedExercise && (
                  <div className="rounded-2xl border border-border bg-muted/40 p-4 text-sm text-muted-foreground">
                    {t('logWorkout.target')}{' '}
                    <span className="font-semibold text-foreground">
                      {formatPrescription(selectedExercise, t)}
                    </span>
                  </div>
                )}

                <div className="rounded-2xl border border-border bg-background p-4">
                  <div className="mb-4 flex items-center justify-between gap-3">
                    <div>
                      <h3 className="font-semibold text-foreground">{t('logWorkout.executionBySet')}</h3>
                      <p className="text-xs text-muted-foreground">
                        {t('logWorkout.executionDesc')}
                      </p>
                    </div>
                    <Button type="button" variant="outline" size="sm" onClick={addSet} disabled={isSubmitting}>
                      <Plus className="mr-1.5 h-4 w-4" />
                      {t('logWorkout.addSet')}
                    </Button>
                  </div>

                  <div className="space-y-3">
                    {sets.map((set, index) => (
                      <div key={set.setNumber} className="rounded-xl border border-border bg-muted/20 p-3">
                        <div className="mb-3 flex items-center justify-between">
                          <span className="text-sm font-semibold text-foreground">{t('logWorkout.set')} {set.setNumber}</span>
                          {sets.length > 1 && (
                            <button
                              type="button"
                              onClick={() => removeSet(index)}
                              disabled={isSubmitting}
                              className="rounded-lg p-1.5 text-muted-foreground transition hover:bg-red-50 hover:text-red-600"
                              aria-label={t('logWorkout.removeSet') + ' ' + set.setNumber}
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          )}
                        </div>

                        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                          <SetInput label={t('logWorkout.reps')} value={set.reps} onChange={(value) => updateSet(index, 'reps', value)} min="1" />
                          <SetInput label={t('logWorkout.load')} value={set.weight} onChange={(value) => updateSet(index, 'weight', value)} min="0" step="0.5" />
                          <SetInput label="RPE" value={set.rpe} onChange={(value) => updateSet(index, 'rpe', value)} min="0" max="10" step="0.5" />
                          <SetInput label="RIR" value={set.rir} onChange={(value) => updateSet(index, 'rir', value)} min="0" />
                          <SetInput label={t('logWorkout.duration')} value={set.duration} onChange={(value) => updateSet(index, 'duration', value)} min="0" />
                        </div>

                        <input
                          value={set.notes}
                          onChange={(event) => updateSet(index, 'notes', event.target.value)}
                          placeholder={t('logWorkout.setNote')}
                          className="mt-3 h-9 w-full rounded-lg border border-border bg-background px-3 text-xs text-foreground outline-none focus:border-ring"
                        />
                      </div>
                    ))}
                  </div>
                </div>

                <PerformanceHistory history={history} loading={isHistoryLoading} />

                <label className="space-y-1.5">
                  <span className="text-xs text-foreground">{t('logWorkout.notes')}</span>
                  <textarea
                    className="min-h-[88px] w-full rounded-xl border border-border bg-background px-3 py-2 text-sm text-foreground shadow-soft placeholder:text-muted-foreground focus:border-ring focus:outline-none focus:ring-2 focus:ring-ring"
                    placeholder={t('logWorkout.notesPlaceholder')}
                    value={form.notes}
                    onChange={(event) => setForm((prev) => ({ ...prev, notes: event.target.value }))}
                  />
                </label>

                {error && (
                  <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
                    {error}
                  </div>
                )}

                <div className="flex items-center justify-end gap-2">
                  <Button type="button" variant="ghost" size="sm" className="rounded-xl px-4" onClick={onClose} disabled={isSubmitting}>
                    {t('common:buttons.cancel')}
                  </Button>
                  <Button
                    type="submit"
                    size="sm"
                    className="rounded-xl bg-gradient-to-r from-emerald-500 to-emerald-600 px-4 text-white shadow-lg shadow-emerald-500/25 transition-all hover:shadow-xl hover:brightness-110"
                    disabled={isSubmitting}
                  >
                    {isSubmitting && <span className="mr-2 inline-flex h-4 w-4 animate-spin rounded-full border-2 border-primary-foreground border-t-transparent" />}
                    {isSubmitting ? t('logWorkout.logging') : t('logWorkout.saveExecution')}
                  </Button>
                </div>
              </form>
            ) : (
              <div className="rounded-2xl border border-dashed border-border bg-muted/30 p-5 text-sm text-muted-foreground">
                {t('logWorkout.noExercises')}
              </div>
            )}
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  )
}

const PerformanceHistory = ({
  history,
  loading,
}: {
  history: WorkoutPerformanceHistoryResponse[]
  loading: boolean
}) => {
  const { t } = useTranslation('workouts')

  return (
  <div className="rounded-2xl border border-border bg-muted/20 p-4">
    <div className="mb-3 flex items-center gap-2">
      <History className="h-4 w-4 text-emerald-600" />
      <div>
        <h3 className="font-semibold text-foreground">{t('logWorkout.historyTitle')}</h3>
        <p className="text-xs text-muted-foreground">{t('logWorkout.historyDesc')}</p>
      </div>
    </div>

    {loading ? (
      <div className="space-y-2">
        {[1, 2].map((item) => <div key={item} className="h-12 animate-pulse rounded-lg bg-muted" />)}
      </div>
    ) : history.length ? (
      <div className="space-y-2">
        {history.slice(0, 3).map((item) => (
          <div key={item.log.id} className="rounded-xl border border-border bg-background p-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-semibold text-foreground">{formatDate(item.log.workoutDate)}</span>
              <span className="text-xs text-muted-foreground">
                {item.log.difficultyRating ? t('logWorkout.difficultyValue', { value: item.log.difficultyRating }) : t('logWorkout.noDifficulty')}
              </span>
            </div>
            {item.sets.length ? (
              <div className="mt-2 flex flex-wrap gap-2">
                {item.sets.map((set: WorkoutLogSetResponse) => (
                  <span key={set.id} className="rounded-lg bg-muted px-2 py-1 text-xs text-muted-foreground">
                    {set.setNumber}: {set.repsCompleted ?? '—'} {t('logWorkout.repsUnit')}
                    {set.weightUsed != null ? ` · ${set.weightUsed}${t('logWorkout.weightUnit')}` : ''}
                    {set.rpe != null ? ` · RPE ${set.rpe}` : ''}
                    {set.rir != null ? ` · RIR ${set.rir}` : ''}
                  </span>
                ))}
              </div>
            ) : (
              <p className="mt-2 text-xs text-muted-foreground">{t('logWorkout.oldExecution')}</p>
            )}
          </div>
        ))}
      </div>
    ) : (
      <p className="text-sm text-muted-foreground">{t('logWorkout.noHistory')}</p>
    )}
  </div>
  )
}

const createInitialForm = (exercises: WorkoutPlanExerciseResponse[]): LogForm => ({
  exerciseId: exercises[0]?.exercise.exerciseId ?? '',
  difficulty: '3',
  notes: '',
})

const createInitialSets = (exercise?: WorkoutPlanExerciseResponse): SetDraft[] => {
  const count = Math.max(1, exercise?.sets ?? 1)
  return Array.from({ length: count }, (_, index) => createEmptySet(index + 1))
}

const createEmptySet = (setNumber: number): SetDraft => ({
  setNumber,
  reps: '',
  weight: '',
  duration: '',
  rpe: '',
  rir: '',
  notes: '',
})

const toOptionalNumber = (value: string) =>
  value.trim() === '' ? undefined : Number(value)

const average = (values: number[]) =>
  values.reduce((sum, value) => sum + value, 0) / values.length

type Translator = (key: string, options?: Record<string, unknown>) => string

const validateExecution = (sets: SetDraft[], difficulty: string, t: Translator): string | null => {
  if (!sets.length) return t('logWorkout.validation.atLeastOneSet')
  if (!isIntegerBetween(difficulty, 1, 5)) return t('logWorkout.validation.difficultyRange')

  for (const set of sets) {
    const hasExecution =
      set.reps.trim() !== '' ||
      set.weight.trim() !== '' ||
      set.duration.trim() !== ''

    if (!hasExecution) return t('logWorkout.validation.executionRequired', { n: set.setNumber })
    if (set.reps && !isIntegerAtLeast(set.reps, 1)) return t('logWorkout.validation.repsInvalid', { n: set.setNumber })
    if (set.weight && !isNumberAtLeast(set.weight, 0)) return t('logWorkout.validation.loadInvalid', { n: set.setNumber })
    if (set.duration && !isIntegerAtLeast(set.duration, 0)) return t('logWorkout.validation.durationInvalid', { n: set.setNumber })
    if (set.rpe && !isNumberBetween(set.rpe, 0, 10)) return t('logWorkout.validation.rpeInvalid', { n: set.setNumber })
    if (set.rir && !isIntegerAtLeast(set.rir, 0)) return t('logWorkout.validation.rirInvalid', { n: set.setNumber })
  }

  return null
}

const formatPrescription = (exercise: WorkoutPlanExerciseResponse, t: Translator) => {
  const parts = [
    exercise.sets && exercise.reps ? `${exercise.sets}×${exercise.reps}` : null,
    exercise.minReps != null || exercise.maxReps != null
      ? `${exercise.minReps ?? '—'}–${exercise.maxReps ?? '—'} ${t('logWorkout.repsUnit')}`
      : null,
    exercise.targetLoadKg != null ? `${exercise.targetLoadKg}${t('logWorkout.weightUnit')}` : null,
    exercise.targetRpe != null ? `RPE ${exercise.targetRpe}` : null,
    exercise.targetRir != null ? `RIR ${exercise.targetRir}` : null,
    exercise.durationSeconds ? `${exercise.durationSeconds}${t('logWorkout.secondsUnit')}` : null,
    exercise.restSeconds ? `${t('logWorkout.rest')} ${exercise.restSeconds}${t('logWorkout.secondsUnit')}` : null,
  ]
  return parts.filter(Boolean).join(t('logWorkout.separator')) || t('logWorkout.executeAsPrescribed')
}

const isNumberAtLeast = (value: string, min: number) => {
  const numeric = Number(value)
  return Number.isFinite(numeric) && numeric >= min
}

const isIntegerAtLeast = (value: string, min: number) => {
  const numeric = Number(value)
  return Number.isInteger(numeric) && numeric >= min
}

const isNumberBetween = (value: string, min: number, max: number) => {
  const numeric = Number(value)
  return Number.isFinite(numeric) && numeric >= min && numeric <= max
}

const isIntegerBetween = (value: string, min: number, max: number) => {
  const numeric = Number(value)
  return Number.isInteger(numeric) && numeric >= min && numeric <= max
}

type SetInputProps = {
  label: string
  value: string
  onChange: (value: string) => void
  min?: string
  max?: string
  step?: string
}

const SetInput = ({ label, value, onChange, min = '0', max, step }: SetInputProps) => (
  <label className="space-y-1">
    <span className="text-[11px] font-medium text-muted-foreground">{label}</span>
    <Input type="number" min={min} max={max} step={step} value={value} onChange={(event) => onChange(event.target.value)} className="h-9 text-xs" />
  </label>
)

type LogInputProps = {
  label: string
  value: string
  onChange: (value: string) => void
  placeholder?: string
  min?: string
  max?: string
}

const LogInput = ({ label, value, onChange, placeholder, min = '0', max }: LogInputProps) => (
  <label className="space-y-1.5">
    <span className="text-xs text-foreground">{label}</span>
    <Input type="number" min={min} max={max} value={value} onChange={(event) => onChange(event.target.value)} placeholder={placeholder} />
  </label>
)
