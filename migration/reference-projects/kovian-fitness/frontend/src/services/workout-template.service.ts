import api from './api'

export interface WorkoutTemplatePlan {
  id: string
  name: string
  description?: string
  difficultyLevel?: string
  durationWeeks?: number
  sessionsPerWeek?: number
  active: boolean
  template: boolean
  exercises: Array<{ id: string; exercise: { name: string }; sets?: number; reps?: number; minReps?: number; maxReps?: number }>
}

export interface WorkoutTemplatePage {
  content: WorkoutTemplatePlan[]
  totalElements: number
  totalPages: number
  page: number
  size: number
}

export const getWorkoutTemplates = async (page = 0, size = 20): Promise<WorkoutTemplatePage> =>
  (await api.get<WorkoutTemplatePage>('/workout-templates', { params: { page, size } })).data

export const saveWorkoutAsTemplate = async (planId: string, name: string): Promise<WorkoutTemplatePlan> =>
  (await api.post<WorkoutTemplatePlan>(`/workout-templates/from-plan/${planId}`, { name })).data

export const instantiateWorkoutTemplate = async (templateId: string, name: string): Promise<WorkoutTemplatePlan> =>
  (await api.post<WorkoutTemplatePlan>(`/workout-templates/${templateId}/instantiate`, { name })).data

export const archiveWorkoutTemplate = async (templateId: string): Promise<void> => {
  await api.delete(`/workout-templates/${templateId}`)
}
