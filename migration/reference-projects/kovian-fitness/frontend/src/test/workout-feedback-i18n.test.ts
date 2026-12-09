import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('WorkoutFeedbackModal localization guards', () => {
  it('does not keep Portuguese UI copy hardcoded in the component', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/components/workouts/WorkoutFeedbackModal.tsx'), 'utf8')
    expect(source).not.toContain('Pós-treino')
    expect(source).not.toContain('Como foi o treino?')
    expect(source).not.toContain('Agora não')
    expect(source).not.toContain('Enviar feedback')
    expect(source).not.toContain('Não foi possível salvar o feedback.')
  })
})
