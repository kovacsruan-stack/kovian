import { describe, expect, it } from 'vitest'
import { analyzeMovement, calculateAsymmetryPercent, calculateJointAngle, calculateRange, countRepetitions } from '../lib/movement-intelligence'
import { appendMovementEvidence, createMovementEvidence, extractMovementEvidence, parseMovementEvidence, serializeMovementEvidence } from '../lib/movement-evidence'

describe('movement intelligence',()=>{
  it('calculates a joint angle',()=>{
    expect(calculateJointAngle({x:1,y:0},{x:0,y:0},{x:0,y:1})).toBeCloseTo(90,5)
  })
  it('calculates deterministic asymmetry',()=>{
    expect(calculateAsymmetryPercent(100,90)).toBeCloseTo(10.5263,3)
    expect(calculateAsymmetryPercent(0,0)).toBeNull()
  })
  it('calculates ROM from finite values',()=>{
    expect(calculateRange([170,100,70,Number.NaN])).toBe(100)
  })
  it('counts repetitions using hysteresis thresholds',()=>{
    const angles=[170,150,100,75,90,165,150,80,165]
    expect(countRepetitions(angles.map((primary,i)=>({timestampMs:i*500,angles:{primary}})))).toBe(2)
  })
  it('returns deterministic movement metrics and asymmetry',()=>{
    const frames=[170,150,100,75,90,165].map((primary,i)=>({timestampMs:i*500,angles:{primary,left:primary,right:primary-10}}))
    const result=analyzeMovement(frames)
    expect(result.repetitions).toBe(1)
    expect(result.romDegrees).toBe(95)
    expect(result.averageRepDurationMs).toBe(1000)
    expect(result.tempoConcentricMs).toBe(1000)
    expect(result.tempoEccentricMs).toBeNull()
    expect(result.asymmetryPercent).toBeGreaterThan(0)
    expect(result.confidence).toBeGreaterThan(0)
    expect(result.sampleCount).toBe(6)
    expect(result.validSampleRatio).toBe(1)
    expect(result.quality).toBe('FAIR')
  })
})


describe('movement analysis validation',()=>{
  it('rejects invalid angle thresholds',()=>{
    expect(()=>analyzeMovement([],180,80)).toThrow()
    expect(()=>analyzeMovement([],NaN,160)).toThrow()
  })
  it('reports incomplete sample quality when frames are invalid',()=>{
    const result=analyzeMovement([
      {timestampMs:0,angles:{primary:170}},
      {timestampMs:500,angles:{primary:NaN}},
    ])
    expect(result.sampleCount).toBe(1)
    expect(result.validSampleRatio).toBe(0.5)
    expect(result.confidence).toBeLessThan(1)
    expect(result.quality).toBe('FAIR')
  })
})


describe('movement evidence contract',()=>{
  it('serializes structured evidence without raw video',()=>{
    const analysis=analyzeMovement([0,75,165].map((primary,i)=>({timestampMs:i*500,angles:{primary}})))
    const evidence=createMovementEvidence({exerciseId:'ex-1',exerciseName:'Squat',analysis})
    const parsed=parseMovementEvidence(serializeMovementEvidence(evidence))
    expect(parsed?.exerciseId).toBe('ex-1')
    expect(parsed?.privacy.rawVideoPersisted).toBe(false)
    expect(parsed?.privacy.rawFramesPersisted).toBe(false)
  })
  it('round-trips evidence embedded in workout notes',()=>{
    const analysis=analyzeMovement([0,75,165].map((primary,i)=>({timestampMs:i*500,angles:{primary}})))
    const evidence=createMovementEvidence({exerciseId:'ex-2',exerciseName:'Lunge',analysis})
    const notes=appendMovementEvidence('Coach note',evidence)
    expect(notes.startsWith('Coach note KOVIAN_MOVEMENT_EVIDENCE:')).toBe(true)
    expect(extractMovementEvidence(notes)?.exerciseName).toBe('Lunge')
  })
  it('rejects invalid evidence metric ranges',()=>{
    const analysis=analyzeMovement([{timestampMs:0,angles:{primary:90}}])
    expect(()=>createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis:{...analysis,confidence:2}})).toThrow()
    expect(()=>createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis:{...analysis,validSampleRatio:2}})).toThrow()
  })
  it('rejects invalid evidence timestamps',()=>{
    const analysis=analyzeMovement([{timestampMs:0,angles:{primary:90}}])
    expect(()=>createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis,capturedAt:'not-a-date'})).toThrow()
  })
  it('rejects malformed nested movement metrics',()=>{
    const base=JSON.parse(serializeMovementEvidence(createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis:analyzeMovement([{timestampMs:0,angles:{primary:90}}])})))
    expect(parseMovementEvidence(JSON.stringify({...base,analysis:{...base.analysis,confidence:2}}))).toBeNull()
    expect(parseMovementEvidence(JSON.stringify({...base,analysis:{...base.analysis,quality:'UNKNOWN'}}))).toBeNull()
  })
  it('rejects malformed session context',()=>{
    const base=JSON.parse(serializeMovementEvidence(createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis:analyzeMovement([{timestampMs:0,angles:{primary:90}}])})))
    expect(parseMovementEvidence(JSON.stringify({...base,sessionContext:{weekNumber:0}}))).toBeNull()
  })
  it('rejects tampered privacy metadata',()=>{
    expect(parseMovementEvidence(JSON.stringify({schemaVersion:1,source:'browser-pose',privacy:{rawVideoPersisted:true,rawFramesPersisted:false}}))).toBeNull()
  })
})


describe('movement evidence history',()=>{
  it('extracts chronological evidence points from workout logs',async()=>{
    const { movementEvidenceHistory }=await import('../lib/movement-evidence-history')
    const analysis=analyzeMovement([0,75,165].map((primary,i)=>({timestampMs:i*500,angles:{primary}})));
    const older=createMovementEvidence({exerciseId:'ex-1',exerciseName:'Squat',analysis,capturedAt:'2026-09-20T10:00:00.000Z'})
    const newer=createMovementEvidence({exerciseId:'ex-1',exerciseName:'Squat',analysis,capturedAt:'2026-09-24T10:00:00.000Z'})
    const points=movementEvidenceHistory([{notes:appendMovementEvidence(undefined, newer)},{notes:appendMovementEvidence(undefined, older)}])
    expect(points).toHaveLength(2)
    expect(points[0].capturedAt).toBe('2026-09-20T10:00:00.000Z')
  })
  it('returns insufficient data for a single movement sample',async()=>{
    const { filterMovementEvidenceByExercise, latestMovementEvidence, summarizeMovementEvidence }=await import('../lib/movement-evidence-history')
    const point={capturedAt:'2026-09-24T10:00:00.000Z',exerciseId:'ex',repetitions:1,romDegrees:80,asymmetryPercent:2,confidence:.8,validSampleRatio:1,quality:'GOOD' as const,progressionEligible:false}
    expect(summarizeMovementEvidence([point]).trend).toBe('INSUFFICIENT_DATA')
    expect(filterMovementEvidenceByExercise([point,{...point,exerciseId:'other'}],'ex')).toHaveLength(1)
    expect(latestMovementEvidence([point])?.exerciseId).toBe('ex')
  })
})


describe('movement evidence progression safety gate',()=>{
  it('accepts sufficiently reliable evidence',async()=>{
    const { gateMovementEvidenceForProgression }=await import('../lib/movement-evidence-safety')
    const analysis=analyzeMovement([170,150,100,75,90,165,80,165].map((primary,i)=>({timestampMs:i*500,angles:{primary,left:primary,right:primary}})))
    const evidence=createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis})
    expect(gateMovementEvidenceForProgression(evidence).eligible).toBe(true)
  })
  it('rejects evidence with insufficient sample quality',async()=>{
    const { gateMovementEvidenceForProgression }=await import('../lib/movement-evidence-safety')
    const analysis=analyzeMovement([{timestampMs:0,angles:{primary:170}},{timestampMs:500,angles:{primary:75}},{timestampMs:1000,angles:{primary:165}}])
    const evidence=createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis})
    expect(gateMovementEvidenceForProgression(evidence).eligible).toBe(false)
  })
  it('explains progression gate decisions deterministically',async()=>{
    const { explainMovementEvidenceGate }=await import('../lib/movement-evidence-safety')
    const analysis=analyzeMovement([170,150,100,75,90,165,80,165].map((primary,i)=>({timestampMs:i*500,angles:{primary,left:primary,right:primary}})))
    const evidence=createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis})
    expect(explainMovementEvidenceGate(evidence)).toBe('Evidência suficiente para progressão.')
  })
  it('rejects excessive asymmetry',async()=>{
    const { gateMovementEvidenceForProgression }=await import('../lib/movement-evidence-safety')
    const analysis=analyzeMovement([170,150,100,75,90,165,80,165].map((primary,i)=>({timestampMs:i*500,angles:{primary,left:primary,right:primary-30}})))
    const evidence=createMovementEvidence({exerciseId:'ex',exerciseName:'Squat',analysis})
    expect(gateMovementEvidenceForProgression(evidence).reason).toBe('EXCESSIVE_ASYMMETRY')
  })
})
