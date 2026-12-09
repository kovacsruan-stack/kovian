import api from './api'
import type {
  AttendanceStatsResponse,
  DashboardAnalyticsResponse,
} from '../types/dashboard.types'
import type { TrainerAnalyticsResponse, ClientAnalyticsResponse } from '../types'
import type { RevenueStatsResponse } from '../types/membership.types'

export type {
  AttendanceStatsResponse,
  DashboardAnalyticsResponse,
  PopularSessionResponse,
} from '../types/dashboard.types'

export type { TrainerAnalyticsResponse, ClientAnalyticsResponse } from '../types'

export const getDashboardAnalytics =
  async (): Promise<DashboardAnalyticsResponse> => {
    const { data } = await api.get<DashboardAnalyticsResponse>('/analytics/dashboard')
    return data
  }

export const getAttendanceStats = async (
  from: string,
  to: string,
): Promise<AttendanceStatsResponse[]> => {
  const { data } = await api.get<AttendanceStatsResponse[]>('/analytics/attendance', {
    params: { from, to },
  })
  return data
}

export const getTrainerAnalytics = async (
  trainerId: string,
): Promise<TrainerAnalyticsResponse> => {
  const { data } = await api.get<TrainerAnalyticsResponse>(
    `/analytics/trainers/${trainerId}`,
  )
  return data
}

export const getMyTrainerAnalytics =
  async (): Promise<TrainerAnalyticsResponse> => {
    const { data } = await api.get<TrainerAnalyticsResponse>(
      '/analytics/trainers/me',
    )
    return data
  }

export const getClientAnalytics = async (
  clientId: string,
): Promise<ClientAnalyticsResponse> => {
  const { data } = await api.get<ClientAnalyticsResponse>(
    `/analytics/clients/${clientId}`,
  )
  return data
}

export const getRevenueStats = async (
  from: string,
  to: string,
): Promise<RevenueStatsResponse[]> => {
  const { data } = await api.get<RevenueStatsResponse[]>(
    '/analytics/revenue',
    { params: { from, to } },
  )
  return data
}

export type TodayWorkoutExercise = {
  basePrescription?: Record<string, unknown>
  media?: Array<Record<string, unknown>>
  effectiveSets?: number | null
  effectiveReps?: string | null
  effectiveMinReps?: number | null
  effectiveMaxReps?: number | null
  effectiveDurationSeconds?: number | null
  effectiveRestSeconds?: number | null
  effectiveTargetLoadKg?: number | null
  effectiveTargetRpe?: number | null
  effectiveTargetRir?: number | null
  effectiveProgressionValue?: number | null
  effectiveProgressionStrategy?: string | null
  effectiveNotes?: string | null
}

export type TodayWorkout = {
  available: boolean
  assignmentId?: string
  workoutPlanId?: string
  workoutPlanName?: string
  week?: number
  session?: number
  completedWorkouts?: number
  sessionsPerWeek?: number
  durationWeeks?: number
  exerciseCount?: number
  exercises?: TodayWorkoutExercise[]
}

export type StudentExperienceHome = {
  today: Record<string, unknown>
  todayWorkout: TodayWorkout
  activeAssignments: Array<Record<string, unknown>>
  nextSessions: Array<Record<string, unknown>>
  recentPerformance: Array<Record<string, unknown>>
  checkin: Record<string, unknown> | null
  gamification: Record<string, unknown> | null
  streak: Record<string, unknown> | null
  openAlerts: Array<Record<string, unknown>>
  running: Array<Record<string, unknown>>
}

export const getStudentExperienceHome = async (): Promise<StudentExperienceHome> =>
  (await api.get<StudentExperienceHome>('/student-experience/home')).data

export type TrainerPortfolioClientMetric = {
  clientId: string
  fullName: string
  activePlan: boolean
  activePlanName?: string | null
  adherencePercent: number
  currentStreakDays: number
  bestStreakDays: number
  totalVisits: number
  missedSessions: number
  lastVisit?: string | null
  operationalStatus: 'AT_RISK' | 'ATTENTION' | 'ON_TRACK' | string
}

export type TrainerPortfolioAnalytics = {
  trainerId: string
  clientCount: number
  clientsWithActivePlan: number
  clientsAtRisk: number
  averageAdherencePercent: number
  completedSessions: number
  totalVisits: number
  clients: TrainerPortfolioClientMetric[]
}

export const getTrainerPortfolioAnalytics = async (
  days = 28,
): Promise<TrainerPortfolioAnalytics> => {
  const { data } = await api.get<TrainerPortfolioAnalytics>(
    '/analytics/trainers/me/portfolio',
    { params: { days } },
  )
  return data
}
