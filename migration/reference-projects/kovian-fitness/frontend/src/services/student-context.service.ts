import api from './api'

export interface StudentAIContextResponse {
  clientId: string
  context: {
    student?: Record<string, unknown>
    goals?: Record<string, unknown>[]
    latestAssessment?: Record<string, unknown> | null
    assessmentHistory?: Record<string, unknown>[]
    measurements?: Record<string, unknown>[]
    nutrition?: Record<string, unknown>[]
    training?: Record<string, unknown>[]
    feedback?: Record<string, unknown>[]
    safetyRules?: Record<string, unknown>[]
    safetySignals?: Record<string, unknown>[]
  }
  humanReviewRequired: boolean
}

export const getStudentAIContext = async (clientId: string) =>
  (await api.get<StudentAIContextResponse>(`/ai/students/${clientId}/context`)).data


export type Student360IntelligenceSignal = {
  code: string
  priority: string
  title: string
  reason: string
  recommendedAction: string
  source: string
}

export type Student360IntelligenceResponse = {
  clientId: string
  summary: {
    operationalStatus: string
    signalCount: number
    criticalSignals: number
    highSignals: number
    adherencePercent: number
    activePlan: boolean
    currentStreakDays: number
    humanReviewRequired: boolean
  }
  signals: Student360IntelligenceSignal[]
  dataSources: string[]
}

export const getStudent360Intelligence = async (
  clientId: string,
  days = 28,
): Promise<Student360IntelligenceResponse> =>
  (await api.get<Student360IntelligenceResponse>(
    `/ai/students/${clientId}/intelligence`,
    { params: { days } },
  )).data
