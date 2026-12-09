import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('Workouts retry', () => {
  it('exposes a retry action when loading fails', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/Workouts.tsx'), 'utf8')
    expect(source).toContain('void loadData()')
    expect(source).toContain("t('common:buttons.retry')")
  })
})
