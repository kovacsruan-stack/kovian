import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('WorkoutDetail localization guard', () => {
  it('does not hardcode workout history units or separators', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/WorkoutDetail.tsx'), 'utf8')

    expect(source).not.toContain("' kg'")
    expect(source).not.toContain("'kg'")
    expect(source).not.toContain("' • RPE '")
    expect(source).not.toContain("' • RIR '")
    expect(source).not.toContain("' · '")
  })
})
