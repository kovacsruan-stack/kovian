import type { JointAngles, MovementFrame, MovementPoint } from './movement-intelligence'
import { analyzeMovement, calculateJointAngle } from './movement-intelligence'

export type PoseLandmark = MovementPoint & { name: string }
export type PoseFrame = { timestampMs: number; landmarks: PoseLandmark[] }

export function normalizePoseLandmarks(landmarks: readonly PoseLandmark[]): PoseLandmark[] {
  return landmarks
    .filter(point=>typeof point.name==='string' && point.name.trim())
    .map((point) => ({ ...point, name:point.name.trim(), x: Number(point.x), y: Number(point.y), z: point.z == null ? undefined : Number(point.z), visibility: point.visibility == null ? undefined : Number(point.visibility) }))
    .filter(point=>Number.isFinite(point.x)&&Number.isFinite(point.y)&&(point.z==null||Number.isFinite(point.z))&&(point.visibility==null||Number.isFinite(point.visibility)))
}
export type PoseAngleMapping = {
  primary: [string,string,string]
  left?: [string,string,string]
  right?: [string,string,string]
}

const byName=(landmarks:PoseLandmark[],name:string,minVisibility:number)=>landmarks.find(point=>point.name===name&&(point.visibility==null||point.visibility>=minVisibility))

export function poseFramesToMovementFrames(frames:PoseFrame[],mapping:PoseAngleMapping,minVisibility=0.5):MovementFrame[] {
  if (!Number.isFinite(minVisibility) || minVisibility < 0 || minVisibility > 1) throw new Error('minVisibility must be between 0 and 1.')
  return frames
    .filter(frame=>Number.isFinite(frame.timestampMs)&&Array.isArray(frame.landmarks))
    .map(frame=>{
    const landmarks=normalizePoseLandmarks(frame.landmarks)
    const angles:JointAngles={}
    const calculate=(triplet?:[string,string,string])=>{
      if(!triplet)return undefined
      const [a,b,c]=triplet.map(name=>byName(landmarks,name,minVisibility))
      if(!a||!b||!c)return undefined
      const ab={x:a.x-b.x,y:a.y-b.y,z:(a.z??0)-(b.z??0)}
      const cb={x:c.x-b.x,y:c.y-b.y,z:(c.z??0)-(b.z??0)}
      const denominator=Math.hypot(ab.x,ab.y,ab.z)*Math.hypot(cb.x,cb.y,cb.z)
      if(denominator===0)return undefined
      return calculateJointAngle(a,b,c)
    }
    angles.primary=calculate(mapping.primary)
    angles.left=calculate(mapping.left)
    angles.right=calculate(mapping.right)
    return {timestampMs:frame.timestampMs,angles}
    })
}

export function analyzePoseFrames(frames:PoseFrame[],mapping:PoseAngleMapping,lowerThreshold=80,upperThreshold=160,minVisibility=0.5) {
  return analyzeMovement(poseFramesToMovementFrames(frames,mapping,minVisibility),lowerThreshold,upperThreshold)
}
