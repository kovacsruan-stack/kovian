import { describe, expect, it } from 'vitest'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'

describe('Account i18n guard', () => {
  it('keeps the account page free of user-facing Portuguese literals', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/pages/Account.tsx'), 'utf8')
    for (const value of ['Minha conta', 'Dados e contato', 'Segurança', 'Privacidade e imagem', 'Salvar alterações', 'Alterar senha']) {
      expect(source).not.toContain(value)
    }
  })
})
