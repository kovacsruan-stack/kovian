import type { MovementEvidence } from './movement-evidence'
import { extractMovementEvidence } from './movement-evidence'
import { gateMovementEvidenceForProgression } from './movement-evidence-safety'

export type MovementEvidenceHistoryPoint = {
  capturedAt: string
  exerciseId: string
  repetitions: number
  romDegrees: number | null
  asymmetryPercent: number | null
  confidence: number
  validSampleRatio: number
  quality: 'LOW' | 'FAIR' | 'GOOD' | 'EXCELLENT'
  progressionEligible: boolean
}

function isValidTimestamp(value: string): boolean {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.(\d{1,9}))?(Z|[+-]\d{2}:\d{2})$/.exec(value)
  if (!match) return false
  const [, year, month, day, hour, minute, second, , zone] = match
  const y = Number(year)
  const m = Number(month)
  const d = Number(day)
  const h = Number(hour)
  const min = Number(minute)
  const sec = Number(second)
  const date = new Date(Date.UTC(y, m - 1, d))
  if (date.getUTCFullYear() !== y || date.getUTCMonth() !== m - 1 || date.getUTCDate() !== d) return false
  if (h > 23 || min > 59 || sec > 59) return false
  if (zone !== 'Z') {
    const offset = /([+-])(\d{2}):(\d{2})$/.exec(zone)
    if (!offset) return false
    const offsetHours = Number(offset[2])
    const offsetMinutes = Number(offset[3])
    if (offsetHours > 14 || offsetMinutes > 59 || (offsetHours === 14 && offsetMinutes !== 0)) return false
  }
  return Number.isFinite(Date.parse(value))
}

function isValidHistoryPoint(point: MovementEvidenceHistoryPoint): boolean {
  if (!point || typeof point !== 'object') return false
  return typeof point.exerciseId === 'string'
    && Boolean(point.exerciseId.trim())
    && typeof point.capturedAt === 'string'
    && isValidTimestamp(point.capturedAt)
    && Number.isInteger(point.repetitions)
    && point.repetitions >= 0
    && Number.isFinite(point.confidence)
    && point.confidence >= 0
    && point.confidence <= 1
    && Number.isFinite(point.validSampleRatio)
    && point.validSampleRatio >= 0
    && point.validSampleRatio <= 1
    && (point.romDegrees == null || (Number.isFinite(point.romDegrees) && point.romDegrees >= 0))
    && (point.asymmetryPercent == null || (Number.isFinite(point.asymmetryPercent) && point.asymmetryPercent >= 0))
    && ['LOW', 'FAIR', 'GOOD', 'EXCELLENT'].includes(point.quality)
    && typeof point.progressionEligible === 'boolean'
}

function validChronologicalPoints(points: MovementEvidenceHistoryPoint[]): MovementEvidenceHistoryPoint[] {
  return (Array.isArray(points) ? points : []).filter(isValidHistoryPoint).slice().sort((a, b) => Date.parse(a.capturedAt) - Date.parse(b.capturedAt))
}

export function filterMovementEvidenceByExercise(points: MovementEvidenceHistoryPoint[], exerciseId: string): MovementEvidenceHistoryPoint[] {
  const normalizedId=typeof exerciseId === 'string' ? exerciseId.trim() : ''
  return normalizedId ? validChronologicalPoints(points).filter(point=>point.exerciseId===normalizedId) : []
}

export function deduplicateMovementEvidence(points: MovementEvidenceHistoryPoint[]): MovementEvidenceHistoryPoint[] {
  const seen=new Set<string>()
  return validChronologicalPoints(points).filter(point=>{
    const key=[point.exerciseId,Date.parse(point.capturedAt)].join('|')
    if(seen.has(key)) return false
    seen.add(key)
    return true
  })
}

export function latestMovementEvidence(points: MovementEvidenceHistoryPoint[]): MovementEvidenceHistoryPoint | null {
  const ordered=validChronologicalPoints(points)
  return ordered.length ? ordered[ordered.length-1] : null
}

export type MovementEvidenceHistorySummary = {
  samples: number
  averageConfidence: number | null
  averageRomDegrees: number | null
  averageAsymmetryPercent: number | null
  latest: MovementEvidenceHistoryPoint | null
  trend: 'IMPROVING' | 'STABLE' | 'DECLINING' | 'INSUFFICIENT_DATA'
}

export function movementEvidenceResponseToHistoryPoint(evidence: {
  capturedAt: string
  exerciseId: string
  repetitions: number
  romDegrees: number | null
  asymmetryPercent: number | null
  confidence: number
  validSampleRatio: number
  quality: 'LOW' | 'FAIR' | 'GOOD' | 'EXCELLENT'
  progressionEligible: boolean
}): MovementEvidenceHistoryPoint {
  const point: MovementEvidenceHistoryPoint = {
    capturedAt: evidence.capturedAt,
    exerciseId: evidence.exerciseId,
    repetitions: evidence.repetitions,
    romDegrees: evidence.romDegrees,
    asymmetryPercent: evidence.asymmetryPercent,
    confidence: evidence.confidence,
    validSampleRatio: evidence.validSampleRatio,
    quality: evidence.quality,
    progressionEligible: evidence.progressionEligible,
  }
  return point
}

export function movementEvidenceHistory(logs: Array<{ notes?: string | null }>): MovementEvidenceHistoryPoint[] {
  const points = (Array.isArray(logs) ? logs : [])
    .map(log=>extractMovementEvidence(log?.notes))
    .filter((e): e is MovementEvidence=>Boolean(e))
    .map(e=>({
      capturedAt:e.capturedAt,
      exerciseId:e.exerciseId,
      repetitions:e.analysis.repetitions,
      romDegrees:e.analysis.romDegrees,
      asymmetryPercent:e.analysis.asymmetryPercent,
      confidence:e.analysis.confidence,
      validSampleRatio:e.analysis.validSampleRatio,
      quality:e.analysis.quality,
      progressionEligible:gateMovementEvidenceForProgression(e).eligible,
    }))
    .sort((a,b)=>a.capturedAt.localeCompare(b.capturedAt))
  return deduplicateMovementEvidence(points)
}

export function summarizeMovementEvidence(points: MovementEvidenceHistoryPoint[]): MovementEvidenceHistorySummary {
  points=Array.isArray(points) ? validChronologicalPoints(points) : []
  if(!points.length) return {samples:0,averageConfidence:null,averageRomDegrees:null,averageAsymmetryPercent:null,latest:null,trend:'INSUFFICIENT_DATA'}
  const average=(values:number[])=>values.length?values.reduce((a,b)=>a+b,0)/values.length:null
  const confidence=average(points.map(p=>p.confidence))
  const rom=average(points.map(p=>p.romDegrees).filter((v):v is number=>v!=null))
  const asymmetry=average(points.map(p=>p.asymmetryPercent).filter((v):v is number=>v!=null))
  if(points.length<2) return {samples:points.length,averageConfidence:confidence,averageRomDegrees:rom,averageAsymmetryPercent:asymmetry,latest:points.at(-1)??null,trend:'INSUFFICIENT_DATA'}
  const first=points[0]
  const last=points.at(-1)!
  const score=(point:MovementEvidenceHistoryPoint)=>point.confidence + point.validSampleRatio*0.25 - (point.asymmetryPercent??0)/100*0.25 + (point.progressionEligible?0.1:0)
  const firstScore=score(first)
  const lastScore=score(last)
  const delta=lastScore-firstScore
  return {samples:points.length,averageConfidence:confidence,averageRomDegrees:rom,averageAsymmetryPercent:asymmetry,latest:last,trend:delta>0.05?'IMPROVING':delta<-0.05?'DECLINING':'STABLE'}
}
