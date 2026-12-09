import { describe, expect, it } from 'vitest'
import { analyzeMovement, calculateRange, countRepetitions } from './movement-intelligence'

describe('calculateRange', () => {
  it('handles large inputs without spreading into function arguments', () => {
    expect(calculateRange(Array.from({ length: 200_000 }, (_, index) => index))).toBe(199_999)
  })

  it('ignores non-finite values and returns null when none are finite', () => {
    expect(calculateRange([Number.NaN, 3, Number.POSITIVE_INFINITY, -2])).toBe(5)
    expect(calculateRange([Number.NaN, Number.POSITIVE_INFINITY])).toBeNull()
  })
})

describe('analyzeMovement', () => {
  it('analyzes frames in timestamp order and ignores invalid angles', () => {
    const result = analyzeMovement([
      { timestampMs: 300, angles: { primary: 170 } },
      { timestampMs: 100, angles: { primary: 70 } },
      { timestampMs: 200, angles: { primary: 100 } },
      { timestampMs: 400, angles: { primary: 190 } },
    ])
    expect(result.repetitions).toBe(1)
    expect(result.sampleCount).toBe(3)
  })

})

describe('countRepetitions', () => {
  it('counts repetitions in timestamp order and ignores invalid frames', () => {
    expect(countRepetitions([
      { timestampMs: 300, angles: { primary: 170 } },
      { timestampMs: 100, angles: { primary: 70 } },
      { timestampMs: -1, angles: { primary: 70 } },
      { timestampMs: 200, angles: { primary: 100 } },
      { timestampMs: 400, angles: { primary: 190 } },
    ])).toBe(1)
  })

  it('counts complete bottom-to-top cycles', () => {
    expect(countRepetitions([
      { timestampMs: 0, angles: { primary: 170 } },
      { timestampMs: 100, angles: { primary: 70 } },
      { timestampMs: 200, angles: { primary: 100 } },
      { timestampMs: 300, angles: { primary: 170 } },
      { timestampMs: 400, angles: { primary: 70 } },
      { timestampMs: 500, angles: { primary: 170 } },
    ])).toBe(2)
  })

  it.each([
    [Number.NaN, 160],
    [80, Number.POSITIVE_INFINITY],
    [-1, 160],
    [80, 181],
    [160, 80],
  ])('rejects invalid thresholds (%s, %s)', (lower, upper) => {
    expect(() => countRepetitions([], lower, upper)).toThrow()
  })
})
