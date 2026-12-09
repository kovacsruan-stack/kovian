import { useQueries, useQuery } from '@tanstack/react-query'
import { getMyActiveMembership } from '../services/membership.service'
import { getTodayWaterIntake } from '../services/nutrition.service'
import { getActiveGoals, getLatestBodyMeasurement } from '../services/progress.service'
import { getMyActiveAssignments, getTrainingSessions } from '../services/workout.service'
import {
  getDashboardAnalytics,
  getMyTrainerAnalytics,
  getStudentExperienceHome,
  getTrainerPortfolioAnalytics,
  type DashboardAnalyticsResponse,
  type StudentExperienceHome,
  type TrainerAnalyticsResponse,
  type TrainerPortfolioAnalytics,
} from '../services/dashboard.service'

export const fitnessQueryKeys = {
  dashboard: ['fitness', 'dashboard'] as const,
  trainerAnalytics: ['fitness', 'trainer-analytics'] as const,
  trainerPortfolio: (days: number) => ['fitness', 'trainer-portfolio', days] as const,
  studentExperience: ['fitness', 'student-experience'] as const,
}

export function useClientDashboard(enabled: boolean) {
  const dayKey = new Date().toISOString().slice(0, 10)
  const results = useQueries({
    queries: [
      { queryKey: ['fitness', 'membership', dayKey], queryFn: getMyActiveMembership, enabled, staleTime: 30_000 },
      { queryKey: ['fitness', 'water', dayKey], queryFn: getTodayWaterIntake, enabled, staleTime: 15_000 },
      { queryKey: ['fitness', 'assignments'], queryFn: getMyActiveAssignments, enabled, staleTime: 15_000 },
      { queryKey: ['fitness', 'training-sessions', dayKey], queryFn: () => getTrainingSessions(0, 12), enabled, staleTime: 15_000 },
      { queryKey: ['fitness', 'goals'], queryFn: () => getActiveGoals(0, 3), enabled, staleTime: 30_000 },
      { queryKey: ['fitness', 'latest-measurement'], queryFn: getLatestBodyMeasurement, enabled, staleTime: 30_000 },
    ],
  })
  return {
    membership: results[0].data ?? null,
    water: results[1].data ?? null,
    assignments: results[2].data ?? [],
    sessionsPage: results[3].data ?? { content: [], totalElements: 0, totalPages: 0, number: 0, size: 0 },
    goals: results[4].data ?? { content: [], totalElements: 0, totalPages: 0, number: 0, size: 0 },
    latestMeasurement: results[5].data ?? null,
    errors: results.map(query => query.isError),
    isLoading: results.some(query => query.isLoading),
  }
}

export function useTrainerAnalytics(enabled: boolean) {
  return useQuery<TrainerAnalyticsResponse>({
    queryKey: fitnessQueryKeys.trainerAnalytics,
    queryFn: getMyTrainerAnalytics,
    enabled,
    staleTime: 30_000,
  })
}

export function useTrainerPortfolio(days = 28, enabled = true) {
  return useQuery<TrainerPortfolioAnalytics>({
    queryKey: fitnessQueryKeys.trainerPortfolio(days),
    queryFn: () => getTrainerPortfolioAnalytics(days),
    enabled,
    staleTime: 30_000,
  })
}

export function useAdminDashboardAnalytics(enabled: boolean) {
  return useQuery<DashboardAnalyticsResponse>({
    queryKey: fitnessQueryKeys.dashboard,
    queryFn: getDashboardAnalytics,
    enabled,
    staleTime: 30_000,
  })
}

export function useStudentExperienceHome(enabled: boolean) {
  return useQuery<StudentExperienceHome>({
    queryKey: fitnessQueryKeys.studentExperience,
    queryFn: getStudentExperienceHome,
    enabled,
    staleTime: 15_000,
  })
}
