import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

const flatten = (value: unknown, prefix = ''): string[] => {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return prefix ? [prefix] : []
  return Object.entries(value).flatMap(([key, child]) =>
    flatten(child, prefix ? `${prefix}.${key}` : key),
  )
}

describe('locale consistency', () => {
  it('keeps PT-BR and EN locale key sets identical', () => {
    const root = resolve(process.cwd(), 'src/locales')
    const pt = ['admin','analytics','auth','branding','common','dashboard','landing','memberships','navigation','notifications','nutrition','onboarding','profile','progress','sessions','trainers','validation','workouts']
    const en = [...pt]

    for (const namespace of pt) {
      const ptJson = JSON.parse(readFileSync(resolve(root, 'pt-BR', `${namespace}.json`), 'utf8'))
      const enJson = JSON.parse(readFileSync(resolve(root, 'en', `${namespace}.json`), 'utf8'))
      expect(flatten(ptJson).sort(), `${namespace}: PT-BR keys`).toEqual(flatten(enJson).sort())
    }

    expect(pt).toEqual(en)
  })
})
