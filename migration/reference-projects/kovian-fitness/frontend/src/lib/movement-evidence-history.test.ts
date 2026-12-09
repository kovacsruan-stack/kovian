import { describe, expect, it } from 'vitest'
import type { MovementEvidenceHistoryPoint } from './movement-evidence-history'
import {
  deduplicateMovementEvidence,
  latestMovementEvidence,
  summarizeMovementEvidence,
} from './movement-evidence-history'

const point = (overrides: Partial<MovementEvidenceHistoryPoint> = {}): MovementEvidenceHistoryPoint => ({
  capturedAt: '2026-09-29T10:00:00.000Z',
  exerciseId: 'squat',
  repetitions: 8,
  romDegrees: 90,
  asymmetryPercent: 5,
  confidence: 0.9,
  validSampleRatio: 0.9,
  quality: 'GOOD',
  progressionEligible: true,
  ...overrides,
})

describe('movement evidence history', () => {
  it('deduplicates by exercise and timestamp while preserving chronological order', () => {
    const earlier = point({ capturedAt: '2026-09-28T10:00:00.000Z' })
    const later = point({ capturedAt: '2026-09-29T10:00:00.000Z' })
    expect(deduplicateMovementEvidence([later, earlier, later])).toEqual([earlier, later])
  })

  it('orders equivalent ISO timestamps by their actual instant', () => {
    const later = point({ capturedAt: '2026-09-29T12:00:00+02:00' })
    const earlier = point({ capturedAt: '2026-09-29T09:30:00Z' })
    const sameInstant = point({ capturedAt: '2026-09-29T11:30:00+02:00' })
    expect(deduplicateMovementEvidence([later, sameInstant, earlier])).toEqual([sameInstant, later])
  })

  it('ignores malformed points when selecting the latest evidence', () => {
    const valid = point()
    const invalid = point({ capturedAt: 'not-a-date', confidence: Number.NaN })
    expect(latestMovementEvidence([valid, invalid])).toEqual(valid)
  })

  it('summarizes points in chronological order regardless of input order', () => {
    const earlier = point({ capturedAt: '2026-09-28T10:00:00.000Z', confidence: 0.7 })
    const later = point({ capturedAt: '2026-09-29T10:00:00.000Z', confidence: 0.95 })
    const summary = summarizeMovementEvidence([later, earlier])
    expect(summary.latest).toEqual(later)
    expect(summary.trend).toBe('IMPROVING')
  })

  it('ignores null entries supplied by untrusted runtime data', () => {
    expect(latestMovementEvidence([null as never, point()])).toEqual(point())
    expect(summarizeMovementEvidence(null as never)).toMatchObject({
      samples: 0,
      latest: null,
      trend: 'INSUFFICIENT_DATA',
    })
  })

  it('rejects impossible calendar dates and invalid timezone offsets', () => {
    const impossibleDate = point({ capturedAt: '2026-02-30T10:00:00Z' })
    const impossibleOffset = point({ capturedAt: '2026-09-29T10:00:00+15:00' })
    expect(latestMovementEvidence([impossibleDate, impossibleOffset])).toBeNull()
  })

  it('returns an empty summary when every point is invalid', () => {
    expect(summarizeMovementEvidence([point({ confidence: Number.POSITIVE_INFINITY })])).toMatchObject({
      samples: 0,
      latest: null,
      trend: 'INSUFFICIENT_DATA',
    })
  })
})
