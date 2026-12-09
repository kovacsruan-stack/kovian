import { describe, expect, it, afterEach } from 'vitest'
import { loadEnv } from './env.js'

const original = { ...process.env }

afterEach(() => {
  for (const key of Object.keys(process.env)) {
    if (!(key in original)) delete process.env[key]
  }
  for (const [key, value] of Object.entries(original)) process.env[key] = value
})

function productionEnv() {
  Object.assign(process.env, {
    NODE_ENV: 'production',
    SUPABASE_URL: 'https://example.supabase.co',
    SUPABASE_SERVICE_ROLE_KEY: 'service-role-test-key',
    KOVI_CORS_ALLOWED_ORIGINS: 'https://app.example.com',
    KOVI_DOMAIN_FEDERATION_SECRET: 'f'.repeat(32),
    KOVI_INTERNAL_API_KEY: 'i'.repeat(32),
    KOVIAN_FINANCE_INTERNAL_API_KEY: 'n'.repeat(32),
    KOVIAN_FITNESS_BASE_URL: 'https://fitness.example.com',
    KOVIAN_FINANCE_BASE_URL: 'https://finance.example.com',
    GEMINI_API_KEY: 'g'.repeat(32),
    KOVI_PROVIDER: 'gemini',
  })
}

describe('production environment guardrails', () => {
  it('accepts an explicit HTTPS CORS origin and provider configuration', () => {
    productionEnv()
    expect(loadEnv().KOVI_CORS_ALLOWED_ORIGINS).toBe('https://app.example.com')
  })

  it('rejects missing production CORS origins', () => {
    productionEnv()
    delete process.env.KOVI_CORS_ALLOWED_ORIGINS
    expect(() => loadEnv()).toThrow('KOVI_CORS_ALLOWED_ORIGINS is required in production.')
  })

  it('rejects wildcard or non-HTTPS production CORS origins', () => {
    productionEnv()
    process.env.KOVI_CORS_ALLOWED_ORIGINS = 'https://app.example.com,*'
    expect(() => loadEnv()).toThrow('KOVI_CORS_ALLOWED_ORIGINS must contain only explicit HTTPS origins in production.')
  })

  it('rejects paid-only credentials when production free-only auto mode is enabled', () => {
    productionEnv()
    for (const key of ['GEMINI_API_KEY', 'OPENROUTER_API_KEY', 'GROQ_API_KEY', 'KOVI_LOCAL_BASE_URL', 'KOVI_LOCAL_API_KEY']) delete process.env[key]
    process.env.OPENAI_API_KEY = 'openai-test-key'
    process.env.KOVI_PROVIDER = 'auto'
    process.env.KOVI_FREE_ONLY = 'true'
    expect(() => loadEnv()).toThrow('KOVI_FREE_ONLY=true requires at least one configured free-tier or local provider in production.')
  })

})
