import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('LogWorkoutModal localization guards', () => {
  it('keeps validation and prescription copy out of the component source', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/components/workouts/LogWorkoutModal.tsx'), 'utf8')

    expect(source).not.toContain('Adicione pelo menos uma série.')
    expect(source).not.toContain('A dificuldade geral deve estar entre 1 e 5.')
    expect(source).not.toContain('Execute conforme prescrição.')
    expect(source).not.toContain('Adicionar série')
  })
})
