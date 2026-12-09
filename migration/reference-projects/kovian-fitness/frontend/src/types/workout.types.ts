import type { ISODateTimeString } from './common.types'
import type { ClientShortResponse, TrainerShortResponse } from './user.types'

export type ClientWorkoutStatus = 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'
export type ProgressionStrategy = 'NONE' | 'ADD_LOAD' | 'ADD_REPS' | 'DOUBLE_PROGRESSION' | 'PERCENT_LOAD' | 'RPE_AUTOREGULATION'
export type DifficultyLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT'
export type ExerciseCategory = 'STRENGTH' | 'CARDIO' | 'FLEXIBILITY' | 'BALANCE' | 'PLYOMETRIC' | 'OLYMPIC_LIFTING' | 'POWERLIFTING' | 'CALISTHENICS' | 'STRETCHING' | 'YOGA' | 'PILATES'
export type MuscleGroup = 'CHEST' | 'BACK' | 'SHOULDERS' | 'BICEPS' | 'TRICEPS' | 'FOREARMS' | 'CORE' | 'ABS' | 'OBLIQUES' | 'LOWER_BACK' | 'QUADS' | 'HAMSTRINGS' | 'GLUTES' | 'CALVES' | 'FULL_BODY'
export type TrainingTechnique = 'NONE' | 'DROP_SET' | 'REST_PAUSE' | 'CLUSTER' | 'SUPERSET' | 'TRI_SET' | 'GIANT_SET' | 'MYO_REPS' | 'AMRAP' | 'EMOM' | 'CIRCUIT' | 'TEMPO' | 'ISOMETRIC'
export type WorkoutPlanNodeType = 'MESOCYCLE' | 'WEEK' | 'SESSION'
export type TrainingStatus = 'SCHEDULED' | 'CANCELLED' | 'COMPLETED'
export type TrainingType = 'GROUP' | 'PERSONAL'
export type WaitlistStatus = 'WAITING' | 'PROMOTED' | 'CANCELLED' | 'EXPIRED'
export type ProgressionSuggestionStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'APPLIED' | 'EXPIRED'

export interface CreateWorkoutPlanRequest { name: string; description: string; difficultyLevel: DifficultyLevel; durationWeeks: number; sessionsPerWeek: number }
export type UpdateWorkoutPlanRequest = Partial<CreateWorkoutPlanRequest>
export interface WorkoutExerciseDetailsRequest { exerciseId: string; structureNodeId?: string; dayNumber: number; orderIndex: number; sets?: number; reps?: number; minReps?: number; maxReps?: number; durationSeconds?: number; restSeconds?: number; targetLoadKg?: number; targetRpe?: number; targetRir?: number; tempo?: string; technique?: TrainingTechnique; progressionStrategy?: ProgressionStrategy; progressionValue?: number; notes?: string }
export type AddExerciseToPlanRequest = WorkoutExerciseDetailsRequest
export interface AssignWorkoutPlanRequest { clientId: string; startDate: ISODateTimeString }
export interface ReorderWorkoutPlanExerciseItem { planExerciseId: string; orderIndex: number }
export interface ReorderWorkoutPlanExerciseRequest { day?: number; structureNodeId?: string; exercises: ReorderWorkoutPlanExerciseItem[] }
export interface UpdatePlanExerciseRequest { sets?: number; reps?: number; minReps?: number; maxReps?: number; durationSeconds?: number; restSeconds?: number; targetLoadKg?: number; targetRpe?: number; targetRir?: number; tempo?: string; technique?: TrainingTechnique; progressionStrategy?: ProgressionStrategy; progressionValue?: number; notes?: string }
export interface CreateWorkoutPlanNodeRequest { nodeType: WorkoutPlanNodeType; parentId?: string; name: string; description?: string; orderIndex: number; weekNumber?: number; sessionNumber?: number }
export interface ReorderWorkoutPlanNodeItem { nodeId: string; orderIndex: number }
export interface ReorderWorkoutPlanNodeRequest { parentId?: string | null; nodes: ReorderWorkoutPlanNodeItem[] }
export interface WorkoutPlanNodeResponse { id: string; workoutPlanId: string; parentId: string | null; nodeType: WorkoutPlanNodeType; name: string; description: string | null; orderIndex: number; weekNumber: number | null; sessionNumber: number | null; children: WorkoutPlanNodeResponse[] }
export interface MovementEvidencePayload { schemaVersion: 1; capturedAt: ISODateTimeString; exerciseId: string; exerciseName: string; analysis: { repetitions:number; romDegrees:number|null; averageRepDurationMs:number|null; tempoConcentricMs:number|null; tempoEccentricMs:number|null; asymmetryPercent:number|null; confidence:number; sampleCount:number; validSampleRatio:number; quality:'LOW'|'FAIR'|'GOOD'|'EXCELLENT' }; sessionContext?: { executionSessionId?: string; weekNumber?: number; sessionNumber?: number }; source:'browser-pose'; privacy:{rawVideoPersisted:false;rawFramesPersisted:false} }
export interface LogWorkoutRequest { exerciseId: string; workoutPlanExerciseId?: string; clientWorkoutPlanId: string; executionSessionId?: string; setsCompleted?: number; repsCompleted?: number; weightUsed?: number; durationSeconds?: number; difficultRating?: number; notes?: string; movementEvidence?: MovementEvidencePayload; sets?: CreateWorkoutLogSetRequest[] }
export interface UpdateLogWorkoutRequest { setsCompleted?: number; repsCompleted?: number; weightUsed?: number; durationSeconds?: number; difficultRating?: number; notes?: string }
export interface CreateWorkoutLogSetRequest { setNumber: number; repsCompleted?: number; weightUsed?: number; durationSeconds?: number; rpe?: number; rir?: number; notes?: string }
export interface WorkoutLogSetResponse { id: string; workoutLogId: string; setNumber: number; repsCompleted: number | null; weightUsed: number | null; durationSeconds: number | null; rpe: number | null; rir: number | null; notes: string | null }
export interface WorkoutPerformanceHistoryResponse { log: WorkoutLogResponse; sets: WorkoutLogSetResponse[] }
export interface CreateExerciseRequest { name: string; description: string; category: ExerciseCategory; primaryMuscleGroup: MuscleGroup; secondaryMuscleGroups: MuscleGroup[]; videoUrl?: string; imageUrl?: string; instructions?: string; movementPattern?: string; exerciseType?: string; unilateral?: boolean; contraindications?: string; coachingCues?: string; aiMetadata?: string }
export type UpdateExerciseRequest = Partial<CreateExerciseRequest>
export interface CreateTrainingSessionRequest { type: TrainingType; startTime: ISODateTimeString; endTime: ISODateTimeString; maxParticipants: number }
export interface UpdateTrainingSessionRequest { startTime?: ISODateTimeString; endTime?: ISODateTimeString; maxParticipants?: number }
export interface CheckInTrainingSessionRequest { clientId: string }
export interface ExerciseShortResponse { exerciseId: string; name: string; category: ExerciseCategory; primaryMuscleGroup: MuscleGroup; imageUrl: string | null }
export interface ExerciseResponse { id: string; name: string; originalName?: string | null; description: string; category: ExerciseCategory; primaryMuscleGroup: MuscleGroup; secondaryMuscleGroups: MuscleGroup[]; videoUrl: string | null; imageUrl: string | null; instructions: string | null; externalSource: string | null; externalId: string | null; sourceLicense: string | null; mediaType: string | null; mediaAttribution: string | null; equipment: string | null; difficulty: string | null; movementPattern?: string | null; exerciseType?: string | null; unilateral?: boolean; contraindications?: string | null; coachingCues?: string | null; aiMetadata?: string | null; active: boolean; createdAt: ISODateTimeString }
export interface WorkoutPlanShortResponse { id: string; name: string; difficultyLevel: DifficultyLevel; durationWeeks: number; sessionsPerWeek: number; trainer: TrainerShortResponse }
export interface WorkoutPlanExerciseResponse { id: string; exercise: ExerciseShortResponse; structureNodeId: string | null; dayNumber: number; orderIndex: number; sets: number | null; reps: number | null; minReps: number | null; maxReps: number | null; durationSeconds: number | null; restSeconds: number | null; targetLoadKg: number | null; targetRpe: number | null; targetRir: number | null; tempo: string | null; technique: TrainingTechnique; progressionStrategy: ProgressionStrategy; progressionValue: number | null; notes: string | null }
export interface ExerciseMediaResponse { id:string; mediaType:'VIDEO'|'IMAGE'; title:string|null; sortOrder:number; primary:boolean; url:string|null }
export interface EffectiveWorkoutPlanExerciseResponse { media: ExerciseMediaResponse[]; basePrescription: WorkoutPlanExerciseResponse; weekNumber: number; progressionApplied: boolean; progressionRuleId: string | null; effectiveSets: number | null; effectiveReps: number | null; effectiveMinReps: number | null; effectiveMaxReps: number | null; effectiveDurationSeconds: number | null; effectiveRestSeconds: number | null; effectiveTargetLoadKg: number | null; effectiveTargetRpe: number | null; effectiveTargetRir: number | null; effectiveProgressionValue: number | null; effectiveProgressionStrategy: ProgressionStrategy; effectiveNotes: string | null }
export interface WorkoutPlanResponse { id: string; name: string; description: string; difficultyLevel: DifficultyLevel; durationWeeks: number; sessionsPerWeek: number; active: boolean; trainer: TrainerShortResponse; exercises: WorkoutPlanExerciseResponse[]; createdAt: ISODateTimeString }
export interface ClientWorkoutPlanResponse { id: string; workoutPlan: WorkoutPlanShortResponse; assignedDate: ISODateTimeString; startDate: ISODateTimeString | null; endDate: ISODateTimeString | null; status: ClientWorkoutStatus; completionPercentage: number | null; totalWorkouts: number | null; completedWorkouts: number | null }
export interface ProgramQueueResponse { current: ClientWorkoutPlanResponse | null; upcoming: ClientWorkoutPlanResponse[]; history: ClientWorkoutPlanResponse[] }
export interface MovementEvidenceResponse { id:string; workoutLogId:string; exerciseId:string; schemaVersion:1; capturedAt:ISODateTimeString; repetitions:number; romDegrees:number|null; averageRepDurationMs:number|null; tempoConcentricMs:number|null; tempoEccentricMs:number|null; asymmetryPercent:number|null; confidence:number; sampleCount:number; validSampleRatio:number; quality:'LOW'|'FAIR'|'GOOD'|'EXCELLENT'; source:'browser-pose'; rawVideoPersisted:false; rawFramesPersisted:false; weekNumber:number|null; sessionNumber:number|null }
export interface WorkoutLogResponse { id: string; exercise: ExerciseShortResponse; workoutPlanExerciseId: string | null; workoutDate: ISODateTimeString; setsCompleted: number | null; repsCompleted: number | null; weightUsed: number | null; durationSeconds: number | null; difficultyRating: number | null; notes: string | null; movementEvidence?: MovementEvidenceResponse | null }
export interface SessionShortResponse { sessionId: string; sessionStartTime: ISODateTimeString; sessionEndTime: ISODateTimeString }
export interface TrainingSessionResponse { id: string; type: TrainingType; status: TrainingStatus; startTime: ISODateTimeString; endTime: ISODateTimeString; maxParticipants: number; currentParticipants: number; trainer: TrainerShortResponse }
export interface CheckInResponse { success: boolean; clientId: string; sessionId: string; checkInTime: ISODateTimeString; message: string }
export interface AttendanceResponse { id: string; checkInTime: ISODateTimeString; session: SessionShortResponse; trainer: TrainerShortResponse }
export interface AttendanceSessionResponse { id: string; checkInTime: ISODateTimeString; client: ClientShortResponse }
export interface WaitlistResponse { id: string; sessionId: string; position: number; status: WaitlistStatus; joinedAt: ISODateTimeString; client: ClientShortResponse; estimatedWait: string; message: string }

export interface ProgressionAnalysisRequest { workoutPlanExerciseId: string; assignmentId: string; sessionsLimit?: number }
export interface ProgressionAnalysisResponse { workoutPlanExerciseId: string; assignmentId: string; strategy: ProgressionStrategy; eligible: boolean; sessionsAnalyzed: number; setsAnalyzed: number; targetLoadKg: number | null; targetMinReps: number | null; targetMaxReps: number | null; latestAverageLoadKg: number | null; latestAverageReps: number | null; latestAverageRpe: number | null; latestAverageRir: number | null; oldestAverageLoadKg: number | null; oldestAverageReps: number | null; latestVolumeKg: number | null; oldestVolumeKg: number | null; loadChangePercent: number | null; volumeChangePercent: number | null; performanceTrend: 'UP' | 'DOWN' | 'STABLE' | 'INSUFFICIENT_DATA'; suggestedLoadKg: number | null; suggestedReps: number | null; action: string; reason: string }
export interface ProgressionSuggestionResponse { id: string; workoutPlanExerciseId: string; assignmentId: string; strategy: ProgressionStrategy; status: ProgressionSuggestionStatus; suggestedLoadKg: number | null; suggestedReps: number | null; action: string; reason: string; reviewerUserId: string | null; reviewedAt: ISODateTimeString | null; appliedAt: ISODateTimeString | null; reviewNote: string | null }
export interface ProgressionSuggestionReviewRequest { approve: boolean; note?: string }

export interface PerformanceSessionPointResponse { date: ISODateTimeString; sets: number; reps: number; volumeKg: number | null; averageLoadKg: number | null; averageRpe: number | null; averageRir: number | null; estimatedOneRepMaxKg: number | null }
export interface ExercisePerformanceResponse { assignmentId: string; exerciseId: string; exerciseName: string | null; sessionsAnalyzed: number; setsAnalyzed: number; repsAnalyzed: number; totalVolumeKg: number | null; averageLoadKg: number | null; averageRpe: number | null; averageRir: number | null; bestLoadKg: number | null; bestReps: number | null; bestVolumeKg: number | null; bestEstimatedOneRepMaxKg: number | null; latestVolumeKg: number | null; previousVolumeKg: number | null; loadChangePercent: number | null; volumeChangePercent: number | null; performanceTrend: 'UP' | 'DOWN' | 'STABLE' | 'INSUFFICIENT_DATA'; sessions: PerformanceSessionPointResponse[] }

export type WorkoutExecutionStatus = 'ACTIVE' | 'PAUSED' | 'COMPLETED' | 'ABANDONED'
export interface WorkoutExecutionSessionResponse { id:string; assignmentId:string; planName:string; weekNumber:number; sessionNumber:number; status:WorkoutExecutionStatus; startedAt:string; pausedAt:string|null; completedAt:string|null; elapsedSeconds:number; lastHeartbeatAt:string|null; feedbackRating:number|null; feedbackNote:string|null }
export interface StartWorkoutExecutionRequest { assignmentId:string; weekNumber:number; sessionNumber:number }
export interface WorkoutExecutionHeartbeatRequest { elapsedSeconds:number }
export interface CompleteWorkoutExecutionRequest { elapsedSeconds:number; feedbackRating?:number; feedbackNote?:string }

export interface WorkoutExecutionSummaryResponse {
  executionId:string
  assignmentId:string
  planName:string
  weekNumber:number
  sessionNumber:number
  status:WorkoutExecutionStatus
  prescribedExercises:number
  completedExercises:number
  completedSets:number
  totalReps:number
  totalVolumeKg:number
  previousTotalVolumeKg:number|null
  volumeChangePercent:number|null
  averageRpe:number|null
  sessionAdherencePercent:number
  feedbackRating:number|null
  feedbackNote:string|null
  completedAt:string|null
}
