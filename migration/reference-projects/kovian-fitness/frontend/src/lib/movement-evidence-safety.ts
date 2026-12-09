import type { MovementEvidence } from './movement-evidence'

export const MOVEMENT_PROGRESSION_GATES = {
  minimumConfidence: 0.75,
  minimumValidSampleRatio: 0.8,
  minimumRepetitions: 2,
  maximumAsymmetryPercent: 15,
} as const

export type MovementEvidenceGate = {
  eligible: boolean
  reason: 'SUFFICIENT_EVIDENCE' | 'LOW_CONFIDENCE' | 'LOW_SAMPLE_QUALITY' | 'INSUFFICIENT_REPETITIONS' | 'EXCESSIVE_ASYMMETRY' | 'MISSING_ROM' | 'INVALID_EVIDENCE'
}

export function gateMovementEvidenceForProgression(evidence: MovementEvidence): MovementEvidenceGate {
  const analysis=evidence?.analysis
  const optionalMetrics = analysis && [
    analysis.romDegrees,
    analysis.asymmetryPercent,
    analysis.averageRepDurationMs,
    analysis.tempoConcentricMs,
    analysis.tempoEccentricMs,
  ]
  if (!evidence
    || evidence.schemaVersion !== 1
    || evidence.source !== 'browser-pose'
    || evidence.privacy?.rawVideoPersisted !== false
    || evidence.privacy?.rawFramesPersisted !== false
    || typeof evidence.exerciseId !== 'string' || !evidence.exerciseId.trim()
    || typeof evidence.exerciseName !== 'string' || !evidence.exerciseName.trim()
    || !Number.isFinite(Date.parse(evidence.capturedAt))
    || !analysis
    || !Number.isFinite(analysis.confidence) || analysis.confidence < 0 || analysis.confidence > 1
    || !Number.isFinite(analysis.validSampleRatio) || analysis.validSampleRatio < 0 || analysis.validSampleRatio > 1
    || !Number.isInteger(analysis.repetitions) || analysis.repetitions < 0
    || !Number.isInteger(analysis.sampleCount) || analysis.sampleCount < 1
    || optionalMetrics?.some(value => value != null && (!Number.isFinite(value) || value < 0))
    || !['LOW', 'FAIR', 'GOOD', 'EXCELLENT'].includes(analysis.quality)) {
    return {eligible:false,reason:'INVALID_EVIDENCE'}
  }
  if(analysis.validSampleRatio < MOVEMENT_PROGRESSION_GATES.minimumValidSampleRatio) return {eligible:false,reason:'LOW_SAMPLE_QUALITY'}
  if(analysis.confidence < MOVEMENT_PROGRESSION_GATES.minimumConfidence || analysis.quality === 'LOW' || analysis.quality === 'FAIR') {
    return {eligible:false,reason:'LOW_CONFIDENCE'}
  }
  if(analysis.repetitions < MOVEMENT_PROGRESSION_GATES.minimumRepetitions) return {eligible:false,reason:'INSUFFICIENT_REPETITIONS'}
  if(analysis.romDegrees == null) return {eligible:false,reason:'MISSING_ROM'}
  if(analysis.asymmetryPercent != null && analysis.asymmetryPercent > MOVEMENT_PROGRESSION_GATES.maximumAsymmetryPercent) {
    return {eligible:false,reason:'EXCESSIVE_ASYMMETRY'}
  }
  return {eligible:true,reason:'SUFFICIENT_EVIDENCE'}
}

export function canUseMovementEvidenceForProgression(evidence: MovementEvidence): boolean {
  return gateMovementEvidenceForProgression(evidence).eligible
}

export function explainMovementEvidenceGate(evidence: MovementEvidence): string {
  const gate=gateMovementEvidenceForProgression(evidence)
  switch(gate.reason){
    case 'SUFFICIENT_EVIDENCE': return 'Evidência suficiente para progressão.'
    case 'LOW_SAMPLE_QUALITY': return 'Amostra insuficiente ou com baixa qualidade.'
    case 'LOW_CONFIDENCE': return 'Confiança da análise abaixo do mínimo seguro.'
    case 'INSUFFICIENT_REPETITIONS': return 'Número de repetições insuficiente para inferência de progressão.'
    case 'MISSING_ROM': return 'Amplitude de movimento não disponível.'
    case 'EXCESSIVE_ASYMMETRY': return 'Assimetria acima do limite definido para progressão automática.'
    case 'INVALID_EVIDENCE': return 'Dados da análise inválidos; progressão automática bloqueada.'
  }
}
