import { describe, expect, it } from 'vitest'
import type { MovementEvidence } from './movement-evidence'
import { gateMovementEvidenceForProgression } from './movement-evidence-safety'

const validEvidence: MovementEvidence = {
  schemaVersion: 1,
  capturedAt: '2026-09-29T12:00:00.000Z',
  exerciseId: 'squat',
  exerciseName: 'Agachamento',
  source: 'browser-pose',
  privacy: { rawVideoPersisted: false, rawFramesPersisted: false },
  analysis: {
    repetitions: 8,
    romDegrees: 90,
    averageRepDurationMs: 2000,
    tempoConcentricMs: 800,
    tempoEccentricMs: 1200,
    asymmetryPercent: 5,
    confidence: 0.9,
    sampleCount: 30,
    validSampleRatio: 0.9,
    quality: 'GOOD',
  },
}

describe('gateMovementEvidenceForProgression', () => {
  it('allows evidence that meets every progression gate', () => {
    expect(gateMovementEvidenceForProgression(validEvidence)).toEqual({
      eligible: true,
      reason: 'SUFFICIENT_EVIDENCE',
    })
  })

  it('blocks malformed metrics instead of treating them as safe', () => {
    const malformed = {
      ...validEvidence,
      analysis: { ...validEvidence.analysis, confidence: Number.NaN },
    } as MovementEvidence
    expect(gateMovementEvidenceForProgression(malformed)).toEqual({
      eligible: false,
      reason: 'INVALID_EVIDENCE',
    })
  })

  it('blocks invalid sample counts and incomplete evidence identity', () => {
    const invalidSamples = {
      ...validEvidence,
      analysis: { ...validEvidence.analysis, sampleCount: 0 },
    } as MovementEvidence
    expect(gateMovementEvidenceForProgression(invalidSamples).reason).toBe('INVALID_EVIDENCE')

    const invalidIdentity = {
      ...validEvidence,
      exerciseId: ' ',
    } as MovementEvidence
    expect(gateMovementEvidenceForProgression(invalidIdentity).reason).toBe('INVALID_EVIDENCE')
  })

  it('blocks invalid repetition counts', () => {
    const malformed = {
      ...validEvidence,
      analysis: { ...validEvidence.analysis, repetitions: 2.5 },
    } as MovementEvidence
    expect(gateMovementEvidenceForProgression(malformed).eligible).toBe(false)
  })
})
