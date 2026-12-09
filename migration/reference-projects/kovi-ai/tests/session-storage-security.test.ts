import { readFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

describe('browser session storage security', () => {
  it('does not persist the local runtime token in localStorage', async () => {
    const source = await readFile(resolve(process.cwd(), 'frontend/src/lib/api.ts'), 'utf8')
    expect(source).toContain("sessionStorage.getItem('kovi_access_token')")
    expect(source).toContain("sessionStorage.setItem('kovi_access_token'")
    expect(source).not.toContain("localStorage.setItem('kovi_access_token'")
    expect(source).toContain("localStorage.removeItem('kovi_access_token')")
    expect(source).not.toContain("localStorage.getItem('kovi_access_token'")
  })
})
