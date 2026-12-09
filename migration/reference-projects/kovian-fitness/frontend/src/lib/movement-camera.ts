export type CameraPermissionState = 'unknown' | 'granted' | 'denied' | 'unsupported'

export type CameraSession = {
  stream: MediaStream
  stop: () => void
}

export function getCameraPermissionSupport(): boolean {
  return typeof navigator !== 'undefined' && Boolean(navigator.mediaDevices?.getUserMedia)
}

export async function requestMovementCamera(): Promise<CameraSession> {
  if (!getCameraPermissionSupport()) {
    throw new Error('Camera capture is not supported in this browser.')
  }
  const stream = await navigator.mediaDevices.getUserMedia({
    video: { facingMode: { ideal: 'user' }, width: { ideal: 1280 }, height: { ideal: 720 } },
    audio: false,
  })
  return {
    stream,
    stop: () => stream.getTracks().forEach((track) => track.stop()),
  }
}

export function stopMovementCamera(stream: MediaStream | null | undefined): void {
  stream?.getTracks().forEach((track) => track.stop())
}
