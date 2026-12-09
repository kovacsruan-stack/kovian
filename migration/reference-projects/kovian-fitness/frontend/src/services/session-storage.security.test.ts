import { readFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

describe('Fitness browser token storage', () => {
  it('keeps access and refresh tokens in sessionStorage', async () => {
    const api = await readFile(resolve(process.cwd(), 'src/services/api.ts'), 'utf8')
    const store = await readFile(resolve(process.cwd(), 'src/store/useAuthStore.ts'), 'utf8')
    for (const source of [api, store]) {
      expect(source).toContain("sessionStorage.getItem('access_token')")
      expect(source).toContain("sessionStorage.getItem('refresh_token')")
      expect(source).not.toContain("localStorage.getItem('access_token')")
      expect(source).not.toContain("localStorage.getItem('refresh_token')")
      expect(source).not.toContain("localStorage.setItem('access_token'")
      expect(source).not.toContain("localStorage.setItem('refresh_token'")
    }
  })
})
