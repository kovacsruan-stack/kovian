import { beforeEach, describe, expect, it, vi } from 'vitest'
import { KoviApiError, getHealth } from './api'

describe('KOVI API client', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.unstubAllGlobals()
  })

  it('preserves structured backend error context', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(JSON.stringify({
      error: 'FORBIDDEN',
      code: 'AUTHORIZATION_ERROR',
      message: 'Permission denied.',
      requestId: 'req-123',
    }), {
      status: 403,
      headers: { 'content-type': 'application/json' },
    })))

    await expect(getHealth()).rejects.toMatchObject({
      status: 403,
      code: 'AUTHORIZATION_ERROR',
      requestId: 'req-123',
    })
    const error = await getHealth().catch(value => value)
    expect(error).toBeInstanceOf(KoviApiError)
    if (!(error instanceof KoviApiError)) throw new Error('Expected KoviApiError')
    expect(error.message).toBe('Permission denied.')
  })

  it('adds correlation and cache-control headers to requests', async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({ data: { ok: true, service: 'kovi-ai' } }), {
      status: 200,
      headers: { 'content-type': 'application/json' },
    }))
    vi.stubGlobal('fetch', fetchMock)

    await getHealth()

    const [, init] = fetchMock.mock.calls[0] as [string, RequestInit]
    const headers = new Headers(init.headers)
    expect(headers.get('cache-control')).toBe('no-store')
    expect(headers.get('x-request-id')).toBeTruthy()
  })

  it('normalizes network failures with a request id', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new Error('socket closed')))

    await expect(getHealth()).rejects.toMatchObject({
      status: 0,
      code: 'NETWORK_ERROR',
      message: 'socket closed',
    })
    const error = await getHealth().catch(value => value)
    expect(error).toBeInstanceOf(KoviApiError)
    if (!(error instanceof KoviApiError)) throw new Error('Expected KoviApiError')
    expect(error.requestId).toBeTruthy()
  })

  it('classifies request timeouts separately', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(Object.assign(new Error('timeout'), { name: 'TimeoutError' })))

    await expect(getHealth()).rejects.toMatchObject({
      status: 0,
      code: 'TIMEOUT',
      message: 'KOVI API request timed out.',
    })
  })
})
