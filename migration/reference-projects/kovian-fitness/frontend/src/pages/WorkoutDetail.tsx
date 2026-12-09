import { useCallback, useEffect, useMemo, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import {
  Activity,
  ArrowLeft,
  CalendarDays,
  CheckCircle2,
  Clock,
  Dumbbell,
  FileText,
  ListChecks,
  History,
  PauseCircle,
  Target,
  User2,
} from 'lucide-react'
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '../components/ui/card'
import {
  type ClientWorkoutPlanResponse,
  type WorkoutLogResponse,
  type WorkoutPlanExerciseResponse,
  type WorkoutPlanResponse,
  type WorkoutPerformanceHistoryResponse,
  getWorkoutPerformanceHistory,
  getExercisePerformance,
  getMyAssignmentById,
  getMyAssignmentPrescription,
  getMyWorkoutLogs,
  getWorkoutPlanById,
} from '../services/workout.service'
import { LogWorkoutModal } from '../components/workouts/LogWorkoutModal'
import { ExercisePerformancePanel } from '../components/workouts/ExercisePerformancePanel'
import { formatDate, clampPercentage } from '../lib/utils'
import { ProgressBar } from '../components/ui/progress-bar'
import { EmptyState } from '../components/ui/empty-state'
import { SkeletonBlock } from '../components/ui/skeleton'
import { MetricCard } from '../components/ui/metric-card'
import toast from '../utils/toast'

const WorkoutDetail = () => {
  const { t } = useTranslation(['workouts', 'common'])
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()
  const [assignment, setAssignment] = useState<ClientWorkoutPlanResponse | null>(
    null,
  )
  const [plan, setPlan] = useState<WorkoutPlanResponse | null>(null)
  const [recentLogs, setRecentLogs] = useState<WorkoutLogResponse[]>([])
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [isLogOpen, setIsLogOpen] = useState(false)
  const [executionExercises, setExecutionExercises] = useState<WorkoutPlanExerciseResponse[]>([])
  const [historyByExercise, setHistoryByExercise] = useState<Record<string, WorkoutPerformanceHistoryResponse[]>>({})
  const [performanceByExercise, setPerformanceByExercise] = useState<Record<string, import('../types/workout.types').ExercisePerformanceResponse>>({})
  const [loadingHistory, setLoadingHistory] = useState<string | null>(null)

  const load = useCallback(async (assignmentId: string) => {
    setIsLoading(true)
    setError(null)

    try {
      const assignmentData = await getMyAssignmentById(assignmentId)
      const [planResult, logsResult] = await Promise.allSettled([
        getWorkoutPlanById(assignmentData.workoutPlan.id),
        getMyWorkoutLogs(0, 50),
      ])

      setAssignment(assignmentData)
      if (planResult.status === 'fulfilled') {
        const planData = planResult.value
        setPlan(planData)
        const planExerciseIds = new Set(
          planData.exercises.map((exercise) => exercise.exercise.exerciseId),
        )
        if (logsResult.status === 'fulfilled') {
          setRecentLogs(
            logsResult.value.content
              .filter((log) => planExerciseIds.has(log.exercise.exerciseId))
              .slice(0, 8),
          )
        }
      }
    } catch {
      setError(t('detail.notAvailable'))
    } finally {
      setIsLoading(false)
    }
  }, [t])

  useEffect(() => {
    if (!id) {
      navigate('/workouts', { replace: true })
      return
    }

    void load(id)
  }, [id, navigate, load])

  const exercisesByDay = useMemo(() => groupExercisesByDay(plan?.exercises ?? []), [plan])
  const progress = clampPercentage(assignment?.completionPercentage ?? 0)
  const trainerName =
    plan &&
    ([plan.trainer.firstname, plan.trainer.lastname].filter(Boolean).join(' ') ||
      t('detail.trainer'))

  const openWorkoutLogger = async () => {
    if (!assignment || !plan) return

    const sessionsPerWeek = Math.max(1, plan.sessionsPerWeek ?? 1)
    const completedWorkouts = Math.max(0, assignment.completedWorkouts ?? 0)
    const durationWeeks = Math.max(1, plan.durationWeeks ?? 1)
    const nextWeek = Math.min(durationWeeks, Math.floor(completedWorkouts / sessionsPerWeek) + 1)
    const nextSession = (completedWorkouts % sessionsPerWeek) + 1

    try {
      const effectivePrescription = await getMyAssignmentPrescription(assignment.id, nextWeek, nextSession)
      setExecutionExercises(effectivePrescription.map((item) => ({
        ...item.basePrescription,
        sets: item.effectiveSets,
        reps: item.effectiveReps,
        minReps: item.effectiveMinReps,
        maxReps: item.effectiveMaxReps,
        durationSeconds: item.effectiveDurationSeconds,
        restSeconds: item.effectiveRestSeconds,
        targetLoadKg: item.effectiveTargetLoadKg,
        targetRpe: item.effectiveTargetRpe,
        targetRir: item.effectiveTargetRir,
        progressionValue: item.effectiveProgressionValue,
        progressionStrategy: item.effectiveProgressionStrategy,
        notes: item.effectiveNotes,
      })))
    } catch {
      setExecutionExercises(plan.exercises)
    } finally {
      setIsLogOpen(true)
    }
  }

  const handleLogged = async () => {
    toast.success(t('common:toast.workoutLogged'))
    setIsLogOpen(false)
    setHistoryByExercise({})
    setPerformanceByExercise({})
    if (id) {
      await load(id)
    }
  }

  const toggleExerciseHistory = async (exerciseId: string) => {
    if (!id || loadingHistory) return
    if (historyByExercise[exerciseId]) {
      setHistoryByExercise(current => {
        const next = { ...current }
        delete next[exerciseId]
        return next
      })
      setPerformanceByExercise(current => {
        const next = { ...current }
        delete next[exerciseId]
        return next
      })
      return
    }
    setLoadingHistory(exerciseId)
    try {
      const [history, performance] = await Promise.all([
        getWorkoutPerformanceHistory(id, exerciseId, 5),
        getExercisePerformance(id, exerciseId, 12),
      ])
      setHistoryByExercise(current => ({ ...current, [exerciseId]: history }))
      setPerformanceByExercise(current => ({ ...current, [exerciseId]: performance }))
    } catch {
      toast.error(t('detail.historyLoadFailed'))
    } finally {
      setLoadingHistory(null)
    }
  }

  if (isLoading) {
    return (
      <div className="space-y-5">
        <SkeletonBlock className="h-44" />
        <div className="grid gap-4 md:grid-cols-3">
          <SkeletonBlock className="h-28" />
          <SkeletonBlock className="h-28" />
          <SkeletonBlock className="h-28" />
        </div>
        <SkeletonBlock className="h-72" />
      </div>
    )
  }

  if (!plan || !assignment) {
    return (
      <Card>
        <CardContent className="flex min-h-48 flex-col items-center justify-center p-8 text-center">
          <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-destructive/10">
            <Dumbbell className="h-6 w-6 text-destructive" />
          </div>
          <h1 className="mt-5 text-2xl font-bold text-foreground">
            {t('detail.notFound')}
          </h1>
          <p className="mt-2 max-w-xl text-sm text-muted-foreground">
            {error ?? t('detail.notAvailable')}
          </p>
          <Link
            to="/workouts"
            className="mt-5 inline-flex h-10 items-center justify-center rounded-xl bg-primary px-4 text-sm font-semibold text-primary-foreground"
          >
            {t('detail.backToWorkouts')}
          </Link>
        </CardContent>
      </Card>
    )
  }

  return (
    <div className="space-y-6">
      <div className="rounded-2xl bg-gradient-to-r from-emerald-500 to-emerald-600 p-6 text-white md:p-8">
        <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-start">
          <div>
            <Link
              to="/workouts"
              className="inline-flex items-center gap-2 text-sm font-semibold text-white hover:underline"
            >
              <ArrowLeft className="h-4 w-4" />
              {t('detail.backToPlans')}
            </Link>
            <h1 className="mt-4 text-2xl font-bold md:text-3xl">
              {plan.name}
            </h1>
            <p className="mt-1 max-w-3xl text-sm text-emerald-100">
              {plan.description}
            </p>
            <div className="mt-4 flex flex-wrap gap-2">
              <span className="inline-flex items-center rounded-full bg-white/20 px-2.5 py-1 text-xs font-semibold text-white backdrop-blur-sm">
                {t(`difficulty.${plan.difficultyLevel}`)}
              </span>
              <span className="inline-flex items-center rounded-full bg-white/20 px-2.5 py-1 text-xs font-semibold text-white backdrop-blur-sm">
                {t(`status.${assignment.status}`)}
              </span>
              <span className="inline-flex items-center rounded-full bg-white/20 px-2.5 py-1 text-xs font-semibold text-white backdrop-blur-sm">
                {Math.round(progress)}{t('detail.complete')}
              </span>
            </div>
          </div>

          <button
            type="button"
            onClick={() => void openWorkoutLogger()}
            disabled={!plan.exercises.length}
            className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-white/20 px-4 text-sm font-semibold text-white shadow-lg backdrop-blur-sm transition-all hover:bg-white/30 disabled:cursor-not-allowed disabled:opacity-60"
          >
            <Dumbbell className="h-4 w-4" />
            {t('detail.logWorkout')}
          </button>
        </div>
      </div>

      <section className="grid gap-4 md:grid-cols-3">
        <MetricCard
          icon={CalendarDays}
          title={t('detail.programLength')}
          value={`${plan.durationWeeks} ${t('detail.weeks')}`}
          label={`${plan.sessionsPerWeek} ${t('detail.sessionsPerWeek')}`}
          tone="bg-primary/10"
        />
        <MetricCard
          icon={ListChecks}
          title={t('detail.loggedWorkouts')}
          value={`${assignment.completedWorkouts ?? 0}/${assignment.totalWorkouts ?? 0}`}
          label={t('detail.completedFrom')}
          tone="bg-primary/10"
        />
        <MetricCard
          icon={User2}
          title={t('detail.trainer')}
          value={trainerName ?? t('detail.trainer')}
          label={t('detail.assignedTo')}
          tone="bg-primary/10"
        />
      </section>

      <section className="grid gap-4 xl:grid-cols-[minmax(0,1.25fr),minmax(360px,0.75fr)]">
        <Card>
          <CardHeader>
            <div className="flex items-center justify-between gap-4">
              <div>
                <CardTitle>{t('detail.exerciseSchedule')}</CardTitle>
                <CardDescription>
                  {t('detail.exerciseScheduleDesc')}
                </CardDescription>
              </div>
              <PauseCircle className="h-5 w-5 text-muted-foreground" />
            </div>
          </CardHeader>
          <CardContent>
            {plan.exercises.length ? (
              <div className="space-y-5">
                {exercisesByDay.map(([day, exercises]) => (
                  <DayBlock key={day} day={day} exercises={exercises} historyByExercise={historyByExercise} performanceByExercise={performanceByExercise} loadingHistory={loadingHistory} onToggleHistory={toggleExerciseHistory} />
                ))}
              </div>
            ) : (
              <EmptyState
                icon={FileText}
                title={t('detail.noExercises')}
                description={t('detail.noTrainerExercises')}
              />
            )}
          </CardContent>
        </Card>

        <div className="space-y-4">
          <Card>
            <CardHeader>
              <CardTitle>{t('detail.progress')}</CardTitle>
              <CardDescription>
                {t('detail.completionUpdates')}
              </CardDescription>
            </CardHeader>
            <CardContent>
              <div className="flex items-end justify-between">
                <div>
                  <p className="text-3xl font-bold text-foreground">
                    {Math.round(progress)}%
                  </p>
                  <p className="mt-1 text-sm text-muted-foreground">
                    {t('detail.assignmentCompletion')}
                  </p>
                </div>
                <CheckCircle2 className="h-8 w-8 text-primary" />
              </div>
              <ProgressBar value={progress} className="mt-5" />
              <div className="mt-4 grid gap-3 text-sm">
                <InfoRow label={t('detail.startDate')} value={formatDate(assignment.startDate)} />
                <InfoRow label={t('detail.endDate')} value={formatDate(assignment.endDate)} />
                <InfoRow label={t('detail.assigned')} value={formatDate(assignment.assignedDate)} />
              </div>
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>{t('detail.recentActivity')}</CardTitle>
              <CardDescription>
                {t('detail.recentActivityDesc')}
              </CardDescription>
            </CardHeader>
            <CardContent>
              {recentLogs.length ? (
                <div className="space-y-3">
                  {recentLogs.slice(0, 4).map((log) => (
                    <RecentLog key={log.id} log={log} />
                  ))}
                </div>
              ) : (
                <EmptyState
                  icon={Target}
                  title={t('detail.noLogs')}
                  description={t('detail.noLogsDesc')}
                />
              )}
            </CardContent>
          </Card>
        </div>
      </section>

      <LogWorkoutModal
        isOpen={isLogOpen}
        onClose={() => { setIsLogOpen(false); setExecutionExercises([]) }}
        assignment={assignment}
        exercises={executionExercises.length ? executionExercises : plan.exercises}
        onLogged={handleLogged}
      />
    </div>
  )
}

const groupExercisesByDay = (exercises: WorkoutPlanExerciseResponse[]) => {
  const grouped = exercises.reduce<Record<number, WorkoutPlanExerciseResponse[]>>(
    (acc, exercise) => {
      acc[exercise.dayNumber] = [...(acc[exercise.dayNumber] ?? []), exercise]
      return acc
    },
    {},
  )

  return Object.entries(grouped)
    .map(([day, dayExercises]) => [
      Number(day),
      dayExercises.sort((a, b) => a.orderIndex - b.orderIndex),
    ] as const)
    .sort(([dayA], [dayB]) => dayA - dayB)
}

const DayBlock = ({
  day,
  exercises,
  historyByExercise,
  performanceByExercise,
  loadingHistory,
  onToggleHistory,
}: {
  day: number
  exercises: WorkoutPlanExerciseResponse[]
  historyByExercise: Record<string, WorkoutPerformanceHistoryResponse[]>
  performanceByExercise: Record<string, import('../types/workout.types').ExercisePerformanceResponse>
  loadingHistory: string | null
  onToggleHistory: (exerciseId: string) => void
}) => {
  const { t } = useTranslation(['workouts', 'common'])

  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2 }}
      className="rounded-2xl border border-border bg-background p-4"
    >
      <div className="mb-4 flex items-center justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
            {t('detail.day', { n: day })}
          </p>
          <p className="mt-1 text-sm text-muted-foreground">
            {t('detail.exercises', { count: exercises.length })}
          </p>
        </div>
        <Activity className="h-5 w-5 text-primary" />
      </div>
      <div className="space-y-3">
        {exercises.map((exercise) => (
          <div key={exercise.id}>
            <ExerciseRow key={exercise.id} exercise={exercise} history={historyByExercise[exercise.exercise.exerciseId]} isHistoryLoading={loadingHistory === exercise.exercise.exerciseId} onToggleHistory={() => onToggleHistory(exercise.exercise.exerciseId)} />
            {performanceByExercise[exercise.exercise.exerciseId] && (
              <ExercisePerformancePanel performance={performanceByExercise[exercise.exercise.exerciseId]} />
            )}
          </div>
        ))}
      </div>
    </motion.div>
  )
}

const ExerciseRow = ({
  exercise,
  history,
  isHistoryLoading,
  onToggleHistory,
}: {
  exercise: WorkoutPlanExerciseResponse
  history?: WorkoutPerformanceHistoryResponse[]
  isHistoryLoading: boolean
  onToggleHistory: () => void
}) => {
  const { t } = useTranslation(['workouts', 'common'])

  return (
    <div className="grid gap-3 rounded-xl bg-muted px-3 py-3 md:grid-cols-[minmax(0,1fr),auto]">
      <div className="flex min-w-0 items-start gap-3">
        <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-background">
          <Dumbbell className="h-4 w-4 text-primary" />
        </div>
        <div className="min-w-0">
          <p className="truncate text-sm font-semibold text-foreground">
            {exercise.exercise.name}
          </p>
          <p className="mt-1 text-xs text-muted-foreground">
            {t('common:enums.exerciseCategory.' + exercise.exercise.category)} ·{' '}
            {t('common:enums.muscleGroup.' + exercise.exercise.primaryMuscleGroup)}
          </p>
          {exercise.notes && (
            <p className="mt-2 text-xs text-muted-foreground">{exercise.notes}</p>
          )}
        </div>
      </div>
      <div className="flex flex-wrap items-center gap-2 text-xs text-muted-foreground md:justify-end">
        <button type="button" onClick={onToggleHistory} disabled={isHistoryLoading} className="inline-flex items-center gap-1 rounded-full border border-border bg-background px-2 py-1 font-medium text-foreground transition hover:border-emerald-300 hover:text-emerald-600 disabled:opacity-50" title={t('detail.performanceHistory')}><History className="h-3 w-3" />{isHistoryLoading ? t('detail.loadingHistory') : history ? t('detail.hideHistory') : t('detail.history')}</button>
        {exercise.sets && exercise.reps && (
          <span className="rounded-full bg-background px-2 py-1">
            {t('detail.setsReps', { sets: exercise.sets, reps: exercise.reps })}
          </span>
        )}
        {exercise.durationSeconds && (
          <span className="rounded-full bg-background px-2 py-1">
            {t('detail.exerciseDuration', { n: exercise.durationSeconds })}
          </span>
        )}
        {exercise.restSeconds && (
          <span className="inline-flex items-center gap-1 rounded-full bg-background px-2 py-1">
            <Clock className="h-3 w-3" />
            {t('detail.restTime', { n: exercise.restSeconds })}
          </span>
        )}
      </div>
      {history && (
        <div className="mt-3 rounded-xl border border-emerald-100 bg-emerald-50/50 p-3">
          <p className="text-xs font-semibold uppercase tracking-wider text-emerald-700">{t('detail.lastSessions')}</p>
          {history.length ? (
            <div className="mt-2 space-y-2">
              {history.map(item => (
                <div key={item.log.id} className="rounded-lg bg-background px-3 py-2">
                  <div className="flex items-center justify-between gap-3">
                    <span className="text-xs font-semibold text-foreground">{formatDate(item.log.workoutDate)}</span>
                    <span className="text-xs text-muted-foreground">{item.log.weightUsed != null ? item.log.weightUsed + t('detail.weightUnit') : t('detail.noLoad')}</span>
                  </div>
                  <p className="mt-1 text-xs text-muted-foreground">
                    {item.sets.length ? item.sets.map(set => (String(set.repsCompleted ?? '—') + ' ' + t('detail.repsUnit')) + (set.weightUsed != null ? ' @ ' + set.weightUsed + t('detail.weightUnit') : '') + (set.rpe != null ? t('detail.rpeValue', { value: set.rpe }) : '') + (set.rir != null ? t('detail.rirValue', { value: set.rir }) : '')).join(t('detail.historySeparator')) : (String(item.log.setsCompleted ?? '—') + ' ' + t('detail.setsUnit') + t('detail.separator') + String(item.log.repsCompleted ?? '—') + ' ' + t('detail.repsUnit'))}
                  </p>
                </div>
              ))}
            </div>
          ) : (
            <p className="mt-2 text-xs text-muted-foreground">{t('detail.noDetailedHistory')}</p>
          )}
        </div>
      )}
    </div>
  )
}

const RecentLog = ({ log }: { log: WorkoutLogResponse }) => {
  const { t } = useTranslation(['workouts', 'common'])

  return (
    <div className="rounded-2xl border border-border bg-background p-3">
      <p className="text-sm font-semibold text-foreground">{log.exercise.name}</p>
      <p className="mt-1 text-xs text-muted-foreground">
        {formatDate(log.workoutDate)} · {t('common:enums.muscleGroup.' + log.exercise.primaryMuscleGroup)}
      </p>
      <p className="mt-3 text-xs text-muted-foreground">
        {[
          log.setsCompleted ? `${log.setsCompleted} ${t('planCard.sets')}` : null,
          log.repsCompleted ? `${log.repsCompleted} ${t('planCard.reps')}` : null,
          log.weightUsed ? `${log.weightUsed} ${t('planCard.kg')}` : null,
        ]
          .filter(Boolean)
          .join(' · ') || t('planCard.workoutLogged')}
      </p>
    </div>
  )
}

const InfoRow = ({ label, value }: { label: string; value: string }) => (
  <div className="flex items-center justify-between gap-4 rounded-xl bg-muted px-3 py-2">
    <span className="text-muted-foreground">{label}</span>
    <span className="font-semibold text-foreground">{value}</span>
  </div>
)

export default WorkoutDetail
