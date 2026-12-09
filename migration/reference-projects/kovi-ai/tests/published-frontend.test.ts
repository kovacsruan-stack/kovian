import { readFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

describe('published KOVI frontend', () => {
  it('keeps the browser router scoped to /app', async () => {
    const index = await readFile(resolve(process.cwd(), 'public/app/index.html'), 'utf8')
    const match = index.match(/src="([^"]+\.js)"/)
    expect(match?.[1]).toBeTruthy()
    const asset = await readFile(resolve(process.cwd(), 'public' + match![1]), 'utf8')
    expect(asset).toContain('h.jsx(bS,{basename:"/app"')
    expect(asset).toContain('"aria-label":i("changeLanguage")')
    expect(asset).toContain('skipToContent:"Ir para o conteúdo principal"')
  })
})
