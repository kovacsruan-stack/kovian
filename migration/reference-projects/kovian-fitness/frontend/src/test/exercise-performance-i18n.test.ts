import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('ExercisePerformancePanel localization guards', () => {
  it('does not hardcode measurement units or chart title copy', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/components/workouts/ExercisePerformancePanel.tsx'), 'utf8')
    expect(source).not.toContain("' kg'")
    expect(source).not.toContain("' • '")
  })
})
