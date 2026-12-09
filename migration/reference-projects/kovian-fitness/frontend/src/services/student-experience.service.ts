import api from './api'

export interface StudentExperienceSnapshot {
  client: { id:string; first_name?:string; last_name?:string; contact_email?:string }
  activeAssignments: Array<Record<string, unknown>>
  todayCheckin: Record<string, unknown> | null
  checkinTrend: Array<Record<string, unknown>>
  recentWorkoutLogs: Array<Record<string, unknown>>
  feedback: Array<Record<string, unknown>>
  goals: Array<Record<string, unknown>>
  alerts: Array<Record<string, unknown>>
  gamification: { points:number; level:number; current_streak_days:number; best_streak_days:number }
  streak: Record<string, unknown> | null
}

export const getMyStudentExperience = async (): Promise<StudentExperienceSnapshot> =>
  (await api.get<StudentExperienceSnapshot>('/student-experience/me')).data

export const getStudentExperience = async (clientId: string): Promise<StudentExperienceSnapshot> =>
  (await api.get<StudentExperienceSnapshot>(`/student-experience/clients/${clientId}`)).data
