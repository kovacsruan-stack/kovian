import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('Workouts start flow', () => {
  it('navigates to the workout player without triggering the legacy log modal', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/Workouts.tsx'), 'utf8')
    expect(source).toContain('player`')
    expect(source).not.toContain('onClick={onStart}')
    expect(source).not.toContain('LogWorkoutModal')
  })

  it('does not hardcode workout units in recent activity', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/Workouts.tsx'), 'utf8')
    expect(source).not.toContain('kg`')
    expect(source).not.toContain('RPE ${log.difficultyRating}')
    expect(source).not.toContain(".join(' · ')")
  })
})