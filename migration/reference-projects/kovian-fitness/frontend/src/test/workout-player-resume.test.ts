import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('WorkoutPlayer execution resume', () => {
  it('checks active executions before creating a new session', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/WorkoutPlayer.tsx'), 'utf8')
    expect(source).toContain('getMyActiveWorkoutExecutions()')
    expect(source).toContain('Promise.allSettled')
    expect(source).toContain('const existing = activeExecutions.find')
    expect(source).toContain('const sessionData = existing ?? await startWorkoutExecution')
  })
})
