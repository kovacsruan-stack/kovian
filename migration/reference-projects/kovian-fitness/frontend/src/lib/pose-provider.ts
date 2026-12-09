import type { PoseFrame, PoseAngleMapping } from './pose-runtime'

export type PoseRuntimeStatus = 'idle' | 'starting' | 'running' | 'stopped' | 'unsupported' | 'error'
export type PoseRuntime = {
  readonly status: PoseRuntimeStatus
  start: (video: HTMLVideoElement) => Promise<void>
  stop: () => Promise<void>
  subscribe: (listener: (frame: PoseFrame) => void) => () => void
}
export type PoseRuntimeFactory = (mapping: PoseAngleMapping) => PoseRuntime

let factory: PoseRuntimeFactory | null = null

export function registerPoseRuntimeFactory(next: PoseRuntimeFactory | null): void {
  factory = next
}

export function hasPoseRuntimeProvider(): boolean {
  return factory !== null
}

export function createPoseRuntime(mapping: PoseAngleMapping): PoseRuntime {
  return factory?.(mapping) ?? createUnavailablePoseRuntime()
}

export function createUnavailablePoseRuntime(): PoseRuntime {
  const listeners = new Set<(frame: PoseFrame) => void>()
  return {
    status: 'unsupported',
    async start() { throw new Error('No pose runtime provider is configured.') },
    async stop() { listeners.clear() },
    subscribe(listener) { listeners.add(listener); return () => listeners.delete(listener) },
  }
}
