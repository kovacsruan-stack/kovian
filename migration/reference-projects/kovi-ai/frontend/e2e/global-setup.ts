import { request } from '@playwright/test'

export default async function globalSetup() {
  if (process.env.KOVI_QA_SKIP_HEALTH === 'true' || (process.env.CI === 'true' && !process.env.KOVI_RUNTIME_URL)) return
  const base = process.env.KOVI_RUNTIME_URL || 'http://127.0.0.1:3003'
  const context = await request.newContext({ timeout: 5000 })
  try {
    const response = await context.get(base + '/health')
    if (!response.ok()) throw new Error(`KOVI runtime health returned HTTP ${response.status()}`)
    const body = await response.json() as { ok?: boolean }
    if (body.ok !== true) throw new Error('KOVI runtime health reported ok=false')
  } catch (error) {
    throw new Error(`Local KOVI runtime is required for browser QA: ${error instanceof Error ? error.message : String(error)}`)
  } finally {
    await context.dispose()
  }
}
