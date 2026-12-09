import api from './api'
import type { ProgressionStrategy } from '../types/workout.types'

export interface WorkoutProgressionRule {
  id: string
  workoutPlanExerciseId: string
  weekNumber: number
  targetLoadKg: number | null
  minReps: number | null
  maxReps: number | null
  targetRpe: number | null
  targetRir: number | null
  progressionValue: number | null
  progressionStrategy: ProgressionStrategy
  notes: string | null
}

export interface UpsertWorkoutProgressionRuleRequest {
  weekNumber: number
  targetLoadKg?: number
  minReps?: number
  maxReps?: number
  targetRpe?: number
  targetRir?: number
  progressionValue?: number
  progressionStrategy: ProgressionStrategy
  notes?: string
}

export const getWorkoutProgressionRules = async (exerciseId: string) =>
  (await api.get<WorkoutProgressionRule[]>(`/workout-progressions/exercises/${exerciseId}`)).data

export const upsertWorkoutProgressionRule = async (exerciseId: string, payload: UpsertWorkoutProgressionRuleRequest) =>
  (await api.put<WorkoutProgressionRule>(`/workout-progressions/exercises/${exerciseId}`, payload)).data

export const deleteWorkoutProgressionRule = async (exerciseId: string, weekNumber: number) => {
  await api.delete(`/workout-progressions/exercises/${exerciseId}/weeks/${weekNumber}`)
}
