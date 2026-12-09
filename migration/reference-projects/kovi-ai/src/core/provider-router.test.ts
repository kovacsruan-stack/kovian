import { describe, expect, it, vi } from 'vitest'
import { ProviderRouter } from './provider-router.js'
import type { KoviModel, ModelResponse } from './types.js'

const response: ModelResponse = { content: 'ok', provider: 'test', model: 'test-model' }
const model = (generate: KoviModel['generate']): KoviModel => ({ generate })

describe('ProviderRouter', () => {
  it('falls back after a provider failure', async () => {
    const first = model(vi.fn().mockRejectedValue(new Error('primary down')))
    const second = model(vi.fn().mockResolvedValue(response))
    const router = new ProviderRouter([
      { name: 'primary', model: first, enabled: true, priority: 10 },
      { name: 'fallback', model: second, enabled: true, priority: 1 },
    ], 2, 60_000)

    await expect(router.generate([{ role: 'user', content: 'hello' }], [])).resolves.toEqual(response)
    expect(first.generate).toHaveBeenCalledOnce()
    expect(second.generate).toHaveBeenCalledOnce()
  })

  it('records fallback telemetry after recovery', async () => {
    const telemetry: Array<{ provider: string; fallback: boolean; success: boolean }> = []
    const first = model(vi.fn().mockRejectedValue(new Error('primary down')))
    const second = model(vi.fn().mockResolvedValue(response))
    const router = new ProviderRouter([
      { name: 'primary', model: first, enabled: true, priority: 10 },
      { name: 'fallback', model: second, enabled: true, priority: 1 },
    ], 2, 60_000, (metric) => telemetry.push({ provider: metric.provider, fallback: metric.fallback, success: metric.success }))

    await router.generate([{ role: 'user', content: 'hello' }], [])
    expect(telemetry).toEqual([
      { provider: 'primary', fallback: false, success: false },
      { provider: 'fallback', fallback: true, success: true },
    ])
  })

  it('falls back for structured output providers', async () => {
    const first = { generate: vi.fn(), generateStructured: vi.fn().mockRejectedValue(new Error('structured down')) }
    const second = { generate: vi.fn(), generateStructured: vi.fn().mockResolvedValue({ value: 'ok' }) }
    const router = new ProviderRouter([
      { name: 'primary', model: first, enabled: true, priority: 10 },
      { name: 'fallback', model: second, enabled: true, priority: 1 },
    ])

    await expect(router.generateStructured({ system: 'test', messages: ['hello'], schema: { type: 'object' } })).resolves.toEqual({ value: 'ok' })
    expect(first.generateStructured).toHaveBeenCalledOnce()
    expect(second.generateStructured).toHaveBeenCalledOnce()
  })

  it('opens the circuit after the configured failure threshold', async () => {
    const failing = model(vi.fn().mockRejectedValue(new Error('down')))
    const router = new ProviderRouter([{ name: 'primary', model: failing, enabled: true }], 2, 60_000)

    await expect(router.generate([{ role: 'user', content: 'hello' }], [])).rejects.toThrow('down')
    await expect(router.generate([{ role: 'user', content: 'hello' }], [])).rejects.toThrow('down')
    await expect(router.generate([{ role: 'user', content: 'hello' }], [])).rejects.toThrow('No AI provider is available.')
    expect(failing.generate).toHaveBeenCalledTimes(2)
    expect(router.health()[0]?.state).toBe('open')
  })
})
