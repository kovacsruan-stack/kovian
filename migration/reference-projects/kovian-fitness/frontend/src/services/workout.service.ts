import api from './api'
import { handleNotFound } from './api-helpers'
import type { MessageResponse, PageResponse } from '../types'
import { MOVEMENT_PROGRESSION_GATES } from '../lib/movement-evidence-safety'
import { movementEvidenceResponseToHistoryPoint } from '../lib/movement-evidence-history'
import type {
  AddExerciseToPlanRequest, AssignWorkoutPlanRequest, AttendanceResponse, AttendanceSessionResponse,
  CheckInResponse, ClientWorkoutPlanResponse, CreateExerciseRequest, CreateTrainingSessionRequest,
  CreateWorkoutLogSetRequest, CreateWorkoutPlanRequest, EffectiveWorkoutPlanExerciseResponse, ExerciseResponse, LogWorkoutRequest,
  ProgressionAnalysisRequest, ProgressionAnalysisResponse, ProgressionSuggestionResponse, ExerciseCategory, MuscleGroup,
  ProgressionSuggestionReviewRequest, ProgramQueueResponse, ReorderWorkoutPlanExerciseRequest,
  TrainingSessionResponse, UpdateExerciseRequest, UpdateLogWorkoutRequest, UpdatePlanExerciseRequest,
  UpdateTrainingSessionRequest, UpdateWorkoutPlanRequest, WaitlistResponse, WorkoutLogResponse,
  WorkoutLogSetResponse, WorkoutPerformanceHistoryResponse, WorkoutPlanExerciseResponse, WorkoutPlanResponse,
} from '../types/workout.types'


export type {
  AddExerciseToPlanRequest, AssignWorkoutPlanRequest, AttendanceResponse, AttendanceSessionResponse,
  CheckInResponse, ClientWorkoutPlanResponse, CreateExerciseRequest, CreateTrainingSessionRequest,
  CreateWorkoutLogSetRequest, CreateWorkoutPlanRequest, EffectiveWorkoutPlanExerciseResponse, ExerciseResponse, LogWorkoutRequest,
  ProgressionAnalysisRequest, ProgressionAnalysisResponse, ProgressionSuggestionResponse,
  ProgressionSuggestionReviewRequest, ProgramQueueResponse, ReorderWorkoutPlanExerciseRequest,
  ProgressionStrategy, TrainingTechnique, ExerciseCategory, MuscleGroup, TrainingSessionResponse,
  UpdateExerciseRequest, UpdateLogWorkoutRequest, UpdatePlanExerciseRequest, UpdateTrainingSessionRequest,
  UpdateWorkoutPlanRequest, WaitlistResponse, WorkoutLogResponse, WorkoutLogSetResponse, WorkoutPerformanceHistoryResponse,
  WorkoutPlanExerciseResponse, WorkoutPlanResponse,
  
} from '../types/workout.types'

export interface ReplacementCreditResponse {
  id: string; clientId: string; sourceSessionId: string; usedSessionId?: string | null
  status: 'AVAILABLE' | 'USED' | 'EXPIRED' | 'CANCELLED'; grantedAt: string; validUntil: string
  usedAt?: string | null; reason: string
}

export const getMyActiveAssignments = async (): Promise<ClientWorkoutPlanResponse[]> => {
  const result = await handleNotFound(() => api.get<ClientWorkoutPlanResponse[]>('/workout-plans/my-assignments/active').then(r => r.data))
  return result ?? []
}
export const getMyAssignmentById = async (id: string): Promise<ClientWorkoutPlanResponse> => (await api.get<ClientWorkoutPlanResponse>(`/workout-plans/my-assignments/${id}`)).data
export const getMyAssignments = async (): Promise<ClientWorkoutPlanResponse[]> => (await api.get<ClientWorkoutPlanResponse[]>('/workout-plans/my-assignments')).data
export const getMyProgramQueue = async (): Promise<ProgramQueueResponse> => (await api.get<ProgramQueueResponse>('/workout-plans/my-assignments/queue')).data
export const getClientProgramQueue = async (clientId: string): Promise<ProgramQueueResponse> => (await api.get<ProgramQueueResponse>(`/workout-plans/assignments/client/${clientId}/queue`)).data
export const getWorkoutPlanById = async (id: string): Promise<WorkoutPlanResponse> => (await api.get<WorkoutPlanResponse>(`/workout-plans/${id}`)).data
export const getMyAssignmentPrescription = async (assignmentId: string, week?: number, session?: number): Promise<EffectiveWorkoutPlanExerciseResponse[]> => {
  const params = { ...(week != null ? { week } : {}), ...(session != null ? { session } : {}) }
  return (await api.get<EffectiveWorkoutPlanExerciseResponse[]>(`/workout-plans/my-assignments/${assignmentId}/prescription`, { params: Object.keys(params).length ? params : undefined })).data
}
export const getAssignmentPrescription = async (assignmentId: string, week?: number, session?: number): Promise<EffectiveWorkoutPlanExerciseResponse[]> => {
  const params = { ...(week != null ? { week } : {}), ...(session != null ? { session } : {}) }
  return (await api.get<EffectiveWorkoutPlanExerciseResponse[]>(`/workout-plans/assignments/${assignmentId}/prescription`, { params: Object.keys(params).length ? params : undefined })).data
}
export const logWorkout = async (payload: LogWorkoutRequest): Promise<WorkoutLogResponse> => (await api.post<WorkoutLogResponse>('/workout-logs', payload)).data
export const getMyWorkoutLogs = async (page = 0, size = 10): Promise<PageResponse<WorkoutLogResponse>> => (await api.get<PageResponse<WorkoutLogResponse>>('/workout-logs/my-logs', { params: { page, size } })).data
export const getAllWorkoutLogs = async (page = 0, size = 10): Promise<PageResponse<WorkoutLogResponse>> => (await api.get<PageResponse<WorkoutLogResponse>>('/workout-logs', { params: { page, size } })).data
export const getWorkoutLogById = async (id: string): Promise<WorkoutLogResponse> => (await api.get<WorkoutLogResponse>(`/workout-logs/${id}`)).data
export const updateWorkoutLog = async (id: string, payload: UpdateLogWorkoutRequest): Promise<WorkoutLogResponse> => (await api.put<WorkoutLogResponse>(`/workout-logs/${id}`, payload)).data
export const getWorkoutLogSets = async (id: string): Promise<WorkoutLogSetResponse[]> => (await api.get<WorkoutLogSetResponse[]>(`/workout-logs/${id}/sets`)).data
export const createWorkoutLogSet = async (id: string, payload: CreateWorkoutLogSetRequest): Promise<WorkoutLogSetResponse> => (await api.post<WorkoutLogSetResponse>(`/workout-logs/${id}/sets`, payload)).data
export const updateWorkoutLogSet = async (id: string, setId: string, payload: CreateWorkoutLogSetRequest): Promise<WorkoutLogSetResponse> => (await api.put<WorkoutLogSetResponse>(`/workout-logs/${id}/sets/${setId}`, payload)).data
export const deleteWorkoutLogSet = async (id: string, setId: string): Promise<void> => { await api.delete(`/workout-logs/${id}/sets/${setId}`) }
export const getTrainingSessions = async (page = 0, size = 10, search?: string): Promise<PageResponse<TrainingSessionResponse>> => (await api.get<PageResponse<TrainingSessionResponse>>('/sessions', { params: { page, size, search } })).data
export const exportTrainingCalendar = async (start?: string, end?: string): Promise<Blob> => (await api.get<Blob>('/sessions/calendar.ics', { params: { start, end }, responseType: 'blob' })).data
export const joinSession = async (id: string): Promise<MessageResponse> => (await api.post<MessageResponse>(`/sessions/${id}/join`)).data
export const cancelSessionBooking = async (id: string): Promise<MessageResponse> => (await api.delete<MessageResponse>(`/sessions/${id}/join`)).data
export const cancelTrainingSession = async (id: string): Promise<MessageResponse> => (await api.post<MessageResponse>(`/sessions/${id}/cancel`)).data
export const getMyAttendance = async (): Promise<AttendanceResponse[]> => (await api.get<AttendanceResponse[]>('/attendance/me')).data
export const getAttendanceBySession = async (id: string): Promise<AttendanceSessionResponse[]> => (await api.get<AttendanceSessionResponse[]>(`/attendance/session/${id}`)).data
export const getMyReplacementCredits = async () => (await api.get<ReplacementCreditResponse[]>('/replacement-credits/me')).data
export const useReplacementCredit = async (creditId: string, targetSessionId: string) => (await api.post<ReplacementCreditResponse>(`/replacement-credits/${creditId}/use`, null, { params: { targetSessionId } })).data
export const getMyPlans = async (page = 0, size = 10): Promise<PageResponse<WorkoutPlanResponse>> => (await api.get<PageResponse<WorkoutPlanResponse>>('/workout-plans/my-plans', { params: { page, size } })).data
export const createWorkoutPlan = async (payload: CreateWorkoutPlanRequest): Promise<WorkoutPlanResponse> => (await api.post<WorkoutPlanResponse>('/workout-plans', payload)).data
export const updateWorkoutPlan = async (id: string, payload: UpdateWorkoutPlanRequest): Promise<WorkoutPlanResponse> => (await api.put<WorkoutPlanResponse>(`/workout-plans/${id}`, payload)).data
export const duplicateWorkoutPlan = async (id: string, name?: string): Promise<WorkoutPlanResponse> => (await api.post<WorkoutPlanResponse>(`/workout-plans/${id}/duplicate`, null, { params: name?.trim() ? { name: name.trim() } : undefined })).data
export const addExerciseToPlan = async (id: string, payload: AddExerciseToPlanRequest): Promise<WorkoutPlanExerciseResponse> => (await api.post<WorkoutPlanExerciseResponse>(`/workout-plans/${id}/exercises`, payload)).data
export const assignPlanToClient = async (id: string, payload: AssignWorkoutPlanRequest): Promise<ClientWorkoutPlanResponse> => (await api.post<ClientWorkoutPlanResponse>(`/workout-plans/${id}/assign`, payload)).data
export const getAssignedPlans = async (page = 0, size = 10) => (await api.get<PageResponse<ClientWorkoutPlanResponse>>('/workout-plans/assignments', { params: { page, size } })).data
export const startAssignment = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/workout-plans/assignments/${id}/start`)).data
export const completeAssignment = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/workout-plans/assignments/${id}/complete`)).data
export const cancelAssignment = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/workout-plans/assignments/${id}/cancel`)).data
export const checkInClient = async (sessionId: string, clientId: string) => (await api.post<CheckInResponse>(`/sessions/${sessionId}/check-in`, { clientId })).data
export interface ExerciseMediaAuditResponse {
  total: number
  withVideo: number
  withImage: number
  withAnyMedia: number
  withoutMedia: number
  withLicensedSource: number
  withExternalSource: number
  duplicateNames: number
  bySource: Array<{ source: string; total: number; withVideo: number; withImage: number }>
}
export const getExerciseMediaAudit = async (): Promise<ExerciseMediaAuditResponse> =>
  (await api.get<ExerciseMediaAuditResponse>('/exercises/media-audit')).data

export interface ExerciseLibraryFilters {
  search?: string
  category?: ExerciseCategory
  muscle?: MuscleGroup
  equipment?: string
  difficulty?: string
  source?: string
  hasVideo?: boolean
  hasImage?: boolean
}
export const getExercises = async (page = 0, size = 50, filters: ExerciseLibraryFilters = {}) =>
  (await api.get<PageResponse<ExerciseResponse>>('/exercises', {
    params: { page, size, ...filters },
  })).data

export interface ExerciseCatalogImportResponse {
  source: string
  discovered: number
  imported: number
  updated: number
  skipped: number
  rejected: number
  message: string
}

export const importPublicExerciseCatalog = async (): Promise<ExerciseCatalogImportResponse> =>
  (await api.post<ExerciseCatalogImportResponse>('/exercises/import/public-catalog')).data
export const getMyExercises = async (page = 0, size = 50, search?: string) => (await api.get<PageResponse<ExerciseResponse>>('/exercises/mine', { params: { page, size, search } })).data
export const getActiveExercises = async (page = 0, size = 50) => (await api.get<PageResponse<ExerciseResponse>>('/exercises/active', { params: { page, size } })).data
export const getExercisesByCategory = async (category: string, page = 0, size = 50) => (await api.get<PageResponse<ExerciseResponse>>(`/exercises/by-category/${category}`, { params: { page, size } })).data
export const getExercisesByMuscleGroup = async (muscleGroup: string, page = 0, size = 50) => (await api.get<PageResponse<ExerciseResponse>>(`/exercises/by-muscle-group/${muscleGroup}`, { params: { page, size } })).data
export const getWorkoutPerformanceHistory = async (assignmentId: string, exerciseId: string, limit = 5): Promise<WorkoutPerformanceHistoryResponse[]> => (await api.get<WorkoutPerformanceHistoryResponse[]>(`/workout-logs/assignment/${assignmentId}/exercise/${exerciseId}/history`, { params: { limit } })).data
export const getWorkoutLogsByDateRange = async (from: string, to: string, page = 0, size = 10) => (await api.get<PageResponse<WorkoutLogResponse>>('/workout-logs/date-range', { params: { from, to, page, size } })).data
export const getWorkoutLogsByExercise = async (id: string, page = 0, size = 10) => (await api.get<PageResponse<WorkoutLogResponse>>(`/workout-logs/exercise/${id}`, { params: { page, size } })).data
export const getMovementEvidenceHistory = async (exerciseId: string, page = 0, size = 50) => {
  const { movementEvidenceHistory } = await import('../lib/movement-evidence-history')
  const response = await getWorkoutLogsByExercise(exerciseId, page, size)
  const structured = response.content
    .filter(log => log.movementEvidence)
    .map(log => {
      const evidence = log.movementEvidence!
      const progressionEligible = evidence.validSampleRatio >= MOVEMENT_PROGRESSION_GATES.minimumValidSampleRatio
        && evidence.confidence >= MOVEMENT_PROGRESSION_GATES.minimumConfidence
        && evidence.quality !== 'LOW'
        && evidence.quality !== 'FAIR'
        && evidence.repetitions >= MOVEMENT_PROGRESSION_GATES.minimumRepetitions
        && evidence.romDegrees != null
        && (evidence.asymmetryPercent == null || evidence.asymmetryPercent <= MOVEMENT_PROGRESSION_GATES.maximumAsymmetryPercent)
      return movementEvidenceResponseToHistoryPoint({ ...evidence, progressionEligible })
    })
  return structured.length ? structured : movementEvidenceHistory(response.content)
}
export const getWorkoutLogsByAssignment = async (id: string, page = 0, size = 10) => (await api.get<PageResponse<WorkoutLogResponse>>(`/workout-logs/assignment/${id}`, { params: { page, size } })).data
export const joinWaitlist = async (id: string) => (await api.post<WaitlistResponse>(`/sessions/${id}/waitlist`)).data
export const leaveWaitlist = async (id: string) => { await api.delete(`/sessions/${id}/waitlist`) }
export const getMyWaitlist = async () => (await api.get<WaitlistResponse[]>('/sessions/waitlist/mine')).data
export const deletePlanExercise = async (planId: string, exerciseId: string, day?: number, structureNodeId?: string) => (await api.delete<MessageResponse>(`/workout-plans/${planId}/exercises/${exerciseId}`, { params: { day, structureNodeId } })).data
export const updatePlanExercise = async (planId: string, exerciseId: string, payload: UpdatePlanExerciseRequest) => (await api.put<WorkoutPlanExerciseResponse>(`/workout-plans/${planId}/exercises/${exerciseId}`, payload)).data
export const reorderPlanExercises = async (planId: string, payload: ReorderWorkoutPlanExerciseRequest) => (await api.patch<MessageResponse>(`/workout-plans/${planId}/exercises/reorder`, payload)).data
export const getAllPlans = async (page = 0, size = 10, difficulty?: string) => (await api.get<PageResponse<WorkoutPlanResponse>>('/workout-plans', { params: { page, size, ...(difficulty ? { difficulty } : {}) } })).data
export interface WorkoutPlanPublicationValidationResponse {
  valid: boolean
  errors: string[]
  warnings: string[]
}
export const validateWorkoutPlanForPublication = async (id: string): Promise<WorkoutPlanPublicationValidationResponse> =>
  (await api.get<WorkoutPlanPublicationValidationResponse>(`/workout-plans/${id}/publication-validation`)).data

export const activatePlan = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/workout-plans/${id}/activate`)).data
export const deactivatePlan = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/workout-plans/${id}/deactivate`)).data
export const createExercise = async (payload: CreateExerciseRequest) => (await api.post<ExerciseResponse>('/exercises', payload)).data
export const updateExercise = async (id: string, payload: UpdateExerciseRequest) => (await api.put<ExerciseResponse>(`/exercises/${id}`, payload)).data
export const activateExercise = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/exercises/${id}/activate`)).data
export const deactivateExercise = async (id: string): Promise<MessageResponse> => (await api.patch<MessageResponse>(`/exercises/${id}/deactivate`)).data
export const createSession = async (payload: CreateTrainingSessionRequest) => (await api.post<TrainingSessionResponse>('/sessions', payload)).data
export const updateSession = async (id: string, payload: UpdateTrainingSessionRequest) => (await api.put<TrainingSessionResponse>(`/sessions/${id}`, payload)).data
export const analyzeProgression = async (payload: ProgressionAnalysisRequest) => (await api.post<ProgressionAnalysisResponse>('/progression/analyze', payload)).data
export const analyzeAndCreateProgressionSuggestion = async (payload: ProgressionAnalysisRequest) => (await api.post<ProgressionSuggestionResponse>('/progression/suggestions/analyze', payload)).data
export const getProgressionSuggestionsByAssignment = async (id: string) => (await api.get<ProgressionSuggestionResponse[]>(`/progression/suggestions/assignment/${id}`)).data
export const reviewProgressionSuggestion = async (id: string, payload: ProgressionSuggestionReviewRequest) => (await api.patch<ProgressionSuggestionResponse>(`/progression/suggestions/${id}/review`, payload)).data
export const applyProgressionSuggestion = async (id: string) => (await api.post<ProgressionSuggestionResponse>(`/progression/suggestions/${id}/apply`)).data

export interface ExerciseMatchResponse { exercise: ExerciseResponse; score: number; reason: string }
export const findExerciseMatches = async (name: string, muscle?: MuscleGroup, equipment?: string, limit = 8): Promise<ExerciseMatchResponse[]> =>
  (await api.get<ExerciseMatchResponse[]>('/exercises/matches', { params: { name, ...(muscle ? { muscle } : {}), ...(equipment ? { equipment } : {}), limit } })).data

export const localizePublicExerciseCatalogPtBr = async (): Promise<{ updated: number; message: string }> =>
  (await api.post<{ updated: number; message: string }>('/exercises/localization/pt-br')).data

export const getExercisePerformance = async (assignmentId: string, exerciseId: string, limit = 12): Promise<import('../types/workout.types').ExercisePerformanceResponse> =>
  (await api.get<import('../types/workout.types').ExercisePerformanceResponse>(`/workout-logs/assignment/${assignmentId}/exercise/${exerciseId}/performance`, { params: { limit } })).data

export interface ExercisePerformanceSetDetail { logId:string; workoutDate:string; setNumber:number; repsCompleted:number|null; weightUsed:number|null; rpe:number|null; rir:number|null; volumeKg:number|null; estimatedOneRepMaxKg:number|null; notes:string|null }
export interface ExercisePerformanceDetail { assignmentId:string; exerciseId:string; exerciseName:string|null; sessionsAnalyzed:number; setsAnalyzed:number; repsAnalyzed:number; totalVolumeKg:number|null; bestLoadKg:number|null; bestReps:number|null; bestVolumeKg:number|null; bestEstimatedOneRepMaxKg:number|null; latestVolumeKg:number|null; previousVolumeKg:number|null; volumeChangePercent:number|null; loadChangePercent:number|null; trend:'UP'|'DOWN'|'STABLE'|'INSUFFICIENT_DATA'; sets:ExercisePerformanceSetDetail[] }
export const getExercisePerformanceDetail=async(assignmentId:string,exerciseId:string,sessions=12):Promise<ExercisePerformanceDetail> => (await api.get<ExercisePerformanceDetail>(`/workout-logs/assignment/${assignmentId}/exercise/${exerciseId}/performance/detail`,{params:{sessions}})).data

export const startWorkoutExecution = async (payload: import('../types/workout.types').StartWorkoutExecutionRequest) => (await api.post<import('../types/workout.types').WorkoutExecutionSessionResponse>('/workout-execution-sessions/start', payload)).data
export const getMyActiveWorkoutExecutions = async () => (await api.get<import('../types/workout.types').WorkoutExecutionSessionResponse[]>('/workout-execution-sessions/my-active')).data
export const getWorkoutExecution = async (id: string) => (await api.get<import('../types/workout.types').WorkoutExecutionSessionResponse>(`/workout-execution-sessions/${id}`)).data
export const getWorkoutExecutionSummary = async (id: string) => (await api.get<import('../types/workout.types').WorkoutExecutionSummaryResponse>(`/workout-execution-sessions/${id}/summary`)).data
export const pauseWorkoutExecution = async (id: string) => (await api.post<import('../types/workout.types').WorkoutExecutionSessionResponse>(`/workout-execution-sessions/${id}/pause`)).data
export const resumeWorkoutExecution = async (id: string) => (await api.post<import('../types/workout.types').WorkoutExecutionSessionResponse>(`/workout-execution-sessions/${id}/resume`)).data
export const heartbeatWorkoutExecution = async (id: string, elapsedSeconds: number) => (await api.post<import('../types/workout.types').WorkoutExecutionSessionResponse>(`/workout-execution-sessions/${id}/heartbeat`, { elapsedSeconds })).data
export const completeWorkoutExecution = async (id: string, payload: import('../types/workout.types').CompleteWorkoutExecutionRequest) => (await api.post<import('../types/workout.types').WorkoutExecutionSessionResponse>(`/workout-execution-sessions/${id}/complete`, payload)).data
export const abandonWorkoutExecution = async (id: string) => (await api.post<import('../types/workout.types').WorkoutExecutionSessionResponse>(`/workout-execution-sessions/${id}/abandon`)).data

export type ExerciseRelationshipType = 'SUBSTITUTE' | 'VARIATION' | 'PROGRESSION' | 'REGRESSION' | 'ALTERNATIVE'
export interface ExerciseRelationshipResponse { id:string; targetExerciseId:string; targetExerciseName:string; relationshipType:ExerciseRelationshipType; compatibilityScore:number|null; reason:string|null }
export interface CreateExerciseRelationshipRequest { targetExerciseId:string; relationshipType:ExerciseRelationshipType; compatibilityScore?:number; reason?:string }
export const getExerciseRelationships = async (id:string) => (await api.get<ExerciseRelationshipResponse[]>(`/exercises/${id}/relationships`)).data
export const getExerciseSubstitutions = async (id:string) => (await api.get<ExerciseRelationshipResponse[]>(`/exercises/${id}/substitutions`)).data
export const createExerciseRelationship = async (id:string,payload:CreateExerciseRelationshipRequest) => (await api.post<ExerciseRelationshipResponse>(`/exercises/${id}/relationships`,payload)).data
export const deleteExerciseRelationship = async (id:string,relationshipId:string) => api.delete(`/exercises/${id}/relationships/${relationshipId}`)
