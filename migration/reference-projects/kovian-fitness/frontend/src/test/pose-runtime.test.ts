import { describe, expect, it } from 'vitest'
import { analyzePoseFrames, poseFramesToMovementFrames } from '../lib/pose-runtime'
import { createPoseRuntime, hasPoseRuntimeProvider, registerPoseRuntimeFactory } from '../lib/pose-provider'
import { normalizePoseLandmarks } from '../lib/pose-runtime'
import { registerBrowserPoseRuntime } from '../lib/browser-pose-runtime'
import { movementPatternToPoseMapping } from '../lib/pose-mappings'

const frame=(timestampMs:number,angle:number)=>({
  timestampMs,
  landmarks:[
    {name:'a',x:1,y:0},{name:'b',x:0,y:0},{name:'c',x:Math.cos(angle*Math.PI/180),y:Math.sin(angle*Math.PI/180)}
  ]
})

describe('pose runtime bridge',()=>{
  it('maps provider landmarks into movement frames',()=>{
    const frames=poseFramesToMovementFrames([frame(0,90)],{primary:['a','b','c']})
    expect(frames[0].angles.primary).toBeCloseTo(90,5)
  })
  it('feeds mapped frames into deterministic movement analysis',()=>{
    const result=analyzePoseFrames([frame(0,170),frame(500,75),frame(1000,165)],{primary:['a','b','c']})
    expect(result.repetitions).toBe(1)
    expect(result.confidence).toBeGreaterThan(0)
  })
  it('ignores low-visibility landmarks by default',()=>{
    const low=frame(0,90)
    low.landmarks.forEach(point=>{point.visibility=0.2})
    const result=analyzePoseFrames([low],{primary:['a','b','c']})
    expect(result.romDegrees).toBeNull()
  })
  it('degrades when landmarks are missing',()=>{
    const result=analyzePoseFrames([{timestampMs:0,landmarks:[]}],{primary:['a','b','c']})
    expect(result.repetitions).toBe(0)
    expect(result.romDegrees).toBeNull()
  })
})


describe('pose provider registry',()=>{
  it('fails closed when no provider is registered',()=>{
    registerPoseRuntimeFactory(null)
    expect(hasPoseRuntimeProvider()).toBe(false)
    expect(createPoseRuntime({primary:['a','b','c']}).status).toBe('unsupported')
  })
  it('supports explicit provider registration and replacement',()=>{
    const runtime={status:'idle' as const,start:async()=>{},stop:async()=>{},subscribe:()=>()=>{}}
    registerPoseRuntimeFactory(()=>runtime)
    expect(hasPoseRuntimeProvider()).toBe(true)
    expect(createPoseRuntime({primary:['a','b','c']})).toBe(runtime)
    registerPoseRuntimeFactory(null)
  })
})


describe('exercise pose mappings',()=>{
  it('maps lower-body patterns to bilateral knee landmarks',()=>{
    const mapping=movementPatternToPoseMapping('Barbell Squat')
    expect(mapping.primary).toEqual(['left_hip','left_knee','left_ankle'])
    expect(mapping.right).toEqual(['right_hip','right_knee','right_ankle'])
  })
  it('maps arm patterns to bilateral elbow landmarks',()=>{
    const mapping=movementPatternToPoseMapping('Biceps Curl')
    expect(mapping.left).toEqual(['left_shoulder','left_elbow','left_wrist'])
  })
})


describe('pose landmark normalization',()=>{
  it('normalizes numeric pose values without changing landmark identity',()=>{
    const result=normalizePoseLandmarks([{name:'left_knee',x:'0.2' as unknown as number,y:0.4,z:'0.1' as unknown as number,visibility:'0.9' as unknown as number}])
    expect(result[0]).toMatchObject({name:'left_knee',x:0.2,y:0.4,z:0.1,visibility:0.9})
  })
})


describe('browser pose adapter',()=>{
  it('fails closed when no browser pose engine is installed',()=>{
    const previous=window.__KOVIAN_POSE_ENGINE__
    delete window.__KOVIAN_POSE_ENGINE__
    expect(registerBrowserPoseRuntime()).toBe(false)
    window.__KOVIAN_POSE_ENGINE__=previous
  })
  it('registers an injected browser pose engine',()=>{
    const previous=window.__KOVIAN_POSE_ENGINE__
    window.__KOVIAN_POSE_ENGINE__={start:async()=>{},stop:async()=>{}}
    expect(registerBrowserPoseRuntime()).toBe(true)
    window.__KOVIAN_POSE_ENGINE__=previous
  })
  it('delivers frames only while the browser runtime is running',async()=>{
    const previous=window.__KOVIAN_POSE_ENGINE__
    let emit:((frame:ReturnType<typeof frame>)=>void)|undefined
    let stopped=false
    window.__KOVIAN_POSE_ENGINE__={start:async(_video,onFrame)=>{emit=onFrame},stop:async()=>{stopped=true}}
    expect(registerBrowserPoseRuntime()).toBe(true)
    const runtime=createPoseRuntime({primary:['a','b','c']})
    const received:number[]=[]
    runtime.subscribe(value=>received.push(value.timestampMs))
    await runtime.start(document.createElement('video'))
    await runtime.start(document.createElement('video'))
    emit?.(frame(100,90))
    expect(received).toEqual([100])
    await runtime.stop()
    emit?.(frame(200,90))
    expect(stopped).toBe(true)
    expect(received).toEqual([100])
    window.__KOVIAN_POSE_ENGINE__=previous
    registerPoseRuntimeFactory(null)
  })

  it('transitions to error when the browser engine fails to start',async()=>{
    const previous=window.__KOVIAN_POSE_ENGINE__
    window.__KOVIAN_POSE_ENGINE__={start:async()=>{throw new Error('engine failed')},stop:async()=>{}}
    expect(registerBrowserPoseRuntime()).toBe(true)
    const runtime=createPoseRuntime({primary:['a','b','c']})
    await expect(runtime.start(document.createElement('video'))).rejects.toThrow('engine failed')
    expect(runtime.status).toBe('error')
    window.__KOVIAN_POSE_ENGINE__=previous
    registerPoseRuntimeFactory(null)
  })
})
