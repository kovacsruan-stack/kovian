import { readFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

describe('HTTP security invariants', () => {
  it('uses constant-time comparison for both internal gateway credentials', async () => {
    const source = await readFile(resolve(process.cwd(), 'src/api/http-server.ts'), 'utf8')
    expect(source).toContain('secretsEqual(provided,internalApiKey)')
    expect(source).not.toContain('provided!==internalApiKey')
  })

  it('guards observability audit access and exposes the route once', async () => {
    const source = await readFile(resolve(process.cwd(), 'src/api/http-server.ts'), 'utf8')
    expect((source.match(/\/v1\/observability\/audit/g) ?? []).length).toBe(1)
    expect(source).toContain('repository.hasPermission(c.workspaceId,c.userId,"business.read")')
    expect(source).toContain('scopeFor(c,"observability:read")')
    expect(source).toContain('resourceType:"api_key"')
    expect(source).toContain('rotated_from_id:result.record.rotatedFromId')
  })
})
