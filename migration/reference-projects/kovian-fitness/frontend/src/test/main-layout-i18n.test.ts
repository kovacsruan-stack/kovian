import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('MainLayout accessibility localization', () => {
  it('does not contain hardcoded navigation aria labels', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/layouts/MainLayout.tsx'), 'utf8')

    expect(source).not.toContain('aria-label="Navegação principal"')
    expect(source).not.toContain('aria-label="Abrir menu"')
  })
})
