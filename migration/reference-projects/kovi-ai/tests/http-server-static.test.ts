import { afterEach, describe, expect, it } from 'vitest'
import { createHttpServer } from '../src/api/http-server.js'

const servers: Array<ReturnType<typeof createHttpServer>> = []

afterEach(async () => {
  await Promise.all(servers.splice(0).map(server => new Promise<void>(resolve => server.close(() => resolve()))))

  it('replaces unsafe request correlation ids before echoing them', async () => {
    const server = createHttpServer({} as never, {} as never, {} as never, {} as never, 1024 * 1024)
    servers.push(server)
    await new Promise<void>(resolve => server.listen(0, '127.0.0.1', () => resolve()))
    const address = server.address()
    if (!address || typeof address === 'string') throw new Error('Test server did not expose a port')

    const response = await fetch('http://127.0.0.1:' + address.port + '/health', {
      headers: { 'X-Request-ID': 'bad value with spaces' },
    })
    expect(response.status).toBe(200)
    expect(response.headers.get('x-request-id')).toMatch(/^[A-Za-z0-9._:-]{8,120}$/)
    expect(response.headers.get('x-request-id')).not.toBe('bad value with spaces')
  })
})

describe('KOVI static SPA routing', () => {
  it('serves the published app shell for direct /app routes', async () => {
    const server = createHttpServer({} as never, {} as never, {} as never, {} as never, 1024 * 1024)
    servers.push(server)
    await new Promise<void>(resolve => server.listen(0, '127.0.0.1', () => resolve()))
    const address = server.address()
    if (!address || typeof address === 'string') throw new Error('Test server did not expose a port')

    const response = await fetch('http://127.0.0.1:' + address.port + '/app/chat')
    expect(response.status).toBe(200)
    expect(response.headers.get('content-type')).toContain('text/html')
    expect(await response.text()).toContain('<div id="root"></div>')
  })

  it('redirects legacy root routes into the published app scope', async () => {
    const server = createHttpServer({} as never, {} as never, {} as never, {} as never, 1024 * 1024)
    servers.push(server)
    await new Promise<void>(resolve => server.listen(0, '127.0.0.1', () => resolve()))
    const address = server.address()
    if (!address || typeof address === 'string') throw new Error('Test server did not expose a port')

    const response = await fetch('http://127.0.0.1:' + address.port + '/chat', { redirect: 'manual' })
    expect(response.status).toBe(302)
    expect(response.headers.get('location')).toBe('/app/chat')

    const withQuery = await fetch('http://127.0.0.1:' + address.port + '/chat?conversation=abc', { redirect: 'manual' })
    expect(withQuery.status).toBe(302)
    expect(withQuery.headers.get('location')).toBe('/app/chat?conversation=abc')
  })
})


describe('KOVI HTTP security headers', () => {
  it('propagates request correlation ids and security headers', async () => {
    const server = createHttpServer({} as never, {} as never, {} as never, {} as never, 1024 * 1024)
    servers.push(server)
    await new Promise<void>(resolve => server.listen(0, '127.0.0.1', () => resolve()))
    const address = server.address()
    if (!address || typeof address === 'string') throw new Error('Test server did not expose a port')
    const response = await fetch('http://127.0.0.1:' + address.port + '/health', { headers: { 'X-Request-ID': 'qa-request-123' } })
    expect(response.status).toBe(200)
    expect(response.headers.get('x-request-id')).toBe('qa-request-123')
    expect(response.headers.get('cache-control')).toBe('no-store')
    expect(response.headers.get('x-content-type-options')).toBe('nosniff')
    expect(response.headers.get('x-frame-options')).toBe('DENY')
  })
})
