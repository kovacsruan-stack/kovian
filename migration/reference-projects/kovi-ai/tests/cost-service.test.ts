import { describe, expect, it, vi } from 'vitest'
import { CostService } from '../src/application/observability/cost-service.js'

describe('CostService', () => {
  it('preserves currency while aggregating usage', async () => {
    const rows = [
      { provider: 'openrouter', model: 'openrouter/free', input_tokens: 100, output_tokens: 200, estimated_cost: 0.0001, metadata: { currency: 'USD' }, created_at: new Date().toISOString() },
      { provider: 'openrouter', model: 'openrouter/free', input_tokens: 50, output_tokens: 75, estimated_cost: 0.00005, metadata: { currency: 'USD' }, created_at: new Date().toISOString() },
    ]
    const chain: any = {
      select: vi.fn(() => chain),
      eq: vi.fn(() => chain),
      gte: vi.fn(() => chain),
      order: vi.fn(() => chain),
      limit: vi.fn(async () => ({ data: rows, error: null })),
    }
    const db: any = { schema: vi.fn(() => ({ from: vi.fn(() => chain) })) }
    const result = await new CostService(db).summary('workspace-1', 30)
    expect(result).toEqual([expect.objectContaining({
      provider: 'openrouter',
      model: 'openrouter/free',
      requests: 2,
      inputTokens: 150,
      outputTokens: 275,
      estimatedCost: 0.00015,
      costKnownRequests: 2,
      currency: 'USD',
    })])
  })
})
