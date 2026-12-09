export type MovementPoint = { x:number; y:number; z?:number; visibility?:number }

export const MOVEMENT_QUALITY_THRESHOLDS = { excellent: 0.9, good: 0.75, fair: 0.5 } as const
export type JointAngles = { left?:number; right?:number; primary?:number }
export type MovementFrame = { timestampMs:number; angles:JointAngles }

export type MovementQuality = 'LOW' | 'FAIR' | 'GOOD' | 'EXCELLENT'

export type MovementAnalysis = {
  repetitions:number
  romDegrees:number|null
  averageRepDurationMs:number|null
  tempoConcentricMs:number|null
  tempoEccentricMs:number|null
  asymmetryPercent:number|null
  confidence:number
  sampleCount:number
  validSampleRatio:number
  quality: MovementQuality
}

const clamp=(value:number,min:number,max:number)=>Math.min(max,Math.max(min,value))

export function calculateJointAngle(a:MovementPoint,b:MovementPoint,c:MovementPoint):number {
  const ab={x:a.x-b.x,y:a.y-b.y,z:(a.z??0)-(b.z??0)}
  const cb={x:c.x-b.x,y:c.y-b.y,z:(c.z??0)-(b.z??0)}
  const denominator=Math.hypot(ab.x,ab.y,ab.z)*Math.hypot(cb.x,cb.y,cb.z)
  if(denominator===0) return 0
  const cosine=clamp((ab.x*cb.x+ab.y*cb.y+ab.z*cb.z)/denominator,-1,1)
  return Math.acos(cosine)*180/Math.PI
}

export function calculateRange(values:number[]):number|null {
  let minimum=Infinity
  let maximum=-Infinity
  for(const value of values){
    if(!Number.isFinite(value)) continue
    if(value<minimum) minimum=value
    if(value>maximum) maximum=value
  }
  return minimum===Infinity ? null : maximum-minimum
}

export function calculateAsymmetryPercent(left?:number,right?:number):number|null {
  if(left==null||right==null||!Number.isFinite(left)||!Number.isFinite(right)) return null
  const denominator=(Math.abs(left)+Math.abs(right))/2
  return denominator>0 ? Math.abs(left-right)/denominator*100 : null
}

export function countRepetitions(frames:MovementFrame[],lowerThreshold=80,upperThreshold=160):number {
  if(!Number.isFinite(lowerThreshold)||!Number.isFinite(upperThreshold)||lowerThreshold<0||upperThreshold>180) throw new Error('movement thresholds must be finite angles between 0 and 180 degrees')
  if(lowerThreshold>=upperThreshold) throw new Error('lowerThreshold must be below upperThreshold')
  const ordered=frames
    .filter(frame=>Number.isFinite(frame.timestampMs)&&frame.timestampMs>=0&&Number.isFinite(frame.angles?.primary)&&(frame.angles.primary as number)>=0&&(frame.angles.primary as number)<=180)
    .slice()
    .sort((a,b)=>a.timestampMs-b.timestampMs)
  let atBottom=false
  let reps=0
  for(const frame of ordered){
    const angle=frame.angles.primary as number
    if(!atBottom&&angle<=lowerThreshold) atBottom=true
    else if(atBottom&&angle>=upperThreshold){reps+=1;atBottom=false}
  }
  return reps
}
export function analyzeMovement(frames:MovementFrame[],lowerThreshold=80,upperThreshold=160):MovementAnalysis {
  if(!Number.isFinite(lowerThreshold)||!Number.isFinite(upperThreshold)||lowerThreshold<0||upperThreshold>180) throw new Error('movement thresholds must be finite angles between 0 and 180 degrees')
  if(lowerThreshold>=upperThreshold) throw new Error('lowerThreshold must be below upperThreshold')
  const valid=frames
    .filter(frame=>Number.isFinite(frame.timestampMs)&&frame.timestampMs>=0&&Number.isFinite(frame.angles.primary??NaN)&&(frame.angles.primary as number)>=0&&(frame.angles.primary as number)<=180)
    .slice()
    .sort((a,b)=>a.timestampMs-b.timestampMs)
  const angles=valid.map(frame=>frame.angles.primary as number)
  const romDegrees=calculateRange(angles)
  const repetitions=countRepetitions(valid,lowerThreshold,upperThreshold)
  const repDurations:number[]=[]
  const concentricDurations:number[]=[]
  const eccentricDurations:number[]=[]
  let bottomTime:number|null=null
  let topTime:number|null=null
  let previousTopTime:number|null=null

  for(const frame of valid){
    const angle=frame.angles.primary as number
    if(bottomTime==null&&angle<=lowerThreshold){
      bottomTime=frame.timestampMs
      continue
    }
    if(bottomTime!=null&&angle>=upperThreshold){
      topTime=frame.timestampMs
      concentricDurations.push(topTime-bottomTime)
      if(previousTopTime!=null) eccentricDurations.push(bottomTime-previousTopTime)
      repDurations.push(topTime-bottomTime)
      previousTopTime=topTime
      bottomTime=null
    }
  }

  const asymmetrySamples=valid.map(f=>calculateAsymmetryPercent(f.angles.left,f.angles.right)).filter((v):v is number=>v!=null)
  const asymmetryPercent=asymmetrySamples.length ? asymmetrySamples.reduce((a,b)=>a+b,0)/asymmetrySamples.length : null
  const average=(values:number[])=>values.length ? values.reduce((a,b)=>a+b,0)/values.length : null
  const validSampleRatio=frames.length?valid.length/frames.length:0
  const temporalQuality=valid.length>1?clamp(validSampleRatio*0.5+(repetitions>0?0.3:0)+(romDegrees!=null&&romDegrees>=20?0.2:0),0,1):0
  const confidence=temporalQuality
  const quality: MovementQuality=confidence>=MOVEMENT_QUALITY_THRESHOLDS.excellent?'EXCELLENT':confidence>=MOVEMENT_QUALITY_THRESHOLDS.good?'GOOD':confidence>=MOVEMENT_QUALITY_THRESHOLDS.fair?'FAIR':'LOW'

  return {
    repetitions,
    romDegrees,
    averageRepDurationMs:average(repDurations),
    tempoConcentricMs:average(concentricDurations),
    tempoEccentricMs:average(eccentricDurations),
    asymmetryPercent,
    confidence,
    sampleCount: valid.length,
    validSampleRatio,
    quality,
  }
}
