import api from './api'
import type { ClientGender } from '../types/user.types'

export type MembershipType = 'MONTHLY' | 'YEARLY' | 'VISITS'
export type TrainingType = 'GROUP' | 'PERSONAL'
export type DayOfWeek = 'MONDAY' | 'TUESDAY' | 'WEDNESDAY' | 'THURSDAY' | 'FRIDAY' | 'SATURDAY' | 'SUNDAY'
export type PlanSalesStatus = 'AVAILABLE' | 'CURRENT_ONLY' | 'CLOSED'
export type PlanMarketRegion = 'BRAZIL' | 'EUROPE' | 'BOTH'

export interface CommercialPlan {
  id: string; name: string; description?: string | null; membershipType: MembershipType; price: number; durationMonths?: number | null; visitLimit?: number | null; sessionsPerWeek?: number | null;
  modality?: string | null; contractTemplateId?: string | null; replacementEnabled: boolean; replacementCredits?: number | null; replacementValidityDays?: number | null;
  cancellationWindowHours?: number | null; salesStatus: PlanSalesStatus; marketRegion: PlanMarketRegion | string; active: boolean; trainerId?: string | null
}

export interface ContractTemplate { id: string; name: string; content: string; version: string; active: boolean }

export interface CreateCommercialPlanPayload {
  name: string; description?: string | null; membershipType: MembershipType; price: number; visitLimit?: number | null; sessionsPerWeek?: number | null;
  modality?: string | null; contractTemplateId?: string | null; replacementEnabled: boolean; replacementCredits: number; replacementValidityDays: number;
  cancellationWindowHours: number; salesStatus: PlanSalesStatus; marketRegion: PlanMarketRegion
}

export interface ClassResponse { id: string; name: string; description?: string | null; trainingType: TrainingType; daysOfWeek: DayOfWeek[]; dayOfWeek: DayOfWeek; startTime: string; durationMinutes: number; maxParticipants: number; enrolled: number; active: boolean; trainerId: string; trainerName: string; recurrenceIntervalWeeks: number; repeatUntil?: string | null }
export interface CreateClassPayload { name: string; description?: string | null; trainingType: TrainingType; dayOfWeek?: DayOfWeek; daysOfWeek: DayOfWeek[]; startTime: string; durationMinutes: number; maxParticipants: number; trainerId: string; recurrenceIntervalWeeks: number; repeatUntil?: string | null }
export interface EnrollmentResponse { id: string; clientId: string; clientName: string; planId?: string | null; planName?: string | null; startDate: string; endDate?: string | null; status: string }
export interface GeneratedSessionsResponse { classId: string; className: string; startDate: string; endDate: string; createdCount: number; sessionIds: string[] }
export interface ClassSessionResponse { id: string; startTime: string; endTime: string; status: string; currentParticipants: number; maxParticipants: number }
export interface Student360Payment { id: string; amount: number; currency: string; status: string; method?: string | null; paymentDate: string; dueDate?: string | null; paidAt?: string | null; description?: string | null; membershipId?: string | null }
export interface Student360Contract { id: string; title: string; version: string; active: boolean; membershipId?: string | null; acceptedAt?: string | null; acceptedByUserId?: string | null }
export interface Student360Measurement { measurementDate: string; weight?: number | null; bodyFatPercentage?: number | null; muscleMass?: number | null; bmi?: number | null; bmr?: number | null; bodyWaterPercentage?: number | null }
export interface Student360Goal { id: string; title: string; type: string; status: string; startValue?: number | null; currentValue?: number | null; targetValue?: number | null; unit?: string | null; progressPercentage?: number | null; startDate: string; targetDate?: string | null; completionDate?: string | null }
export interface Student360Response { profile: { id: string; firstname: string; lastname: string; email: string; phone?: string | null; birthdate?: string | null; height?: number | null; weight?: number | null; gender?: ClientGender | null; active: boolean }; activeMembership?: { id: string; type: string; status: string; startDate?: string | null; endDate?: string | null; visitsLeft?: number | null; durationMonths?: number | null } | null; membershipHistory: Array<{ id: string; type: string; status: string; startDate?: string | null; endDate?: string | null; visitsLeft?: number | null; durationMonths?: number | null }>; payments: Student360Payment[]; pendingByCurrency: Record<string, number>; paidByCurrency: Record<string, number>; pendingPaymentsCount: number; contracts: Student360Contract[]; workouts: Array<{ id: string; planId: string; planName: string; status: string; assignedDate: string; startDate?: string | null; endDate?: string | null; completionPercentage?: number | null }>; nutritionPlans: Array<{ id: string; planDate: string; totalCalories?: number | null; targetCalories?: number | null; notes?: string | null }>; measurementHistory: Student360Measurement[]; latestAssessment?: Student360Measurement | null; goals: Student360Goal[]; totalVisits: number; lastVisit?: string | null; classes: Array<{ id: string; name: string; dayOfWeek: string; startTime: string; startDate: string; endDate?: string | null }> }

export const getCommercialPlans = async (): Promise<CommercialPlan[]> => (await api.get<CommercialPlan[]>('/management/plans')).data
export const getAvailableCommercialPlans = async (trainerId?: string): Promise<CommercialPlan[]> => (await api.get<CommercialPlan[]>('/management/plans/available', { params: trainerId ? { trainerId } : undefined })).data
export const createCommercialPlan = async (payload: CreateCommercialPlanPayload): Promise<CommercialPlan> => (await api.post<CommercialPlan>('/management/plans', payload)).data
export const updateCommercialPlan = async (id: string, payload: CreateCommercialPlanPayload): Promise<CommercialPlan> => (await api.put<CommercialPlan>(`/management/plans/${id}`, payload)).data
export const setCommercialPlanActive = async (id: string, active: boolean): Promise<CommercialPlan> => (await api.patch<CommercialPlan>(`/management/plans/${id}/active`, { active })).data
export const getContractTemplates = async (): Promise<ContractTemplate[]> => (await api.get<ContractTemplate[]>('/contract-templates')).data
export const createContractTemplate = async (payload: { name: string; content: string; version: string }): Promise<ContractTemplate> => (await api.post<ContractTemplate>('/contract-templates', payload)).data
export const updateContractTemplate = async (id: string, payload: { name: string; content: string; version: string }): Promise<ContractTemplate> => (await api.put<ContractTemplate>(`/contract-templates/${id}`, payload)).data
export const setContractTemplateActive = async (id: string, active: boolean): Promise<ContractTemplate> => (await api.patch<ContractTemplate>(`/contract-templates/${id}/active`, { active })).data
export const getTrainingClasses = async (): Promise<ClassResponse[]> => (await api.get<ClassResponse[]>('/management/classes')).data
export const createTrainingClass = async (payload: CreateClassPayload): Promise<ClassResponse> => (await api.post<ClassResponse>('/management/classes', payload)).data
export const setTrainingClassActive = async (id: string, active: boolean): Promise<ClassResponse> => (await api.patch<ClassResponse>(`/management/classes/${id}/active`, { active })).data
export const generateClassSessions = async (classId: string, startDate: string, endDate: string, maxDays = 180): Promise<GeneratedSessionsResponse> => (await api.post<GeneratedSessionsResponse>(`/management/classes/${classId}/sessions/generate`, { startDate, endDate, maxDays })).data
export const getClassSessions = async (classId: string, startDate?: string, endDate?: string): Promise<ClassSessionResponse[]> => (await api.get<ClassSessionResponse[]>(`/management/classes/${classId}/sessions`, { params: { startDate, endDate } })).data
export const getClassEnrollments = async (classId: string): Promise<EnrollmentResponse[]> => (await api.get<EnrollmentResponse[]>(`/management/classes/${classId}/enrollments`)).data
export const enrollStudentInClass = async (classId: string, payload: { clientId: string; planId: string; startDate?: string | null; endDate?: string | null }): Promise<EnrollmentResponse> => (await api.post<EnrollmentResponse>(`/management/classes/${classId}/enrollments`, payload)).data
export const cancelClassEnrollment = async (classId: string, clientId: string): Promise<void> => { await api.delete(`/management/classes/${classId}/enrollments/${clientId}`) }
export interface Student360TimelineEvent {
  id: string
  type: 'MEMBERSHIP' | 'PAYMENT' | 'CONTRACT' | 'WORKOUT' | 'NUTRITION' | 'ASSESSMENT' | 'GOAL' | 'CLASS' | 'ATTENDANCE' | string
  title: string
  date: string
  referenceId: string
  status: string
  source: string
}

export interface Student360SessionTrendPoint {
  executionId: string
  assignmentId: string
  weekNumber: number
  sessionNumber: number
  completedAt: string
  exercises: number
  sets: number
  reps: number
  volumeKg: number
  averageRpe: number | null
  feedbackRating: number | null
  volumeChangePercent: number | null
  sessionAdherencePercent: number
}

export interface Student360ExecutionTrend {
  sessions: Student360SessionTrendPoint[]
  latest: Student360SessionTrendPoint | null
}

export interface Student360PerformanceSummary {
  periodDays: number
  from: string
  to: string
  sessions: number
  activeDays: number
  logs: number
  sets: number
  reps: number
  totalVolumeKg: number
  averageSessionVolumeKg: number | null
  averageRpe: number | null
  averageRir: number | null
  latestSession: string | null
  topExercises: Array<{
    exerciseId: string
    exerciseName: string
    sets: number
    reps: number
    volumeKg: number
    bestLoadKg: number | null
    estimatedOneRepMaxKg: number | null
  }>
  recentSessions: Array<{
    id: string
    date: string
    exercises: number
    volumeKg: number
    reps: number
    averageRpe: number | null
  }>
  trend: 'UP' | 'DOWN' | 'STABLE' | 'INSUFFICIENT_DATA'
  executionTrend: Student360ExecutionTrend
}

export interface Student360AdherenceSummary {
  periodDays: number
  from: string
  to: string
  expectedSessions: number
  realizedSessions: number
  adherencePercentage: number | null
  latestSession: string | null
  inactiveDays: number
  currentStreak: number
  attention: Array<{ code: string; title: string; description: string; severity: 'LOW' | 'MEDIUM' | 'HIGH' | string }>
  assignments: Array<{
    assignmentId: string
    planName: string
    expectedSessions: number
    realizedSessions: number
    adherence: number
    status: string
  }>
}

export interface Student360EvolutionSummary {
  clientId: string
  periodDays: number
  from: string
  to: string
  assessments: number
  firstAssessment: string | null
  latestAssessment: string | null
  changes: Array<{ from: string; to: string; weightDelta: number | null; bodyFatDelta: number | null; muscleMassDelta: number | null }>
  indicators: Array<{ code: string; label: string; firstValue: number; latestValue: number; absoluteChange: number; percentageChange: number | null; unit: string; trend: 'UP' | 'DOWN' | 'STABLE' }>
  goals: Array<{ id: string; title: string; type: string; status: string; progressPercentage: number | null; startValue: number | null; currentValue: number | null; targetValue: number | null; unit: string | null; targetDate: string | null; daysToTarget: number; atRisk: boolean }>
  performance: { sessions: number; activeDays: number; totalVolumeKg: number; averageRpe: number | null; averageRir: number | null; trend: string; executionTrend: Student360ExecutionTrend }
  adherence: { expectedSessions: number; realizedSessions: number; adherencePercentage: number | null; inactiveDays: number }
  averageGoalProgress: number
}

export type ProfessionalCopilotMode = 'SUMMARY' | 'QUESTION' | 'ACTION_GUIDANCE'
export interface ProfessionalCopilotResponse {
  id: string
  clientId: string
  mode: ProfessionalCopilotMode
  response: string
  suggestions: string[]
  governanceNote: string
  createdDate: string
  actionUrl?: string | null
}
export const askStudentCopilot = async (clientId: string, question: string, mode: ProfessionalCopilotMode = 'QUESTION') =>
  (await api.post<ProfessionalCopilotResponse>(`/students/${clientId}/copilot`, { question, mode })).data
export const getStudentCopilotHistory = async (clientId: string, page = 0, size = 20) =>
  (await api.get<{ content: ProfessionalCopilotResponse[]; totalElements: number }>(`/students/${clientId}/copilot/history`, { params: { page, size } })).data

export interface ProfessionalNotificationGroup { clientId:string; unreadCount:number; notifications:ProfessionalNotification[] }
export interface ProfessionalNotification {
  id: string
  clientId?: string | null
  type: string
  title: string
  message: string
  referenceId?: string | null
  readAt?: string | null
  createdDate: string
  actionUrl?: string | null
}
export const getProfessionalNotifications = async (page = 0, size = 30) =>
  (await api.get<{ content: ProfessionalNotification[]; totalElements: number }>(`/professional/notifications`, { params: { page, size } })).data
export const getProfessionalUnreadNotificationCount = async () =>
  (await api.get<number>('/professional/notifications/unread-count')).data
export const markProfessionalNotificationRead = async (id: string) =>
  (await api.patch<ProfessionalNotification>(`/professional/notifications/${id}/read`)).data

export interface ProfessionalFollowUp {
  id: string
  clientId: string
  title: string
  description?: string | null
  status: 'OPEN' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'
  priority: 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT'
  dueDate?: string | null
  completedDate?: string | null
  assignedTo?: string | null
  sourceCode?: string | null
  sourceReference?: string | null
  idempotencyKey: string
  createdDate: string
  lastModifiedDate?: string | null
}

export const getStudentFollowUps = async (clientId: string, page = 0, size = 20) =>
  (await api.get<{ content: ProfessionalFollowUp[]; totalElements: number; totalPages: number }>(`/students/${clientId}/follow-ups`, { params: { page, size } })).data

export const createStudentFollowUp = async (clientId: string, payload: {
  title: string
  description?: string
  priority?: ProfessionalFollowUp['priority']
  dueDate?: string | null
  assignedTo?: string | null
  sourceCode?: string | null
  sourceReference?: string | null
  idempotencyKey: string
}) => (await api.post<ProfessionalFollowUp>(`/students/${clientId}/follow-ups`, payload)).data

export const updateStudentFollowUpStatus = async (clientId: string, id: string, status: ProfessionalFollowUp['status']) =>
  (await api.patch<ProfessionalFollowUp>(`/students/${clientId}/follow-ups/${id}/status`, null, { params: { status } })).data

export const getStudent360ProfessionalContext = async (clientId: string) =>
  (await api.get(`/students/${clientId}/360/professional-context`)).data

export interface Student360AttentionSummary {
  clientId: string
  total: number
  items: Array<{
    code: string
    title: string
    description: string
    severity: 'LOW' | 'MEDIUM' | 'HIGH' | string
    suggestedAction: string
  }>
}

export const getStudent360Attention = async (clientId: string): Promise<Student360AttentionSummary> =>
  (await api.get<Student360AttentionSummary>(`/students/${clientId}/360/attention`)).data

export const getStudent360Evolution = async (clientId: string, days = 180): Promise<Student360EvolutionSummary> =>
  (await api.get<Student360EvolutionSummary>(`/students/${clientId}/360/evolution`, { params: { days } })).data

export const getStudent360Adherence = async (clientId: string, days = 90): Promise<Student360AdherenceSummary> =>
  (await api.get<Student360AdherenceSummary>(`/students/${clientId}/360/adherence`, { params: { days } })).data

export const getStudent360Performance = async (clientId: string, days = 90): Promise<Student360PerformanceSummary> =>
  (await api.get<Student360PerformanceSummary>(`/students/${clientId}/360/performance`, { params: { days } })).data

export const getStudent360Timeline = async (clientId: string, limit = 50): Promise<Student360TimelineEvent[]> =>
  (await api.get<Student360TimelineEvent[]>(`/students/${clientId}/360/timeline`, { params: { limit } })).data

export const getStudent360 = async (clientId: string): Promise<Student360Response> => (await api.get<Student360Response>(`/students/${clientId}/360`)).data
export const exportStudent360Csv = async (clientId: string): Promise<Blob> => (await api.get<Blob>(`/students/${clientId}/360/export`, { responseType: 'blob' })).data

export interface ProfessionalCommandCenterSummary { openFollowUps: number; dueFollowUps: number; unreadNotifications: number; totalPending: number; generatedAt: string }
export const getProfessionalCommandCenter = async (): Promise<ProfessionalCommandCenterSummary> => (await api.get<ProfessionalCommandCenterSummary>('/professional/command-center')).data

export interface ProfessionalCommandFollowUp { id:string; clientId:string; clientName:string; title:string; description?:string|null; status:string; priority:string; dueDate?:string|null; assignedTo?:string|null; due:boolean; sourceCode?:string|null }
export const getProfessionalCommandFollowUps = async (params?: {status?:string;priority?:string;search?:string;page?:number;size?:number}) => (await api.get<{content:ProfessionalCommandFollowUp[];totalElements:number;totalPages:number;number:number;size:number}>('/professional/command-center/follow-ups',{params})).data

export interface ProfessionalProductivitySummary { completedToday:number; completedLast7Days:number; dueToday:number; dueLast7Days:number; completionRate:number; generatedAt:string }
export const getProfessionalProductivity = async (): Promise<ProfessionalProductivitySummary> => (await api.get<ProfessionalProductivitySummary>('/professional/productivity')).data

export const getProfessionalNotificationsSince = async (since:string,limit=50):Promise<ProfessionalNotification[]> => (await api.get<ProfessionalNotification[]>('/professional/notifications/since',{params:{since,limit}})).data
export const getProfessionalUnreadNotifications = async (limit=50):Promise<ProfessionalNotification[]> => (await api.get<ProfessionalNotification[]>('/professional/notifications/unread',{params:{limit}})).data
export const getProfessionalNotificationGroups = async (limit=50):Promise<ProfessionalNotificationGroup[]> => (await api.get<ProfessionalNotificationGroup[]>('/professional/notifications/unread/groups',{params:{limit}})).data
export const markAllProfessionalNotificationsRead = async ():Promise<number> => (await api.post<number>('/professional/notifications/read-all')).data

export interface ProfessionalNotificationAnalytics { days:number; total:number; unread:number; byType:Record<string,number> }
export const getProfessionalNotificationAnalytics = async (days=30):Promise<ProfessionalNotificationAnalytics> => (await api.get<ProfessionalNotificationAnalytics>('/professional/notifications/analytics',{params:{days}})).data


export interface ProfessionalAutomationRuleExperiment { id:string; rule:{id:string}; version:{id:string;versionNumber:number}; name:string; mode:'SHADOW'|'AB'|string; status:'DRAFT'|'ACTIVE'|'PAUSED'|'COMPLETED'|string; allocationPercent:number; safetyGate?:string|null; successMetric?:string|null; resultsSummary?:string|null; startDate?:string|null; endDate?:string|null; createdDate:string }
export const getProfessionalAutomationRuleExperiments = async (ruleId:string):Promise<ProfessionalAutomationRuleExperiment[]> => (await api.get<ProfessionalAutomationRuleExperiment[]>(`/professional/automations/rules/${ruleId}/experiments`)).data
export const createProfessionalAutomationRuleExperiment = async (ruleId:string, versionNumber:number, name:string, mode:'SHADOW'|'AB'='SHADOW', allocationPercent=0, safetyGate?:string, successMetric?:string) => (await api.post<ProfessionalAutomationRuleExperiment>(`/professional/automations/rules/${ruleId}/experiments`, null, { params:{versionNumber,name,mode,allocationPercent,safetyGate,successMetric} })).data
export const activateProfessionalAutomationExperiment = async (id:string) => (await api.post<ProfessionalAutomationRuleExperiment>(`/professional/automations/rules/experiments/${id}/activate`)).data
export const pauseProfessionalAutomationExperiment = async (id:string) => (await api.post<ProfessionalAutomationRuleExperiment>(`/professional/automations/rules/experiments/${id}/pause`)).data
export const completeProfessionalAutomationExperiment = async (id:string, results?:string) => (await api.post<ProfessionalAutomationRuleExperiment>(`/professional/automations/rules/experiments/${id}/complete`, null, {params:{results}})).data

export interface ProfessionalAutomationRuleVersion { id:string; rule:{ id:string }; versionNumber:number; status:'DRAFT'|'APPROVED'|'ACTIVE'|'ROLLED_BACK'|string; snapshotJson:string; changeNote?:string|null; createdDate:string; approvedDate?:string|null; approvedBy?:string|null; publishedDate?:string|null; publishedBy?:string|null }
export const getProfessionalAutomationRuleVersions = async (ruleId:string):Promise<ProfessionalAutomationRuleVersion[]> => (await api.get<ProfessionalAutomationRuleVersion[]>(`/professional/automations/rules/${ruleId}/versions`)).data
export const createProfessionalAutomationRuleVersion = async (ruleId:string, changeNote?:string) => (await api.post<ProfessionalAutomationRuleVersion>(`/professional/automations/rules/${ruleId}/versions`, null, { params:{ changeNote } })).data
export const approveProfessionalAutomationRuleVersion = async (versionId:string) => (await api.post<ProfessionalAutomationRuleVersion>(`/professional/automations/rules/versions/${versionId}/approve`)).data
export const publishProfessionalAutomationRuleVersion = async (versionId:string) => (await api.post<ProfessionalAutomationRuleVersion>(`/professional/automations/rules/versions/${versionId}/publish`)).data
export const rollbackProfessionalAutomationRuleVersion = async (ruleId:string, versionNumber:number) => (await api.post<ProfessionalAutomationRuleVersion>(`/professional/automations/rules/${ruleId}/versions/${versionNumber}/rollback`)).data

export interface ProfessionalAutomationRuleRequest {
 name:string; description?:string|null; triggerEvent:string; actionType:"CREATE_NOTIFICATION"|"CREATE_FOLLOW_UP"; active:boolean; cooldownMinutes:number; actionTitle?:string|null; actionMessage?:string|null; actionPriority?:string|null; actionDueMinutes?:number|null; assignedToMode?:string|null; conditionCode?:string|null; conditionSeverity?:string|null; quietHoursStart?:string|null; quietHoursEnd?:string|null;
}
export interface ProfessionalAutomationRulePreview { clientId:string; conditionMatched:boolean; outsideQuietHours:boolean; wouldExecute:boolean; conditionDecision:string; quietHoursDecision:string; }
export const previewProfessionalAutomationRule = (clientId:string, request:ProfessionalAutomationRuleRequest) =>
 api.post<ProfessionalAutomationRulePreview>(`/professional/automations/clients/${clientId}/preview`, request).then(r=>r.data);

export interface ProfessionalAutomationRule { id:string; name:string; description?:string|null; triggerEvent:string; actionType:string; active:boolean; cooldownMinutes:number; conditionCode?:string|null; conditionSeverity?:string|null; quietHoursStart?:string|null; quietHoursEnd?:string|null; revision:number; maxExecutionsPerClientDay:number; maxExecutionsPerAssigneeDay:number; createdDate:string; lastModifiedDate?:string|null }
export interface ProfessionalAutomationRuleAudit { id:string; action:string; fromActive?:boolean|null; toActive?:boolean|null; revision:number; detail?:string|null; createdDate:string }
export const getProfessionalAutomationRules = async ():Promise<ProfessionalAutomationRule[]> => (await api.get<ProfessionalAutomationRule[]>('/professional/automations/rules')).data
export const setProfessionalAutomationRuleActive = async (id:string,active:boolean):Promise<ProfessionalAutomationRule> => (await api.patch<ProfessionalAutomationRule>(`/professional/automations/rules/${id}/active`,null,{params:{active}})).data
export const getProfessionalAutomationRuleAudit = async (id:string):Promise<ProfessionalAutomationRuleAudit[]> => (await api.get<ProfessionalAutomationRuleAudit[]>(`/professional/automations/rules/${id}/audit`)).data

export interface ProfessionalAutomationAnalytics { days:number; total:number; executed:number; failed:number; skippedCooldown:number; skippedCondition:number; skippedQuietHours:number; executionRate:number }
export const getProfessionalAutomationAnalytics = async (days=30):Promise<ProfessionalAutomationAnalytics> => (await api.get<ProfessionalAutomationAnalytics>('/professional/automations/analytics',{params:{days}})).data

export interface ProfessionalOperationalSignal { code:string; title:string; severity:string; suggestedAction?:string|null }
export interface ProfessionalOperationalRecommendation { clientId:string; score:number; priority:string; title:string; explanation:string; signals:ProfessionalOperationalSignal[]; recommendationId?:string|null }
export interface ProfessionalOperationalQueue { items:ProfessionalOperationalRecommendation[] }
export const getProfessionalOperationalQueue = async (limit=20):Promise<ProfessionalOperationalQueue> => (await api.get<ProfessionalOperationalQueue>('/professional/operational/queue',{params:{limit}})).data
export const getStudentOperationalRecommendation = async (clientId:string):Promise<ProfessionalOperationalRecommendation> => (await api.post<ProfessionalOperationalRecommendation>(`/students/${clientId}/360/operational-recommendation`)).data
export const getStudentOperationalRecommendationHistory = async (clientId:string):Promise<ProfessionalOperationalRecommendation[]> => (await api.get<ProfessionalOperationalRecommendation[]>(`/students/${clientId}/360/operational-recommendations`)).data
export const feedbackProfessionalOperationalRecommendation = async (id:string,feedback:string,note?:string):Promise<ProfessionalOperationalRecommendation> => (await api.post<ProfessionalOperationalRecommendation>(`/professional/operational/recommendations/${id}/feedback`,null,{params:{feedback,note}})).data

export interface ProfessionalOperationalSignalEffectiveness { fingerprint:string; accepted:number; rejected:number; total:number; acceptanceRate:number }
export interface ProfessionalOperationalLearningAnalytics { days:number; signals:ProfessionalOperationalSignalEffectiveness[] }
export const getProfessionalOperationalLearning = async (days=90):Promise<ProfessionalOperationalLearningAnalytics> => (await api.get<ProfessionalOperationalLearningAnalytics>('/professional/operational/learning',{params:{days}})).data

export interface ProfessionalOperationalEffectivenessAnalytics { days:number; total:number; accepted:number; rejected:number; acceptanceRate:number }
export const getProfessionalOperationalEffectiveness = async (days=30):Promise<ProfessionalOperationalEffectivenessAnalytics> => (await api.get<ProfessionalOperationalEffectivenessAnalytics>('/professional/operational/effectiveness',{params:{days}})).data

export interface ProfessionalOutboxSummary { pending:number; processing:number; failed:number; deadLetter:number; processed:number; ready:number }
export interface ProfessionalOutboxItem { id:string; eventType:string; referenceId:string; correlationId?:string|null; status:string; attempts:number; availableAt:string; processedAt?:string|null; lastError?:string|null; createdDate:string }
export interface ProfessionalOutboxAudit { id:string; action:string; fromStatus?:string|null; toStatus?:string|null; detail?:string|null; actor?:string|null; createdDate:string }
export const getProfessionalOutboxSummary = async ():Promise<ProfessionalOutboxSummary> => (await api.get<ProfessionalOutboxSummary>('/professional/outbox/summary')).data
export const getProfessionalOutbox = async (status='FAILED',page=0,size=30) => (await api.get<{content:ProfessionalOutboxItem[];totalElements:number;totalPages:number}>('/professional/outbox',{params:{status,page,size}})).data
export const reprocessProfessionalOutbox = async (id:string):Promise<boolean> => (await api.post<boolean>(`/professional/outbox/${id}/reprocess`)).data
export const getProfessionalOutboxAudit = async (id:string,page=0,size=50) => (await api.get<{content:ProfessionalOutboxAudit[];totalElements:number}>(`/professional/outbox/${id}/audit`,{params:{page,size}})).data
