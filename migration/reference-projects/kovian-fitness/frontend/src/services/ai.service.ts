import api from './api'

export interface AIInsightResponse {
  type: string
  title: string
  content: string
  model: string
  generatedByAI: boolean
  reviewId?: string | null
  reviewStatus?: string | null
}

export interface AIMessageDraftRequest {
  purpose?: string
  tone?: string
}

export const getDailyAISummary = async (): Promise<AIInsightResponse> =>
  (await api.get<AIInsightResponse>('/ai/daily-summary')).data

export const getStudentAIInsight = async (clientId: string): Promise<AIInsightResponse> =>
  (await api.get<AIInsightResponse>(`/ai/students/${clientId}/insight`)).data

export const generateStudentAIMessageDraft = async (
  clientId: string,
  request: AIMessageDraftRequest,
): Promise<AIInsightResponse> =>
  (await api.post<AIInsightResponse>(`/ai/students/${clientId}/message-draft`, request)).data

export interface AIWorkoutGenerationRequest {
  clientId?: string
  goal: string
  level: string
  sessionsPerWeek: number
  durationWeeks: number
  equipment?: string
  constraints?: string
  preferences?: string
}

export const generateAIWorkout = async (request: AIWorkoutGenerationRequest): Promise<AIInsightResponse> =>
  (await api.post<AIInsightResponse>('/ai/workouts/generate', request)).data

export const getStudentAIPerformanceSummary = async (clientId: string): Promise<AIInsightResponse> =>
  (await api.get<AIInsightResponse>(`/ai/students/${clientId}/performance-summary`)).data

export const getStudentAIRecommendationSignals = async (clientId: string): Promise<Array<{type:string;title:string;reason:string;requiresHumanReview:boolean}>> =>
  (await api.get(`/ai/students/${clientId}/recommendations/signals`)).data

export const generateStudentAIRecommendations = async (clientId: string, focus?: string): Promise<AIInsightResponse> =>
  (await api.post(`/ai/students/${clientId}/recommendations/generate`, null, { params: focus ? { focus } : undefined })).data

export interface AIRecommendationReview {
  id:string
  clientId:string
  recommendationType:string
  title:string
  content:string
  evidenceContext?:string|null
  sourceGenerationId?:string|null
  status:string
  reviewerUserId?:string|null
  reviewerNote?:string|null
  reviewedDate?:string|null
  publicationId?:string|null
  publishedBy?:string|null
  publishedDate?:string|null
  createdDate:string
}

export interface AIProgramSafetySnapshot {
  id:string
  reviewId:string
  clientId:string
  userId:string
  phase:string
  decisionType:string
  blocked:boolean
  referralRequired:boolean
  criticalOrStop:boolean
  matchedRuleCount:number
  condition?:string|null
  population?:string|null
  age?:number|null
  recommendationHash:string
  safetyHash?:string|null
  auditContext:string
  createdDate:string
}

export interface AIProgramSafetyResponse {
  reviewId:string
  snapshots:AIProgramSafetySnapshot[]
}

export interface AIPublishedProgramResponse {
  published:boolean
  reviewId:string
  workoutPlanId:string
  active:boolean
  message:string
}

export interface AIActionRegistryItem {
  id:string
  recommendationReviewId:string
  clientId:string
  actionType:string
  actionPayload:string
  preview?:string|null
  status:string
  requestedBy:string
  approvedBy?:string|null
  executedBy?:string|null
  createdDate:string
  approvedDate?:string|null
  executedDate?:string|null
  rolledBackDate?:string|null
  errorMessage?:string|null
}

export const getStudentAIRecommendationReviews = async (clientId:string,status?:string):Promise<AIRecommendationReview[]> =>
  (await api.get(`/ai/students/${clientId}/recommendations/review`,{params:status?{status}:undefined})).data

export const reviewStudentAIRecommendation = async (
  clientId:string,
  reviewId:string,
  status:string,
  note?:string,
):Promise<AIRecommendationReview> =>
  (await api.patch(`/ai/students/${clientId}/recommendations/review/${reviewId}`,{status,note})).data

export const getAIProgramSafetySnapshot = async (reviewId:string):Promise<AIProgramSafetyResponse> =>
  (await api.get<AIProgramSafetyResponse>(`/ai/programs/${reviewId}/safety`)).data

export const publishAIProgram = async (reviewId:string):Promise<AIPublishedProgramResponse> =>
  (await api.post<AIPublishedProgramResponse>(`/ai/programs/${reviewId}/publish`)).data


export interface AIProgramGovernanceEvent {
  id:string
  planId:string
  reviewId:string
  clientId:string
  userId:string
  eventType:string
  authorized:boolean
  reason?:string|null
  safetyHash?:string|null
  recommendationHash?:string|null
  planHash?:string|null
  createdDate:string
}

export const getAIProgramGovernanceTimeline = async (planId:string):Promise<AIProgramGovernanceEvent[]> =>
  (await api.get<AIProgramGovernanceEvent[]>(`/workout-plans/${planId}/ai-governance`)).data

export const createStudentAIActionPreview = async (clientId:string,payload:{reviewId:string;actionType:string;payload:string;preview?:string}):Promise<AIActionRegistryItem> =>
  (await api.post(`/ai/students/${clientId}/actions/preview`,payload)).data

export const getStudentAIActionsRegistry = async (clientId:string,status?:string):Promise<AIActionRegistryItem[]> =>
  (await api.get(`/ai/students/${clientId}/actions`,{params:status?{status}:undefined})).data

export const executeStudentAIActionRegistry = async (clientId:string,actionId:string):Promise<AIActionRegistryItem> =>
  (await api.post(`/ai/students/${clientId}/actions/${actionId}/execute`)).data

export interface AIActionAuditSnapshot {
  id:string
  actionId:string
  clientId:string
  phase:string
  entityType:string
  entityId:string
  beforeState?:string|null
  afterState?:string|null
  changedFields?:string|null
  createdBy:string
  createdDate:string
}

export const getStudentAIActionAudit = async (clientId:string,actionId:string):Promise<AIActionAuditSnapshot[]> =>
  (await api.get(`/ai/students/${clientId}/actions/${actionId}/audit`)).data

export const rollbackStudentAIAction = async (clientId:string,actionId:string):Promise<AIActionRegistryItem> =>
  (await api.post(`/ai/students/${clientId}/actions/${actionId}/rollback`)).data

export interface AIActionCatalog {
  actionTypes: Array<{type:string;label:string;domain:string}>
  workoutItems: Array<{id:string;source_exercise_id:string;source_exercise_name:string;workout_plan_id:string;workout_plan_name:string}>
  exercises: Array<{id:string;name:string}>
  mealItems: Array<{id:string;source_food_id:string;source_food_name:string;meal_plan_id:string;plan_date:string}>
  foods: Array<{id:string;name:string}>
}

export const getStudentAIActionCatalog = async (clientId:string):Promise<AIActionCatalog> =>
  (await api.get(`/ai/students/${clientId}/actions/catalog`)).data


export interface KnowledgeRetrievalRequest {
  query: string
  concepts?: string[]
  evidenceLevels?: string[]
  sourceTypes?: string[]
  context?: string
  maxResults?: number
}

export interface KnowledgeRetrievalResult {
  chunkId: string
  content: string
  chunkIndex: number
  pageStart?: number | null
  pageEnd?: number | null
  concept?: string | null
  evidenceLevel?: string | null
  applicability?: string | null
  limitations?: string | null
  citationText?: string | null
  score: number
  matchedTerms: string[]
  provenance: {
    sourceId: string
    sourceTitle: string
    sourceType: string
    authors?: string | null
    publicationYear?: number | null
    publisher?: string | null
    externalUrl?: string | null
    license?: string | null
    documentId: string
    documentTitle: string
    documentType?: string | null
    documentVersion?: string | null
    documentStatus: string
  }
}

export interface KnowledgeRetrievalResponse {
  query: string
  limit: number
  candidateCount: number
  results: KnowledgeRetrievalResult[]
}

export const retrieveApprovedKnowledge = async (
  request: KnowledgeRetrievalRequest,
): Promise<KnowledgeRetrievalResponse> =>
  (await api.post<KnowledgeRetrievalResponse>('/knowledge/retrieval', request)).data
