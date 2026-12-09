import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('Progress units', () => {
  it('uses translation keys for overview measurement units', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/Progress.tsx'), 'utf8')
    expect(source).toContain("t('units.kgValue'")
    expect(source).toContain("t('units.percentValue'")
    expect(source).toContain("unit={t('units.kg')}")
    expect(source).toContain("unit={t('units.percent')}")
  })
})
