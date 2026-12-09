import { describe, expect, it } from 'vitest'
import { parseMovementEvidence } from './movement-evidence'

const validEvidence = {
  schemaVersion: 1,
  capturedAt: '2026-09-29T12:00:00.000Z',
  exerciseId: 'squat',
  exerciseName: 'Agachamento',
  analysis: {
    repetitions: 3,
    confidence: 0.9,
    validSampleRatio: 0.9,
    sampleCount: 30,
    quality: 'GOOD',
    romDegrees: 90,
    averageRepDurationMs: 2000,
    tempoConcentricMs: 800,
    tempoEccentricMs: 1200,
    asymmetryPercent: 5,
  },
  source: 'browser-pose',
  privacy: { rawVideoPersisted: false, rawFramesPersisted: false },
}

describe('parseMovementEvidence', () => {
  it('accepts valid movement evidence', () => {
    expect(parseMovementEvidence(JSON.stringify(validEvidence))).toEqual(validEvidence)
  })

  it('rejects impossible calendar timestamps', () => {
    expect(parseMovementEvidence(JSON.stringify({ ...validEvidence, capturedAt: '2026-02-30T12:00:00.000Z' }))).toBeNull()
  })

  it('rejects out-of-range clock times and timezone offsets', () => {
    expect(parseMovementEvidence(JSON.stringify({ ...validEvidence, capturedAt: '2026-09-29T25:00:00.000Z' }))).toBeNull()
    expect(parseMovementEvidence(JSON.stringify({ ...validEvidence, capturedAt: '2026-09-29T12:00:00.000+01:75' }))).toBeNull()
  })

  it('rejects timezone offsets beyond the ISO maximum', () => {
    expect(parseMovementEvidence(JSON.stringify({
      ...validEvidence,
      capturedAt: '2026-09-29T12:00:00.000+14:30',
    }))).toBeNull()
    expect(parseMovementEvidence(JSON.stringify({
      ...validEvidence,
      capturedAt: '2026-09-29T12:00:00.000+14:00',
    }))).toEqual({ ...validEvidence, capturedAt: '2026-09-29T12:00:00.000+14:00' })
  })

  it('rejects invalid movement quality labels', () => {
    expect(parseMovementEvidence(JSON.stringify({ ...validEvidence, analysis: { ...validEvidence.analysis, quality: 'UNKNOWN' } }))).toBeNull()
  })

  it('rejects fractional repetition counts', () => {
    expect(parseMovementEvidence(JSON.stringify({
      ...validEvidence,
      analysis: { ...validEvidence.analysis, repetitions: 2.5 },
    }))).toBeNull()
  })

  it('rejects malformed execution session identity safely', () => {
    expect(parseMovementEvidence(JSON.stringify({
      ...validEvidence,
      sessionContext: { executionSessionId: 42 },
    }))).toBeNull()
  })
  it('rejects malformed session context containers', () => {
    expect(parseMovementEvidence(JSON.stringify({
      ...validEvidence,
      sessionContext: 'not-an-object',
    }))).toBeNull()
  })

})