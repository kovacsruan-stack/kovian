import type { MovementAnalysis } from './movement-intelligence'

export const MOVEMENT_EVIDENCE_SCHEMA_VERSION = 1 as const
export const MOVEMENT_EVIDENCE_MARKER = 'KOVIAN_MOVEMENT_EVIDENCE:'

export type MovementEvidence = {
  schemaVersion: typeof MOVEMENT_EVIDENCE_SCHEMA_VERSION
  capturedAt: string
  exerciseId: string
  exerciseName: string
  analysis: MovementAnalysis
  sessionContext?: { executionSessionId?: string; weekNumber?: number; sessionNumber?: number }
  source: 'browser-pose'
  privacy: {
    rawVideoPersisted: false
    rawFramesPersisted: false
  }
}

function isValidIsoTimestamp(value: unknown): value is string {
  if (typeof value !== 'string') return false
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.\d{1,9})?(Z|([+-])(\d{2}):(\d{2}))$/.exec(value)
  if (!match) return false

  const [, yearText, monthText, dayText, hourText, minuteText, secondText, zone, , offsetHourText, offsetMinuteText] = match
  const year = Number(yearText)
  const month = Number(monthText)
  const day = Number(dayText)
  const hour = Number(hourText)
  const minute = Number(minuteText)
  const second = Number(secondText)
  if (month < 1 || month > 12 || hour > 23 || minute > 59 || second > 59) return false

  const calendarDate = new Date(0)
  calendarDate.setUTCHours(0, 0, 0, 0)
  calendarDate.setUTCFullYear(year, month - 1, day)
  if (calendarDate.getUTCFullYear() !== year || calendarDate.getUTCMonth() !== month - 1 || calendarDate.getUTCDate() !== day) return false
  if (zone !== 'Z' && (Number(offsetHourText) > 14 || Number(offsetMinuteText) > 59 || (Number(offsetHourText) === 14 && Number(offsetMinuteText) !== 0))) return false
  return Number.isFinite(Date.parse(value))
}
export function createMovementEvidence(input: {
  exerciseId: string
  exerciseName: string
  analysis: MovementAnalysis
  capturedAt?: string
  sessionContext?: MovementEvidence['sessionContext']
}): MovementEvidence {
  if (typeof input.exerciseId !== 'string' || !input.exerciseId.trim() || typeof input.exerciseName !== 'string' || !input.exerciseName.trim()) throw new Error('Exercise identity is required.')
  const capturedAt=input.capturedAt ?? new Date().toISOString()
  if(!isValidIsoTimestamp(capturedAt)) throw new Error('Movement evidence timestamp must be a valid ISO timestamp.')
  if (!['LOW', 'FAIR', 'GOOD', 'EXCELLENT'].includes(input.analysis.quality)) throw new Error('Movement quality is invalid.')
  if (!Number.isFinite(input.analysis.confidence) || input.analysis.confidence < 0 || input.analysis.confidence > 1) {
    throw new Error('Movement confidence must be between 0 and 1.')
  }
  if(!Number.isFinite(input.analysis.validSampleRatio) || input.analysis.validSampleRatio < 0 || input.analysis.validSampleRatio > 1) throw new Error('Movement sample ratio must be between 0 and 1.')
  if(!Number.isFinite(input.analysis.repetitions) || !Number.isInteger(input.analysis.repetitions) || input.analysis.repetitions < 0) throw new Error('Movement repetitions must be a non-negative integer.')
  if(!Number.isFinite(input.analysis.sampleCount) || !Number.isInteger(input.analysis.sampleCount) || input.analysis.sampleCount < 0) throw new Error('Movement sample count must be a non-negative integer.')
  if(input.analysis.asymmetryPercent != null && (!Number.isFinite(input.analysis.asymmetryPercent) || input.analysis.asymmetryPercent < 0)) throw new Error('Movement asymmetry must be non-negative.')
  for(const metric of [input.analysis.romDegrees,input.analysis.averageRepDurationMs,input.analysis.tempoConcentricMs,input.analysis.tempoEccentricMs]) {
    if(metric != null && (!Number.isFinite(metric) || metric < 0)) throw new Error('Movement timing and ROM metrics must be non-negative.')
  }
  if(input.sessionContext != null && (typeof input.sessionContext !== 'object' || Array.isArray(input.sessionContext))) throw new Error('Movement session context must be an object.')
  if(input.sessionContext?.executionSessionId != null && (typeof input.sessionContext.executionSessionId !== 'string' || !input.sessionContext.executionSessionId.trim())) throw new Error('Execution session identity must be a non-empty string when provided.')
  if(input.sessionContext?.weekNumber != null && (!Number.isInteger(input.sessionContext.weekNumber) || input.sessionContext.weekNumber < 1)) throw new Error('Movement evidence week number must be positive.')
  if(input.sessionContext?.sessionNumber != null && (!Number.isInteger(input.sessionContext.sessionNumber) || input.sessionContext.sessionNumber < 1)) throw new Error('Movement evidence session number must be positive.')
  return {
    schemaVersion: MOVEMENT_EVIDENCE_SCHEMA_VERSION,
    capturedAt,
    exerciseId: input.exerciseId,
    exerciseName: input.exerciseName,
    analysis: { ...input.analysis },
    sessionContext: input.sessionContext,
    source: 'browser-pose',
    privacy: { rawVideoPersisted: false, rawFramesPersisted: false },
  }
}

export function serializeMovementEvidence(evidence: MovementEvidence): string {
  return JSON.stringify(evidence)
}

export function extractMovementEvidence(value: string | null | undefined): MovementEvidence | null {
  if (!value) return null
  const marker=MOVEMENT_EVIDENCE_MARKER
  const index=value.indexOf(marker)
  if(index<0) return null
  return parseMovementEvidence(value.slice(index+marker.length).trim())
}

export function appendMovementEvidence(notes: string | undefined, evidence: MovementEvidence): string {
  const base=notes?.trim() ?? ''
  const marker=MOVEMENT_EVIDENCE_MARKER
  const withoutPrevious=base.split(marker)[0].trim()
  return [withoutPrevious, marker, serializeMovementEvidence(evidence)].filter(Boolean).join(' ')
}

export function parseMovementEvidence(value: string): MovementEvidence | null {
  try {
    const parsed=JSON.parse(value) as MovementEvidence
    const analysis=parsed?.analysis
    if(parsed?.schemaVersion!==MOVEMENT_EVIDENCE_SCHEMA_VERSION || parsed?.source!=='browser-pose' || parsed?.privacy?.rawVideoPersisted!==false || parsed?.privacy?.rawFramesPersisted!==false) return null
    if(typeof parsed.exerciseId!=='string' || !parsed.exerciseId.trim() || typeof parsed.exerciseName!=='string' || !parsed.exerciseName.trim() || !isValidIsoTimestamp(parsed.capturedAt)) return null
    if(!analysis || !Number.isFinite(analysis.repetitions) || !Number.isInteger(analysis.repetitions) || analysis.repetitions<0 || !Number.isFinite(analysis.confidence) || analysis.confidence<0 || analysis.confidence>1 || !Number.isFinite(analysis.validSampleRatio) || analysis.validSampleRatio<0 || analysis.validSampleRatio>1 || !Number.isFinite(analysis.sampleCount) || !Number.isInteger(analysis.sampleCount) || analysis.sampleCount<0) return null
    if(!['LOW','FAIR','GOOD','EXCELLENT'].includes(analysis.quality)) return null
    for(const value of [analysis.romDegrees,analysis.averageRepDurationMs,analysis.tempoConcentricMs,analysis.tempoEccentricMs,analysis.asymmetryPercent]) {
      if(value!=null && (!Number.isFinite(value) || value<0)) return null
    }
    if(parsed.sessionContext != null) {
      if(typeof parsed.sessionContext !== 'object' || Array.isArray(parsed.sessionContext)) return null
      const context=parsed.sessionContext
      if(context.executionSessionId!=null && (typeof context.executionSessionId!=='string' || !context.executionSessionId.trim())) return null
      if(context.weekNumber!=null && (!Number.isInteger(context.weekNumber) || context.weekNumber<1)) return null
      if(context.sessionNumber!=null && (!Number.isInteger(context.sessionNumber) || context.sessionNumber<1)) return null
    }
    return parsed
  } catch {
    return null
  }
}
