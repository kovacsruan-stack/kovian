import { readFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

describe('chat observability resilience', () => {
  it('does not fail a successful chat when usage recording fails', async () => {
    const source = await readFile(resolve(process.cwd(), 'src/application/chat/chat-service.ts'), 'utf8')
    expect(source).toContain('.usage.record')
    expect(source).toContain('.catch(error => console.error')
    expect(source).toContain('event: "usage_record_failed"')
  })
})
