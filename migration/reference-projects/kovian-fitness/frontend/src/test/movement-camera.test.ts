import { describe, expect, it, vi } from 'vitest'
import { getCameraPermissionSupport, requestMovementCamera, stopMovementCamera } from '../lib/movement-camera'

describe('movement camera adapter', () => {
  it('reports unsupported environments without mediaDevices', () => {
    expect(getCameraPermissionSupport()).toBe(false)
  })

  it('requests video-only camera access and exposes a safe stop operation', async () => {
    const stop = vi.fn()
    const stream = { getTracks: () => [{ stop }] } as unknown as MediaStream
    Object.defineProperty(globalThis, 'navigator', {
      configurable: true,
      value: { mediaDevices: { getUserMedia: vi.fn().mockResolvedValue(stream) } },
    })
    const session = await requestMovementCamera()
    expect(navigator.mediaDevices.getUserMedia).toHaveBeenCalledWith({
      video: { facingMode: { ideal: 'user' }, width: { ideal: 1280 }, height: { ideal: 720 } },
      audio: false,
    })
    session.stop()
    expect(stop).toHaveBeenCalledTimes(1)
    stopMovementCamera(stream)
    expect(stop).toHaveBeenCalledTimes(2)
  })
})
