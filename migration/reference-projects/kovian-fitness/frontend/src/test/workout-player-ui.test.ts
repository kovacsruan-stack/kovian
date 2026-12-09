import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

const flatten = (value: unknown, prefix = ''): string[] => {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return prefix ? [prefix] : []
  return Object.entries(value).flatMap(([key, child]) => flatten(child, prefix ? prefix + '.' + key : key))
}

describe('WorkoutPlayer UI guard', () => {
  it('does not expose hardcoded Portuguese workout controls or status copy', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/WorkoutPlayer.tsx'), 'utf8')
    for (const value of ['Treino indisponível.', 'Treino concluído', 'Workout Player', 'Voltar', 'Pausar', 'Retomar', 'Abandonar', 'Finalizar treino', 'Concluir treino', 'Registrar e avançar', 'Adicionar série']) {
      expect(source).not.toContain(value)
    }
  })

  it('keeps every player translation reference present in both locales', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/WorkoutPlayer.tsx'), 'utf8')
    const refs = [...source.matchAll(/t\(['"]player\.([^'"]+)/g)].map((match) => match[1])
    const pt = JSON.parse(readFileSync(resolve(process.cwd(), 'src/locales/pt-BR/workouts.json'), 'utf8'))
    const en = JSON.parse(readFileSync(resolve(process.cwd(), 'src/locales/en/workouts.json'), 'utf8'))
    const ptKeys = new Set(flatten(pt.player))
    const enKeys = new Set(flatten(en.player))
    for (const key of refs) {
      expect(ptKeys.has(key), 'PT-BR missing ' + key).toBe(true)
      expect(enKeys.has(key), 'EN missing ' + key).toBe(true)
    }
  })
})
