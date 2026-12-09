import { describe, expect, it } from 'vitest'
import { createUnavailablePoseRuntime } from '../lib/pose-provider'

describe('pose provider contract',()=>{
  it('fails closed when no provider is configured',async()=>{
    const runtime=createUnavailablePoseRuntime()
    expect(runtime.status).toBe('unsupported')
    await expect(runtime.start(document.createElement('video'))).rejects.toThrow('No pose runtime provider is configured.')
  })
  it('allows deterministic listener cleanup',()=>{
    const runtime=createUnavailablePoseRuntime()
    const unsubscribe=runtime.subscribe(()=>{})
    expect(typeof unsubscribe).toBe('function')
    unsubscribe()
  })
})
