import { useEffect, useMemo, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { ArrowLeft, CheckCircle2, Clock3, History, Pause, Play, Replace, RotateCcw, Square, TimerReset, Video } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'
import { Button } from '../components/ui/button'
import { Card, CardContent } from '../components/ui/card'
import { Input } from '../components/ui/input'
import { getApiErrorMessage } from '../utils/errorHandler'
import { createWorkoutFeedback } from '../services/mfit-features.service'
import { getCameraPermissionSupport, requestMovementCamera, type CameraSession } from '../lib/movement-camera'
import { analyzePoseFrames, type PoseFrame } from '../lib/pose-runtime'
import type { MovementAnalysis } from '../lib/movement-intelligence'
import { appendMovementEvidence, createMovementEvidence } from '../lib/movement-evidence'
import { createPoseRuntime, hasPoseRuntimeProvider, type PoseRuntime } from '../lib/pose-provider'
import { movementPatternToPoseMapping } from '../lib/pose-mappings'
import { abandonWorkoutExecution, completeWorkoutExecution, getMyAssignmentById, getMyAssignmentPrescription, getMyActiveWorkoutExecutions, getExerciseSubstitutions, getWorkoutExecutionSummary, getWorkoutPerformanceHistory, heartbeatWorkoutExecution, logWorkout, pauseWorkoutExecution, resumeWorkoutExecution, startWorkoutExecution } from '../services/workout.service'
import type { ClientWorkoutPlanResponse, EffectiveWorkoutPlanExerciseResponse, WorkoutExecutionSessionResponse, WorkoutExecutionSummaryResponse, WorkoutPerformanceHistoryResponse } from '../types/workout.types'
import type { ExerciseRelationshipResponse } from '../services/workout.service'

type SetDraft = { reps:string; weight:string; rpe:string; rir:string; duration:string; notes:string }
const emptySet = ():SetDraft => ({ reps:'', weight:'', rpe:'', rir:'', duration:'', notes:'' })

export default function WorkoutPlayer() {
  const { t } = useTranslation('workouts')
  const { id } = useParams()
  const navigate = useNavigate()
  const [assignment,setAssignment] = useState<ClientWorkoutPlanResponse|null>(null)
  const [prescription,setPrescription] = useState<EffectiveWorkoutPlanExerciseResponse[]>([])
  const [execution,setExecution] = useState<WorkoutExecutionSessionResponse|null>(null)
  const [summary,setSummary] = useState<WorkoutExecutionSummaryResponse|null>(null)
  const [index,setIndex] = useState(0)
  const [sets,setSets] = useState<SetDraft[]>([emptySet()])
  const [previous,setPrevious] = useState<WorkoutPerformanceHistoryResponse[]>([])
  const [substitutions,setSubstitutions] = useState<ExerciseRelationshipResponse[]>([])
  const [substitutionOpen,setSubstitutionOpen] = useState(false)
  const [activeExerciseId,setActiveExerciseId] = useState<string | null>(null)
  const [activeExerciseName,setActiveExerciseName] = useState<string | null>(null)
  const [loadingPrevious,setLoadingPrevious] = useState(false)
  const [restRemaining,setRestRemaining] = useState(0)
  const [restRunning,setRestRunning] = useState(false)
  const [loading,setLoading] = useState(true)
  const [saving,setSaving] = useState(false)
  const [feedback,setFeedback] = useState('5')
  const [feedbackNote,setFeedbackNote] = useState('')
  const [elapsed,setElapsed] = useState(0)
  const lastPersisted = useRef(0)
  const movementVideoRef = useRef<HTMLVideoElement | null>(null)
  const movementCameraRef = useRef<CameraSession | null>(null)
  const [movementCameraOpen,setMovementCameraOpen] = useState(false)
  const [movementCameraBusy,setMovementCameraBusy] = useState(false)
  const [movementCameraConsent,setMovementCameraConsent] = useState(false)
  const [movementAnalysis,setMovementAnalysis] = useState<MovementAnalysis|null>(null)
  const movementPoseRuntimeRef = useRef<PoseRuntime|null>(null)
  const movementPoseFramesRef = useRef<PoseFrame[]>([])

  useEffect(() => {
    if (!id) return
    let cancelled=false
    const load=async()=>{
      setLoading(true)
      try {
        const a=await getMyAssignmentById(id)
        const perWeek=Math.max(1,a.workoutPlan.sessionsPerWeek||1)
        const completed=Math.max(0,a.completedWorkouts||0)
        const week=Math.min(Math.max(1,a.workoutPlan.durationWeeks||1),Math.floor(completed/perWeek)+1)
        const session=(completed%perWeek)+1
        const [prescriptionResult, activeExecutionsResult] = await Promise.allSettled([
          getMyAssignmentPrescription(a.id,week,session),
          getMyActiveWorkoutExecutions(),
        ])
        if (prescriptionResult.status === 'rejected') throw prescriptionResult.reason
        const activeExecutions = activeExecutionsResult.status === 'fulfilled' ? activeExecutionsResult.value : []
        const existing = activeExecutions.find((item) =>
          item.assignmentId === a.id &&
          item.weekNumber === week &&
          item.sessionNumber === session &&
          (item.status === 'ACTIVE' || item.status === 'PAUSED')
        )
        const sessionData = existing ?? await startWorkoutExecution({assignmentId:a.id,weekNumber:week,sessionNumber:session})
        const prescriptionData = prescriptionResult.value
        if(cancelled)return
        setAssignment(a);setPrescription(prescriptionData);setExecution(sessionData);setElapsed(sessionData.elapsedSeconds||0)
        if (sessionData.status==='COMPLETED' || sessionData.status==='ABANDONED') {
          try { setSummary(await getWorkoutExecutionSummary(sessionData.id)) } catch { setSummary(null) }
        }
      } catch(err) { if(!cancelled) toast.error(getApiErrorMessage(err,t('player.openFailed'))) }
      finally { if(!cancelled)setLoading(false) }
    }
    void load()
    return()=>{cancelled=true}
  },[id,t])

  const active=execution?.status==='ACTIVE'
  const paused=execution?.status==='PAUSED'
  const current=prescription[index]?.basePrescription
  const effective=prescription[index]
  const finished=index>=prescription.length
  const progress=useMemo(()=>prescription.length?Math.round((index/prescription.length)*100):0,[index,prescription.length])

  useEffect(()=>{
    if(!active)return
    const timer=window.setInterval(()=>setElapsed(v=>v+1),1000)
    return()=>window.clearInterval(timer)
  },[active])

  useEffect(()=>{
    if(!execution||!active||elapsed-lastPersisted.current<15)return
    lastPersisted.current=elapsed
    void heartbeatWorkoutExecution(execution.id,elapsed).then(setExecution).catch(()=>{})
  },[elapsed,active,execution])

  useEffect(()=>{
    if(!current)return
    const count=Math.max(1,effective?.effectiveSets||current.sets||1)
    setSets(Array.from({length:count},emptySet))
  },[index,current?.id,effective?.effectiveSets])

  useEffect(()=>{
    if(!current)return
    const rest=Math.max(0,effective?.effectiveRestSeconds||current.restSeconds||0)
    setRestRemaining(rest)
    setRestRunning(false)
    setPrevious([])
    setSubstitutions([])
    setSubstitutionOpen(false)
    setActiveExerciseId(null)
    setActiveExerciseName(null)
    let cancelled=false
    setLoadingPrevious(true)
    void Promise.all([
      getWorkoutPerformanceHistory(assignment?.id||'',current.exercise.exerciseId,5),
      getExerciseSubstitutions(current.exercise.exerciseId)
    ]).then(([history,relationships])=>{
      if(!cancelled){setPrevious(history);setSubstitutions(relationships)}
    }).catch(()=>{if(!cancelled){setPrevious([]);setSubstitutions([])}})
      .finally(()=>{if(!cancelled)setLoadingPrevious(false)})
    return()=>{cancelled=true}
  },[index,current?.id,effective?.effectiveRestSeconds,assignment?.id])

  useEffect(()=>{
    if(!restRunning||restRemaining<=0){
      if(restRemaining<=0)setRestRunning(false)
      return
    }
    const timer=window.setInterval(()=>setRestRemaining(v=>Math.max(0,v-1)),1000)
    return()=>window.clearInterval(timer)
  },[restRunning,restRemaining])


  useEffect(()=>()=>{ movementPoseRuntimeRef.current?.stop().catch(()=>{}); movementPoseRuntimeRef.current=null; movementCameraRef.current?.stop(); movementCameraRef.current=null },[])
  useEffect(()=>{ setMovementAnalysis(null); movementPoseFramesRef.current=[] },[current?.id])
  useEffect(()=>{
    if(execution?.status==='COMPLETED'||execution?.status==='ABANDONED'){
      movementPoseRuntimeRef.current?.stop().catch(()=>{}); movementPoseRuntimeRef.current=null
      movementCameraRef.current?.stop(); movementCameraRef.current=null; setMovementCameraOpen(false)
    }
  },[execution?.status])
  useEffect(()=>{
    movementCameraRef.current?.stop(); movementCameraRef.current=null
    setMovementCameraOpen(false); setMovementCameraConsent(false)
  },[current?.id])
  const toggleMovementCamera=async()=>{
    if(movementCameraRef.current){await movementPoseRuntimeRef.current?.stop().catch(()=>{});movementPoseRuntimeRef.current=null;movementCameraRef.current.stop();movementCameraRef.current=null;setMovementCameraOpen(false);setMovementAnalysis(null);return}
    if(!movementCameraConsent){toast.error('Autorize a câmera somente quando quiser usar a análise de movimento.');return}
    setMovementCameraBusy(true)
    try{
      const session=await requestMovementCamera(); movementCameraRef.current=session; setMovementCameraOpen(true)
      if(movementVideoRef.current){movementVideoRef.current.srcObject=session.stream; await movementVideoRef.current.play().catch(()=>{})}
      if(hasPoseRuntimeProvider() && movementVideoRef.current && current){
        const runtime=createPoseRuntime(movementPatternToPoseMapping(current.exercise.movementPattern))
        movementPoseRuntimeRef.current=runtime
        runtime.subscribe((frame)=>{
          movementPoseFramesRef.current=[...movementPoseFramesRef.current.slice(-299),frame]
          setMovementAnalysis(analyzePoseFrames(movementPoseFramesRef.current,movementPatternToPoseMapping(current.exercise.movementPattern)))
        })
        await runtime.start(movementVideoRef.current)
      }
    }catch(err){ movementPoseRuntimeRef.current?.stop().catch(()=>{}); movementPoseRuntimeRef.current=null; movementCameraRef.current?.stop(); movementCameraRef.current=null; setMovementCameraOpen(false); toast.error(err instanceof Error?err.message:'Não foi possível iniciar a câmera.')}
    finally{setMovementCameraBusy(false)}
  }

  const time=(seconds:number)=>{
    const h=Math.floor(seconds/3600),m=Math.floor((seconds%3600)/60),s=seconds%60
    return h ? String(h).padStart(2,'0')+':'+String(m).padStart(2,'0')+':'+String(s).padStart(2,'0') : String(m).padStart(2,'0')+':'+String(s).padStart(2,'0')
  }
  const updateSet=(i:number,field:keyof SetDraft,value:string)=>setSets(v=>v.map((s,n)=>n===i?{...s,[field]:value}:s))
  const activeExerciseIdResolved=activeExerciseId||current?.exercise.exerciseId||''
  const activeExerciseNameResolved=activeExerciseName||current?.exercise.name||''
  const latestPrevious=previous[0]
  const movementEvidenceGate=useMemo(()=>movementAnalysis ? gateMovementEvidenceForProgression(createMovementEvidence({exerciseId:current?.exercise.exerciseId||'',exerciseName:current?.exercise.name||'',analysis:movementAnalysis})) : null,[movementAnalysis,current?.exercise.exerciseId,current?.exercise.name])

  const saveExercise=async()=>{
    if(!assignment||!current||!execution)return
    const populated=sets.filter(s=>s.reps||s.weight||s.duration)
    if(!populated.length){toast.error(t('player.recordExercise'));return}
    setSaving(true)
    try{
      const replacementNote=activeExerciseIdResolved!==current.exercise.exerciseId
        ? `${t('player.replacementDuringExecution')}: ${current.exercise.name} → ${activeExerciseNameResolved}${substitutions.find(s=>s.targetExerciseId===activeExerciseIdResolved)?.reason ? ` | ${t('player.reason')}: ${substitutions.find(s=>s.targetExerciseId===activeExerciseIdResolved)?.reason}` : ''}`
        : undefined
      const evidence=movementAnalysis
        ? createMovementEvidence({
            exerciseId:current.exercise.exerciseId,
            exerciseName:current.exercise.name,
            analysis:movementAnalysis,
            capturedAt:new Date().toISOString(),
            sessionContext:{executionSessionId:execution.id,weekNumber:execution.weekNumber,sessionNumber:execution.sessionNumber},
          })
        : undefined
      await logWorkout({
        exerciseId:activeExerciseIdResolved,workoutPlanExerciseId:current.id,clientWorkoutPlanId:assignment.id,executionSessionId:execution.id,
        notes:evidence ? appendMovementEvidence(replacementNote,evidence) : replacementNote,
        movementEvidence:evidence ? {
          ...evidence,
          sessionContext:evidence.sessionContext,
        } : undefined,
        setsCompleted:populated.length,
        repsCompleted:populated.filter(s=>s.reps).length?Math.round(populated.reduce((a,s)=>a+(Number(s.reps)||0),0)/populated.filter(s=>s.reps).length):undefined,
        weightUsed:populated.filter(s=>s.weight).length?Number((populated.reduce((a,s)=>a+(Number(s.weight)||0),0)/populated.filter(s=>s.weight).length).toFixed(2)):undefined,
        durationSeconds:populated.reduce((a,s)=>a+(Number(s.duration)||0),0)||undefined,
        sets:populated.map((s,i)=>({setNumber:i+1,repsCompleted:s.reps?Number(s.reps):undefined,weightUsed:s.weight?Number(s.weight):undefined,durationSeconds:s.duration?Number(s.duration):undefined,rpe:s.rpe?Number(s.rpe):undefined,rir:s.rir?Number(s.rir):undefined,notes:s.notes.trim()||undefined}))
      })
      toast.success(t('player.exerciseRecorded'))
      const rest=Math.max(0,effective?.effectiveRestSeconds||current.restSeconds||0)
      setRestRemaining(rest)
      setRestRunning(rest>0)
      setIndex(v=>v+1)
    }catch(err){toast.error(getApiErrorMessage(err,t('player.recordFailed')))}
    finally{setSaving(false)}
  }

  const togglePause=async()=>{
    if(!execution)return
    try{setExecution(active?await pauseWorkoutExecution(execution.id):await resumeWorkoutExecution(execution.id))}
    catch(err){toast.error(getApiErrorMessage(err,t('player.stateFailed')))}
  }
  const finish=async()=>{
    if(!execution)return
    setSaving(true)
    try{
      const completed = await completeWorkoutExecution(execution.id,{elapsedSeconds:elapsed,feedbackRating:Number(feedback),feedbackNote:feedbackNote.trim()||undefined})
      setExecution(completed)
      try {
        await createWorkoutFeedback({
          executionSessionId: completed.id,
          rating: Number(feedback),
          comment: feedbackNote.trim() || undefined,
        })
      } catch {
        toast.error(t('player.feedbackSyncFailed'))
      }
      try { setSummary(await getWorkoutExecutionSummary(completed.id)) } catch { setSummary(null) }
      toast.success(t('player.finishSuccess'))
    }
    catch(err){toast.error(getApiErrorMessage(err,t('player.finishFailed')))}
    finally{setSaving(false)}
  }
  const abandon=async()=>{
    if(!execution||!window.confirm(t('player.abandonConfirm')))return
    try{await abandonWorkoutExecution(execution.id);navigate('/workouts')}
    catch(err){toast.error(getApiErrorMessage(err,t('player.abandonFailed')))}
  }

  if(loading)return <div className="flex min-h-[50dvh] items-center justify-center"><div className="h-8 w-8 animate-spin rounded-full border-4 border-primary border-t-transparent"/></div>
  if(!assignment||!execution)return <Card><CardContent className="p-4 md:p-6">{t('player.unavailable')}</CardContent></Card>

  if(execution.status==='COMPLETED')return <div className="mx-auto max-w-3xl space-y-4"><Card><CardContent className="p-8 text-center"><CheckCircle2 className="mx-auto h-14 w-14 text-emerald-600"/><h1 className="mt-4 text-2xl font-bold">{t('player.completed')}</h1><p className="mt-2 text-muted-foreground">{assignment.workoutPlan.name} · {time(execution.elapsedSeconds)}</p></CardContent></Card>{summary&&<Card><CardContent className="p-4 md:p-6"><h2 className="text-lg font-semibold">Resumo da sessão</h2><div className="mt-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4"><div className="rounded-xl bg-muted/50 p-3"><p className="text-xs text-muted-foreground">Aderência</p><p className="text-2xl font-bold">{summary.sessionAdherencePercent}%</p><p className="text-xs text-muted-foreground">{summary.completedExercises}/{summary.prescribedExercises} exercícios</p></div><div className="rounded-xl bg-muted/50 p-3"><p className="text-xs text-muted-foreground">Séries</p><p className="text-2xl font-bold">{summary.completedSets}</p><p className="text-xs text-muted-foreground">{summary.totalReps} reps</p></div><div className="rounded-xl bg-muted/50 p-3"><p className="text-xs text-muted-foreground">Volume</p><p className="text-2xl font-bold">{summary.totalVolumeKg} kg</p><p className="text-xs text-muted-foreground">{summary.volumeChangePercent==null?'sem comparação':(summary.volumeChangePercent>=0?'+':'')+summary.volumeChangePercent+'% vs. sessão anterior'}</p></div><div className="rounded-xl bg-muted/50 p-3"><p className="text-xs text-muted-foreground">RPE médio</p><p className="text-2xl font-bold">{summary.averageRpe??'—'}</p></div></div></CardContent></Card>}<div className="flex justify-center gap-2"><Button onClick={()=>navigate('/workouts')}>{t('player.backToWorkouts')}</Button><Link to="/progress"><Button variant="outline">{t('player.viewProgress')}</Button></Link></div></div>

  return <div className="mx-auto max-w-5xl space-y-4">
    <div className="flex items-center justify-between"><Link to="/workouts" className="inline-flex items-center gap-2 text-sm text-muted-foreground"><ArrowLeft className="h-4 w-4"/>{t('player.back')}</Link><div className="inline-flex items-center gap-2 rounded-full border border-border bg-card px-3 py-1.5 text-sm font-semibold"><Clock3 className="h-4 w-4 text-emerald-600"/>{time(elapsed)}</div></div>
    <Card><CardContent className="p-5"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">{t('player.workoutPlayer')}</p><h1 className="mt-1 text-2xl font-bold">{assignment.workoutPlan.name}</h1><p className="mt-1 text-sm text-muted-foreground">Semana {execution.weekNumber} · Sessão {execution.sessionNumber}</p></div><div className="flex gap-2"><Button variant="outline" size="sm" onClick={togglePause}>{active?<><Pause className="mr-1.5 h-4 w-4"/>{t('player.pause')}</>:<><Play className="mr-1.5 h-4 w-4"/>{t('player.resume')}</>}</Button><Button variant="ghost" size="sm" onClick={abandon}><Square className="mr-1.5 h-4 w-4"/>{t('player.abandon')}</Button></div></div><div className="mt-4 h-2 overflow-hidden rounded-full bg-muted"><div className="h-full rounded-full bg-emerald-600" style={{width:progress+'%'}}/></div><p className="mt-2 text-xs text-muted-foreground">{Math.min(index,prescription.length)} de {prescription.length} exercícios concluídos</p></CardContent></Card>

    {finished?<Card><CardContent className="space-y-5 p-4 md:p-6"><div><h2 className="text-xl font-semibold">{t('player.finishTitle')}</h2><p className="mt-1 text-sm text-muted-foreground">{t('player.finishDescription')}</p></div><label className="block text-sm">{t('player.feedbackQuestion')}<select value={feedback} onChange={e=>setFeedback(e.target.value)} className="mt-1 flex h-10 w-full rounded-xl border border-border bg-background px-3"><option value="1">1 · Muito ruim</option><option value="2">2 · Ruim</option><option value="3">3 · Regular</option><option value="4">4 · Bom</option><option value="5">5 · Excelente</option></select></label><textarea value={feedbackNote} onChange={e=>setFeedbackNote(e.target.value)} placeholder="Como você se sentiu? Alguma observação?" className="min-h-24 w-full rounded-xl border border-border bg-background p-3 text-sm"/><Button onClick={finish} disabled={saving||(!active&&!paused)} className="w-full">{t('player.finish')}</Button></CardContent></Card>
    :current?<Card><CardContent className="p-4 md:p-6"><div className="flex flex-col gap-4 md:flex-row md:justify-between"><div><p className="text-xs font-semibold text-emerald-600">Exercício {index+1}</p><h2 className="mt-1 text-2xl font-bold">{activeExerciseNameResolved}</h2><p className="mt-2 text-sm text-muted-foreground">{current.exercise.primaryMuscleGroup}{activeExerciseIdResolved!==current.exercise.exerciseId&&<span className="ml-2 rounded-full bg-amber-100 px-2 py-0.5 text-xs font-medium text-amber-800">Substituído</span>}</p></div>{effective.media?.some(m=>m.mediaType==='VIDEO'&&m.url)&&<a href={effective.media.find(m=>m.mediaType==='VIDEO')?.url||'#'} target="_blank" rel="noreferrer" className="inline-flex h-10 items-center gap-2 rounded-xl border border-border px-3 text-sm font-medium"><Video className="h-4 w-4"/>{t('player.exerciseVideo')}</a>}</div><div className="mt-3 flex justify-end"><Button size="sm" variant="outline" onClick={()=>setSubstitutionOpen(v=>!v)}><Replace className="mr-1.5 h-4 w-4"/>{t('player.replaceExercise')}</Button></div>{substitutionOpen&&<div className="mt-3 rounded-xl border border-border p-4"><div className="flex items-center justify-between gap-3"><div><p className="text-sm font-semibold">{t('player.alternatives')}</p><p className="text-xs text-muted-foreground">{t('player.replacementDescription')}</p></div><Button size="sm" variant="ghost" onClick={()=>setSubstitutionOpen(false)}>{t('player.close')}</Button></div><div className="mt-3 grid gap-2">{substitutions.map(item=><button type="button" key={item.id} onClick={()=>{setActiveExerciseId(item.targetExerciseId);setActiveExerciseName(item.targetExerciseName);setSubstitutionOpen(false);toast.success(t('player.replacementSuccess', { name: item.targetExerciseName }))}} className="rounded-xl border border-border p-3 text-left transition hover:bg-muted"><div className="flex items-center justify-between gap-3"><span className="font-medium">{item.targetExerciseName}</span>{item.compatibilityScore!=null&&<span className="text-xs text-muted-foreground">{t('player.compatibility')} {item.compatibilityScore}</span>}</div>{item.reason&&<p className="mt-1 text-xs text-muted-foreground">{item.reason}</p>}</button>)}{!substitutions.length&&<p className="text-sm text-muted-foreground">{t('player.noSubstitutions')}</p>}</div></div>}<div className="mt-4 rounded-xl border border-border bg-muted/30 p-4"><div className="flex flex-wrap items-center justify-between gap-3"><div><p className="text-sm font-semibold">Análise de movimento</p><p className="mt-1 text-xs text-muted-foreground">A câmera é opcional. O vídeo permanece no navegador; a análise automática depende de um provedor de pose configurado.</p></div><div className="flex items-center gap-2"><label className="inline-flex items-center gap-2 text-xs"><input type="checkbox" checked={movementCameraConsent} onChange={e=>setMovementCameraConsent(e.target.checked)}/>Permitir câmera</label><Button size="sm" variant="outline" disabled={movementCameraBusy||!getCameraPermissionSupport()} onClick={()=>void toggleMovementCamera()}>{movementCameraOpen?'Desativar câmera':'Ativar câmera'}</Button></div></div>{movementAnalysis&&<><div className="mt-3 grid gap-2 sm:grid-cols-5 text-xs"><div className="rounded-lg bg-background p-3"><span className="text-muted-foreground">Repetições</span><p className="mt-1 text-lg font-semibold">{movementAnalysis.repetitions}</p></div><div className="rounded-lg bg-background p-3"><span className="text-muted-foreground">ROM</span><p className="mt-1 text-lg font-semibold">{movementAnalysis.romDegrees==null?"—":movementAnalysis.romDegrees.toFixed(0)+"°"}</p></div><div className="rounded-lg bg-background p-3"><span className="text-muted-foreground">Assimetria</span><p className="mt-1 text-lg font-semibold">{movementAnalysis.asymmetryPercent==null?"—":movementAnalysis.asymmetryPercent.toFixed(1)+"%"}</p></div><div className="rounded-lg bg-background p-3"><span className="text-muted-foreground">Confiança</span><p className="mt-1 text-lg font-semibold">{Math.round(movementAnalysis.confidence*100)}%</p></div><div className="rounded-lg bg-background p-3"><span className="text-muted-foreground">Amostras válidas</span><p className="mt-1 text-lg font-semibold">{Math.round(movementAnalysis.validSampleRatio*100)}%</p></div></div><div className="mt-3 rounded-lg border border-border bg-background p-3 text-xs"><span className="font-medium">Uso para progressão: </span>{movementEvidenceGate?.eligible ? <span className="text-emerald-600">evidência suficiente</span> : <span className="text-amber-600">não elegível nesta amostra ({movementEvidenceGate?.reason})</span>}</div></>}{movementCameraOpen&&<div className="mt-3 overflow-hidden rounded-xl border border-border bg-black"><video ref={movementVideoRef} muted playsInline className="aspect-video w-full object-cover" aria-label="Pré-visualização da câmera para análise de movimento"/><div className="flex items-center justify-between bg-background px-3 py-2 text-xs text-muted-foreground"><span>Pré-visualização local · áudio desativado</span><span>Sem armazenamento de vídeo</span></div></div>}</div>{effective.media?.some(m=>m.mediaType==='IMAGE'&&m.url)&&<div className="mt-4 overflow-hidden rounded-2xl border border-border bg-muted"><img src={effective.media.find(m=>m.mediaType==='IMAGE')?.url||''} alt={current.exercise.name} className="max-h-80 w-full object-contain" loading="lazy"/></div>}<div className="mt-5 grid gap-3 md:grid-cols-2"><div className="rounded-xl bg-muted/50 p-4 text-sm"><strong>{t('player.prescription')}:</strong> {effective?.effectiveSets||current.sets||'—'} séries · {effective?.effectiveReps||current.reps||((effective?.effectiveMinReps||current.minReps||'—')+'–'+(effective?.effectiveMaxReps||current.maxReps||'—'))} reps {effective?.effectiveTargetLoadKg!=null?'· '+effective.effectiveTargetLoadKg+' kg':''} {effective?.effectiveTargetRpe!=null?'· RPE '+effective.effectiveTargetRpe:''} {effective?.effectiveTargetRir!=null?'· RIR '+effective.effectiveTargetRir:''}</div><div className="rounded-xl border border-border p-4 text-sm"><div className="flex items-center gap-2 font-semibold"><TimerReset className="h-4 w-4"/>{t('player.rest')}</div><div className="mt-2 flex items-center justify-between gap-3"><span className="text-2xl font-bold tabular-nums">{Math.floor(restRemaining/60)}:{String(restRemaining%60).padStart(2,'0')}</span><div className="flex gap-2"><Button size="sm" variant="outline" onClick={()=>setRestRemaining(v=>v+15)}>+15s</Button><Button size="sm" variant="outline" onClick={()=>setRestRunning(v=>!v)}>{restRunning?t('player.restPause'):t('player.restStart')}</Button><Button size="sm" variant="ghost" onClick={()=>{setRestRemaining(Math.max(0,effective?.effectiveRestSeconds||current.restSeconds||0));setRestRunning(false)}}><RotateCcw className="h-4 w-4"/></Button></div></div></div></div>{loadingPrevious&&!latestPrevious&&<div className="mt-4 rounded-xl border border-border p-4 text-sm text-muted-foreground">Carregando histórico do exercício…</div>}{latestPrevious&&<div className="mt-4 rounded-xl border border-border p-4"><div className="flex items-center gap-2 text-sm font-semibold"><History className="h-4 w-4"/>{t('player.lastPerformance')}</div><p className="mt-1 text-xs text-muted-foreground">{new Date(latestPrevious.log.workoutDate).toLocaleDateString('pt-BR')}</p><div className="mt-3 grid gap-2 sm:grid-cols-2 lg:grid-cols-4">{latestPrevious.sets.map(set=><div key={set.id} className="rounded-lg bg-muted/50 p-3 text-sm"><span className="text-xs text-muted-foreground">Série {set.setNumber}</span><p className="mt-1 font-semibold">{set.repsCompleted??'—'} reps · {set.weightUsed??'—'} kg</p>{set.rpe!=null&&<span className="text-xs text-muted-foreground">RPE {set.rpe}{set.rir!=null?' · RIR '+set.rir:''}</span>}</div>)}</div></div>}{effective.effectiveNotes&&<p className="mt-4 text-sm leading-6 text-muted-foreground">{effective.effectiveNotes}</p>}<div className="mt-6 space-y-3">{sets.map((set,i)=><div key={i} className="rounded-xl border border-border p-3"><p className="mb-3 text-sm font-semibold">Série {i+1}</p><div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">{(['reps','weight','rpe','rir','duration'] as const).map(field=><label key={field} className="text-xs"><span>{field==='reps'?'Reps':field==='weight'?'Carga (kg)':field==='rpe'?t('player.rpeLabel'):field==='rir'?t('player.rirLabel'):'Duração (s)'}</span><Input className="mt-1" type="number" min="0" step={field==='rpe'?'0.5':field==='weight'?'0.5':'1'} value={set[field]} onChange={e=>updateSet(i,field,e.target.value)}/></label>)}</div><Input className="mt-3" placeholder={t('player.setNotesPlaceholder')} value={set.notes} onChange={e=>updateSet(i,'notes',e.target.value)}/></div>)}</div><div className="mt-5 flex flex-wrap justify-between gap-2"><Button variant="outline" onClick={()=>setSets(v=>[...v,emptySet()])}>{t('player.addSet')}</Button><Button onClick={saveExercise} disabled={saving||!active}>{saving?t('player.saving'):'Salvar'}</Button></div></CardContent></Card>:null}
  </div>
}
