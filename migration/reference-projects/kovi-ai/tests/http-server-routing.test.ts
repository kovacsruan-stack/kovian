import { afterEach, describe, expect, it } from 'vitest'
import { createHttpServer } from '../src/api/http-server.js'

const servers: Array<ReturnType<typeof createHttpServer>> = []

async function listen(server: ReturnType<typeof createHttpServer>) {
  await new Promise<void>((resolve, reject) => {
    server.once('error', reject)
    server.listen(0, '127.0.0.1', () => resolve())
  })
  const address = server.address()
  if (!address || typeof address === 'string') throw new Error('HTTP server did not expose a port')
  return `http://127.0.0.1:${address.port}`
}

afterEach(async () => {
  await Promise.all(servers.splice(0).map(server => new Promise<void>(resolve => server.close(() => resolve()))))
})

describe('KOVI HTTP frontend routing', () => {
  it('redirects legacy SPA routes into the /app scope', async () => {
    const server = createHttpServer({} as any, {} as any, {} as any, { get: () => undefined }, 1024)
    servers.push(server)
    const origin = await listen(server)
    for (const route of ['/chat', '/code', '/projects', '/development', '/research', '/automations', '/integrations', '/settings', '/system']) {
      const response = await fetch(origin + route + '?source=qa', { redirect: 'manual' })
      expect(response.status).toBe(302)
      expect(response.headers.get('location')).toBe('/app' + route + '?source=qa')
    }
  })

  it('serves deep /app routes from the published SPA shell', async () => {
    const server = createHttpServer({} as any, {} as any, {} as any, { get: () => undefined }, 1024)
    servers.push(server)
    const origin = await listen(server)
    const response = await fetch(origin + '/app/projects')
    expect(response.status).toBe(200)
    expect(response.headers.get('content-type')).toContain('text/html')
    expect(await response.text()).toContain('<!doctype html')
  })

  it('rejects static path traversal', async () => {
    const server = createHttpServer({} as any, {} as any, {} as any, { get: () => undefined }, 1024)
    servers.push(server)
    const origin = await listen(server)
    const response = await fetch(origin + '/app/%2e%2e/.env', { redirect: 'manual' })
    expect(response.status).toBe(404)
  })

  it('sets baseline browser security headers on SPA responses', async () => {
    const server = createHttpServer({} as any, {} as any, {} as any, { get: () => undefined }, 1024)
    servers.push(server)
    const origin = await listen(server)
    const response = await fetch(origin + '/app/')
    expect(response.headers.get('x-content-type-options')).toBe('nosniff')
    expect(response.headers.get('x-frame-options')).toBe('DENY')
    expect(response.headers.get('referrer-policy')).toBe('no-referrer')
    expect(response.headers.get('permissions-policy')).toContain('geolocation=()')
  })
})
